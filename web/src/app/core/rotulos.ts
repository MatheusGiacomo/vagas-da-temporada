import { Segmento, StatusCandidatura, TipoContrato } from './models';

/** Textos que aparecem na tela para os valores (enums) que vêm da API. */

export const SEGMENTOS: { valor: Segmento; rotulo: string }[] = [
  { valor: 'HOTELARIA', rotulo: 'Hotéis e pousadas' },
  { valor: 'GASTRONOMIA', rotulo: 'Restaurantes e cafés' },
  { valor: 'COMERCIO', rotulo: 'Lojas e comércio' },
  { valor: 'TURISMO', rotulo: 'Turismo e passeios' },
  { valor: 'EVENTOS', rotulo: 'Eventos' },
  { valor: 'OUTRO', rotulo: 'Outro' },
];

export const TIPOS_CONTRATO: { valor: TipoContrato; rotulo: string }[] = [
  { valor: 'TEMPORARIO', rotulo: 'Temporário' },
  { valor: 'CLT', rotulo: 'Efetivo (CLT)' },
  { valor: 'FREELANCER', rotulo: 'Freelance (diária)' },
  { valor: 'JOVEM_APRENDIZ', rotulo: 'Jovem aprendiz' },
];

export const STATUS_CANDIDATURA: { valor: StatusCandidatura; rotulo: string }[] = [
  { valor: 'EM_ANALISE', rotulo: 'Em análise' },
  { valor: 'APROVADA', rotulo: 'Aprovada' },
  { valor: 'RECUSADA', rotulo: 'Recusada' },
];

const procurar = <T extends string>(lista: { valor: T; rotulo: string }[], valor: T) =>
  lista.find((i) => i.valor === valor)?.rotulo ?? valor;

export const rotuloSegmento = (s: Segmento) => procurar(SEGMENTOS, s);
export const rotuloContrato = (t: TipoContrato) => procurar(TIPOS_CONTRATO, t);
export const rotuloStatus = (s: StatusCandidatura) => procurar(STATUS_CANDIDATURA, s);

/** Freelance é pago por dia; os outros contratos, por mês. */
export const periodoSalario = (t: TipoContrato) => (t === 'FREELANCER' ? 'por dia' : 'por mês');

/** 12999998888 -> (12) 99999-8888 */
export function formatarTelefone(digitos: string | null | undefined): string {
  const d = (digitos ?? '').replace(/\D/g, '');
  if (d.length === 11) return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`;
  if (d.length === 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`;
  return digitos ?? '';
}

/** 11222333000181 -> 11.222.333/0001-81 */
export function formatarCnpj(digitos: string | null | undefined): string {
  const d = (digitos ?? '').replace(/\D/g, '');
  if (d.length !== 14) return digitos ?? '';
  return `${d.slice(0, 2)}.${d.slice(2, 5)}.${d.slice(5, 8)}/${d.slice(8, 12)}-${d.slice(12)}`;
}

/** Link do WhatsApp com o número brasileiro. */
export const linkWhatsapp = (digitos: string) => `https://wa.me/55${digitos.replace(/\D/g, '')}`;

/** Data de hoje em yyyy-MM-dd no fuso do navegador (para o campo de data e comparações). */
export function hojeIso(): string {
  const agora = new Date();
  const local = new Date(agora.getTime() - agora.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
}

/** Dias que faltam até a data limite (0 = último dia). */
export function diasAte(dataIso: string): number {
  const [a, m, d] = dataIso.split('-').map(Number);
  const [ha, hm, hd] = hojeIso().split('-').map(Number);
  return Math.round((Date.UTC(a, m - 1, d) - Date.UTC(ha, hm - 1, hd)) / 86_400_000);
}

/** "Últimos dias", "Termina hoje"... para destacar o prazo. */
export function textoPrazo(dataIso: string): string {
  const dias = diasAte(dataIso);
  if (dias < 0) return 'Inscrições encerradas';
  if (dias === 0) return 'Último dia para se candidatar';
  if (dias === 1) return 'Termina amanhã';
  if (dias <= 7) return `Faltam ${dias} dias`;
  const [a, m, d] = dataIso.split('-');
  return `Inscrições até ${d}/${m}/${a}`;
}
