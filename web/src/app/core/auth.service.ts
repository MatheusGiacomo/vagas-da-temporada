import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { API_URL } from './api.config';
import { CadastroRequest, LoginRequest, TokenResponse, Usuario } from './models';

const CHAVE_TOKEN = 'vt_token';
const CHAVE_USUARIO = 'vt_usuario';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly _token = signal<string | null>(localStorage.getItem(CHAVE_TOKEN));
  private readonly _usuario = signal<Usuario | null>(lerUsuarioSalvo());

  readonly token = this._token.asReadonly();
  readonly usuario = this._usuario.asReadonly();

  /** Logado = tem token e ele ainda não expirou. */
  readonly logado = computed(() => {
    const token = this._token();
    return !!token && !tokenExpirado(token);
  });

  readonly ehAdmin = computed(() => this._usuario()?.perfil === 'ADMIN');

  cadastrar(dados: CadastroRequest): Observable<Usuario> {
    return this.http.post<Usuario>(`${API_URL}/auth/cadastro`, dados);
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
    return this.http.get<Usuario>(`${API_URL}/usuarios/me`).pipe(
      tap((usuario) => {
        localStorage.setItem(CHAVE_USUARIO, JSON.stringify(usuario));
        this._usuario.set(usuario);
      }),
    );
  }

  listarUsuarios(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(`${API_URL}/usuarios`);
  }

  logout(motivo?: 'expirou'): void {
    localStorage.removeItem(CHAVE_TOKEN);
    localStorage.removeItem(CHAVE_USUARIO);
    this._token.set(null);
    this._usuario.set(null);
    this.router.navigate(['/login'], motivo ? { queryParams: { motivo } } : {});
  }
}

function lerUsuarioSalvo(): Usuario | null {
  try {
    const json = localStorage.getItem(CHAVE_USUARIO);
    return json ? (JSON.parse(json) as Usuario) : null;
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
