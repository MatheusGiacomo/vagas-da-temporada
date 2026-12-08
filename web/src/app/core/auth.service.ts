import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { API_URL } from './api.config';
import { CadastroEmpresaRequest, CadastroRequest, LoginRequest, Perfil, TokenResponse, Usuario } from './models';

const CHAVE_TOKEN = 'vt_token';
const CHAVE_USUARIO = 'vt_usuario';
const PERFIS: Perfil[] = ['ADMIN', 'CANDIDATO', 'EMPRESA'];

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly _token = signal<string | null>(localStorage.getItem(CHAVE_TOKEN));
  private readonly _usuario = signal<Usuario | null>(lerUsuarioSalvo());

  readonly token = this._token.asReadonly();
  readonly usuario = this._usuario.asReadonly();

  /** Logado = tem token, ele ainda não expirou e o usuário salvo tem um perfil conhecido. */
  readonly logado = computed(() => {
    const token = this._token();
    return !!token && !tokenExpirado(token) && !!this._usuario();
  });

  readonly perfil = computed<Perfil | null>(() => (this.logado() ? (this._usuario()?.perfil ?? null) : null));
  readonly ehAdmin = computed(() => this.perfil() === 'ADMIN');
  readonly ehEmpresa = computed(() => this.perfil() === 'EMPRESA');
  readonly ehCandidato = computed(() => this.perfil() === 'CANDIDATO');

  /** Token presente e ainda válido agora (o "logado" só é recalculado quando o token muda). */
  sessaoValida(): boolean {
    const token = this._token();
    return !!token && !tokenExpirado(token);
  }

  /** Para onde cada perfil vai depois de entrar (e ao clicar em "Meu painel"). */
  rotaInicial(): string {
    switch (this.perfil()) {
      case 'EMPRESA':
        return '/empresa';
      case 'CANDIDATO':
        return '/minhas-candidaturas';
      case 'ADMIN':
        return '/admin';
      default:
        return '/login';
    }
  }

  cadastrarCandidato(dados: CadastroRequest): Observable<Usuario> {
    return this.http.post<Usuario>(`${API_URL}/auth/cadastro`, dados);
  }

  cadastrarEmpresa(dados: CadastroEmpresaRequest): Observable<Usuario> {
    return this.http.post<Usuario>(`${API_URL}/auth/cadastro/empresa`, dados);
  }

  login(dados: LoginRequest): Observable<TokenResponse> {
    return this.http.post<TokenResponse>(`${API_URL}/auth/login`, dados).pipe(
      tap((resposta) => {
        localStorage.setItem(CHAVE_TOKEN, resposta.token);
        localStorage.setItem(CHAVE_USUARIO, JSON.stringify(resposta.usuario));
        this._token.set(resposta.token);
        this._usuario.set(resposta.usuario);
      }),
    );
  }

  /** Busca os dados de quem está logado (rota protegida: prova que o token funciona). */
  eu(): Observable<Usuario> {
    return this.http.get<Usuario>(`${API_URL}/usuarios/me`).pipe(tap((usuario) => this.guardarUsuario(usuario)));
  }

  /** Envia a foto já reduzida no navegador (ver arquivos.ts). */
  trocarFoto(foto: Blob, nome: string): Observable<Usuario> {
    const formulario = new FormData();
    formulario.append('foto', foto, nome);
    return this.http.put<Usuario>(`${API_URL}/usuarios/me/foto`, formulario).pipe(tap((u) => this.guardarUsuario(u)));
  }

  removerFoto(): Observable<Usuario> {
    return this.http.delete<Usuario>(`${API_URL}/usuarios/me/foto`).pipe(tap((u) => this.guardarUsuario(u)));
  }

  private guardarUsuario(usuario: Usuario): void {
    localStorage.setItem(CHAVE_USUARIO, JSON.stringify(usuario));
    this._usuario.set(usuario);
  }

  listarUsuarios(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(`${API_URL}/usuarios`);
  }

  /** "Sair" volta para a página inicial; sessão vencida vai para o login com aviso. */
  logout(motivo?: 'expirou'): void {
    localStorage.removeItem(CHAVE_TOKEN);
    localStorage.removeItem(CHAVE_USUARIO);
    this._token.set(null);
    this._usuario.set(null);
    if (motivo) {
      this.router.navigate(['/login'], { queryParams: { motivo } });
    } else {
      this.router.navigate(['/']);
    }
  }
}

/** Lê o usuário salvo. Um perfil antigo (ex.: "USUARIO", de antes da V2) obriga a entrar de novo. */
function lerUsuarioSalvo(): Usuario | null {
  try {
    const json = localStorage.getItem(CHAVE_USUARIO);
    const usuario = json ? (JSON.parse(json) as Usuario) : null;
    return usuario && PERFIS.includes(usuario.perfil) ? usuario : null;
  } catch {
    return null;
  }
}

/** Decodifica a parte do meio do JWT (payload). Não valida a assinatura: isso é papel da API. */
function lerPayload(token: string): Record<string, unknown> | null {
  try {
    const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const texto = decodeURIComponent(
      atob(base64)
        .split('')
        .map((c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0'))
        .join(''),
    );
    return JSON.parse(texto) as Record<string, unknown>;
  } catch {
    return null;
  }
}

function tokenExpirado(token: string): boolean {
  const exp = lerPayload(token)?.['exp'];
  return typeof exp !== 'number' || exp * 1000 <= Date.now();
}
