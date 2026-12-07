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
  empresa: { id: number; nome: string; segmento: Segmento; bairro: string };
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
}

/** Candidatura vista pelo candidato. */
export interface Candidatura {
  id: number;
  status: StatusCandidatura;
  telefone: string;
  mensagem: string | null;
  criadaEm: string;
  vaga: Vaga;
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
}

/** Formato de erro devolvido pelo @ControllerAdvice da API. */
export interface ErroApi {
  status: number;
  mensagem: string;
  campos?: Record<string, string>;
  dataHora?: string;
}
