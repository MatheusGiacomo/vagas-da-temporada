export type Perfil = 'ADMIN' | 'USUARIO';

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

export interface LoginRequest {
  email: string;
  senha: string;
}

export interface TokenResponse {
  token: string;
  tipo: string;
  expiraEm: string;
  usuario: Usuario;
}

/** Formato de erro devolvido pelo @ControllerAdvice da API. */
export interface ErroApi {
  status: number;
  mensagem: string;
  campos?: Record<string, string>;
  dataHora?: string;
}
