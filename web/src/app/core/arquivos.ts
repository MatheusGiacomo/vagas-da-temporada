import { API_URL } from './api.config';

/**
 * Preparação de arquivos no navegador, antes do envio.
 *
 * As imagens são redesenhadas num <canvas> e codificadas de novo em WebP (ou JPEG, se o
 * navegador não gerar WebP). Isso:
 * - reduz o tamanho (uma foto de celular de 4 MB vira poucas dezenas de KB);
 * - corrige a rotação das fotos de celular (orientação do EXIF);
 * - remove os metadados (EXIF), que podem ter até a localização GPS de onde a foto foi tirada.
 *
 * A API valida tudo de novo: isto é para economizar dados e tempo de quem envia.
 */

/** Limites iguais aos da API (ArquivoService). */
export const LIMITE_FOTO = 512 * 1024;
export const LIMITE_CURRICULO = 2 * 1024 * 1024;

export const TIPOS_FOTO = 'image/jpeg,image/png,image/webp';
export const TIPOS_CURRICULO = 'application/pdf,image/jpeg,image/png,image/webp';

/** Lado da foto de perfil: o dobro do maior tamanho em que ela aparece (120 px), para telas retina. */
const LADO_FOTO = 256;
/** Maior lado de um currículo em imagem: legível na tela e na impressão, sem exagero. */
const LADO_CURRICULO = 2000;

export interface ArquivoPreparado {
  blob: Blob;
  nome: string;
  tipo: string;
  tamanho: number;
  tamanhoOriginal: number;
}

export class ErroArquivo extends Error {}

/** URL pública da foto de perfil / logotipo. */
export const urlFoto = (fotoId: number) => `${API_URL}/arquivos/fotos/${fotoId}`;

/** 1536 -> "2 KB"; 2411724 -> "2,3 MB" */
export function formatarTamanho(bytes: number): string {
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  return `${(bytes / (1024 * 1024)).toLocaleString('pt-BR', { maximumFractionDigits: 1 })} MB`;
}

/**
 * Foto de perfil ou logotipo, sempre quadrada (256 x 256).
 * "cobrir": recorta o centro (rosto). "conter": encaixa a imagem inteira com margem branca
 * (logotipo largo não perde as pontas).
 */
export async function prepararFoto(arquivo: File, modo: 'cobrir' | 'conter'): Promise<ArquivoPreparado> {
  const imagem = await abrirImagem(arquivo);
  try {
    const canvas = criarCanvas(LADO_FOTO, LADO_FOTO);
    const ctx = canvas.getContext('2d')!;
    ctx.fillStyle = '#fff';
    ctx.fillRect(0, 0, LADO_FOTO, LADO_FOTO);
    ctx.imageSmoothingQuality = 'high';

    const escala =
      modo === 'cobrir'
        ? Math.max(LADO_FOTO / imagem.width, LADO_FOTO / imagem.height)
        : Math.min((LADO_FOTO * 0.86) / imagem.width, (LADO_FOTO * 0.86) / imagem.height);
    const largura = imagem.width * escala;
    const altura = imagem.height * escala;
    ctx.drawImage(imagem, (LADO_FOTO - largura) / 2, (LADO_FOTO - altura) / 2, largura, altura);

    const blob = await codificar(canvas, 0.82);
    return montar(blob, arquivo, 'foto');
  } finally {
    imagem.close();
  }
}

/**
 * Currículo: PDF vai como está (só confere tipo e tamanho); imagem é reduzida até 2000 px no
 * lado maior. Se o original já for menor que o resultado, fica o original.
 */
export async function prepararCurriculo(arquivo: File): Promise<ArquivoPreparado> {
  if (await ehPdf(arquivo)) {
    if (arquivo.size > LIMITE_CURRICULO) {
      throw new ErroArquivo(
        `O PDF tem ${formatarTamanho(arquivo.size)} e o máximo é 2 MB. Exporte de novo com a opção ` +
          '"tamanho mínimo" ou envie uma foto do currículo.',
      );
    }
    return { blob: arquivo, nome: arquivo.name, tipo: 'application/pdf', tamanho: arquivo.size, tamanhoOriginal: arquivo.size };
  }

  const imagem = await abrirImagem(arquivo);
  try {
    // tenta com boa qualidade; se ainda passar do limite, reduz um pouco mais
    for (const [lado, qualidade] of [[LADO_CURRICULO, 0.82], [1600, 0.75], [1280, 0.7]] as const) {
      const escala = Math.min(1, lado / Math.max(imagem.width, imagem.height));
      const largura = Math.round(imagem.width * escala);
      const altura = Math.round(imagem.height * escala);

      const canvas = criarCanvas(largura, altura);
      const ctx = canvas.getContext('2d')!;
      ctx.fillStyle = '#fff';
      ctx.fillRect(0, 0, largura, altura);
      ctx.imageSmoothingQuality = 'high';
      ctx.drawImage(imagem, 0, 0, largura, altura);

      const blob = await codificar(canvas, qualidade);
      if (blob.size <= LIMITE_CURRICULO) {
        const originalServe =
          escala === 1 && arquivo.size <= blob.size && /^image\/(jpeg|png|webp)$/.test(arquivo.type);
        return originalServe
          ? { blob: arquivo, nome: arquivo.name, tipo: arquivo.type, tamanho: arquivo.size, tamanhoOriginal: arquivo.size }
          : montar(blob, arquivo, 'curriculo');
      }
    }
    throw new ErroArquivo('Não foi possível deixar a imagem com menos de 2 MB. Tente um PDF.');
  } finally {
    imagem.close();
  }
}

/**
 * Abre um arquivo protegido (que precisa do token) numa aba nova.
 * A aba é aberta já no clique (senão o navegador bloqueia o pop-up) e recebe o arquivo quando ele chega.
 */
export function abrirEmNovaAba(): { mostrar: (blob: Blob, nome: string) => void; cancelar: () => void } {
  const janela = window.open('', '_blank');
  if (janela) janela.document.title = 'Carregando…';
  return {
    mostrar: (blob, nome) => {
      const url = URL.createObjectURL(blob);
      if (janela && !janela.closed) {
        janela.location.href = url;
      } else {
        baixar(url, nome); // pop-up bloqueado: baixa o arquivo
      }
      setTimeout(() => URL.revokeObjectURL(url), 60_000);
    },
    cancelar: () => janela?.close(),
  };
}

/** Salva um arquivo protegido com o nome certo (vindo do Content-Disposition da API). */
export function salvarArquivo(blob: Blob, nome: string): void {
  const url = URL.createObjectURL(blob);
  baixar(url, nome);
  setTimeout(() => URL.revokeObjectURL(url), 60_000);
}

/** Lê o nome do arquivo do cabeçalho Content-Disposition (filename* tem prioridade, por causa dos acentos). */
export function nomeDoCabecalho(cabecalho: string | null, padrao: string): string {
  if (!cabecalho) return padrao;
  const utf8 = /filename\*=UTF-8''([^;]+)/i.exec(cabecalho);
  if (utf8) return decodeURIComponent(utf8[1]);
  const simples = /filename="?([^";]+)"?/i.exec(cabecalho);
  return simples ? simples[1] : padrao;
}

// ---------- auxiliares ----------

function baixar(url: string, nome: string): void {
  const a = document.createElement('a');
  a.href = url;
  a.download = nome;
  document.body.appendChild(a);
  a.click();
  a.remove();
}

async function ehPdf(arquivo: File): Promise<boolean> {
  const inicio = await arquivo.slice(0, 5).text();
  return inicio === '%PDF-';
}

async function abrirImagem(arquivo: File): Promise<ImageBitmap> {
  if (!arquivo.type.startsWith('image/') && arquivo.type !== '') {
    throw new ErroArquivo('Formato não aceito. Envie um PDF ou uma imagem JPG, PNG ou WebP.');
  }
  try {
    // "from-image" aplica a rotação gravada pela câmera do celular
    return await createImageBitmap(arquivo, { imageOrientation: 'from-image' });
  } catch {
    throw new ErroArquivo('Não foi possível abrir esta imagem. Envie um arquivo JPG, PNG ou WebP.');
  }
}

function criarCanvas(largura: number, altura: number): HTMLCanvasElement {
  const canvas = document.createElement('canvas');
  canvas.width = largura;
  canvas.height = altura;
  return canvas;
}

/** WebP quando o navegador sabe gerar (fica bem menor); senão, JPEG. */
async function codificar(canvas: HTMLCanvasElement, qualidade: number): Promise<Blob> {
  const webp = await paraBlob(canvas, 'image/webp', qualidade);
  if (webp && webp.type === 'image/webp') return webp;
  const jpeg = await paraBlob(canvas, 'image/jpeg', qualidade);
  if (!jpeg) throw new ErroArquivo('O navegador não conseguiu processar a imagem.');
  return jpeg;
}

function paraBlob(canvas: HTMLCanvasElement, tipo: string, qualidade: number): Promise<Blob | null> {
  return new Promise((resolve) => canvas.toBlob(resolve, tipo, qualidade));
}

function montar(blob: Blob, original: File, prefixo: string): ArquivoPreparado {
  const extensao = blob.type === 'image/webp' ? 'webp' : 'jpg';
  const base = original.name.replace(/\.[^.]+$/, '') || prefixo;
  return { blob, nome: `${base}.${extensao}`, tipo: blob.type, tamanho: blob.size, tamanhoOriginal: original.size };
}
