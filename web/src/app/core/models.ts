export type Perfil = 'ADMIN' | 'CANDIDATO' | 'EMPRESA';
export type Segmento = 'HOTELARIA' | 'GASTRONOMIA' | 'COMERCIO' | 'TURISMO' | 'EVENTOS' | 'OUTRO';
export type TipoContrato = 'TEMPORARIO' | 'CLT' | 'FREELANCER' | 'JOVEM_APRENDIZ';
export type StatusCandidatura = 'EM_ANALISE' | 'APROVADA' | 'RECUSADA';

export interface Usuario {
  id: number;
  nome: string;
  email: string;
  perfil: Perfil;
  criadoEm: string;
  /** Foto de perfil (ou logotipo da empresa): urlFoto(fotoId). */
  fotoId: number | null;
}

/** Arquivo enviado, sem o conteúdo (para mostrar nome e tamanho antes de baixar). */
export interface ArquivoResumo {
  id: number;
  nome: string | null;
  tipo: string;
  tamanho: number;
}

export interface CadastroRequest {
  nome: string;
  email: string;
  senha: string;
}

export interface CadastroEmpresaRequest extends CadastroRequest {
  cnpj: string;
  segmento: Segmento;
  bairro: string;
  telefone: string;
}

export interface LoginRequest {
  email: string;
  senha: string;
  /** Opção escolhida na tela: a API recusa se não bater com a conta. */
  perfil?: Exclude<Perfil, 'ADMIN'>;
}

export interface TokenResponse {
  token: string;
  tipo: string;
  expiraEm: string;
  usuario: Usuario;
}

export interface Empresa {
  id: number;
  nome: string;
  cnpj: string;
  segmento: Segmento;
  bairro: string;
  telefone: string;
  email: string;
  fotoId: number | null;
}

export interface Vaga {
  id: number;
  cargo: string;
  descricao: string;
  tipoContrato: TipoContrato;
  salario: number;
  quantidade: number;
  /** yyyy-MM-dd */
  dataLimite: string;
  encerrada: boolean;
  criadaEm: string;
  empresa: { id: number; nome: string; segmento: Segmento; bairro: string; fotoId: number | null };
  /** Só vem para a empresa dona da vaga. */
  totalCandidaturas?: number;
}

export interface VagaRequest {
  cargo: string;
  descricao: string;
  tipoContrato: TipoContrato;
  salario: number;
  quantidade: number;
  dataLimite: string;
}

export interface Resumo {
  vagasAbertas: number;
  postos: number;
  empresas: number;
}

export interface CandidaturaRequest {
  telefone: string;
  mensagem: string;
  /** Reaproveita um currículo já enviado em outra candidatura. */
  curriculoId?: number | null;
}

/** Candidatura vista pelo candidato. */
export interface Candidatura {
  id: number;
  status: StatusCandidatura;
  telefone: string;
  mensagem: string | null;
  criadaEm: string;
  vaga: Vaga;
  curriculo: ArquivoResumo | null;
}

/** Candidatura vista pela empresa. */
export interface Candidato {
  id: number;
  nome: string;
  email: string;
  telefone: string;
  mensagem: string | null;
  status: StatusCandidatura;
  criadaEm: string;
  fotoId: number | null;
  curriculo: ArquivoResumo | null;
}

/** Formato de erro devolvido pelo @ControllerAdvice da API. */
export interface ErroApi {
  status: number;
  mensagem: string;
  campos?: Record<string, string>;
  dataHora?: string;
}

export type TipoNotificacao =
  | 'NOVA_CANDIDATURA'
  | 'CANDIDATURA_APROVADA'
  | 'CANDIDATURA_RECUSADA'
  | 'CANDIDATURA_EM_ANALISE'
  | 'VAGA_REMOVIDA';

export interface Notificacao {
  id: number;
  tipo: TipoNotificacao;
  titulo: string;
  mensagem: string;
  /** Rota do front-end para onde o aviso leva. */
  link: string | null;
  /** Quantos acontecimentos o aviso agrupa (ex.: 3 novas candidaturas). */
  quantidade: number;
  lida: boolean;
  criadaEm: string;
}
