import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, tap, throwError } from 'rxjs';
import { API_URL } from './api.config';
import { AuthService } from './auth.service';

/**
 * Coloca "Authorization: Bearer <token>" em toda requisição para a API.
 * Se a API responder 401 numa rota protegida (token vencido ou inválido),
 * faz logout e manda para o login.
 *
 * Também registra cada requisição no console do navegador (F12 > Console)
 * com o código de resposta: 200, 400, 401, 500...
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token();
  const ehRotaDeAuth = req.url.startsWith(`${API_URL}/auth/`);
  const inicio = performance.now();

  const requisicao =
    token && req.url.startsWith(API_URL) && !ehRotaDeAuth
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req;

  return next(requisicao).pipe(
    tap((evento) => {
      if (evento instanceof HttpResponse) {
        registrar(req.method, req.url, evento.status, inicio);
      }
    }),
    catchError((erro: unknown) => {
      if (erro instanceof HttpErrorResponse) {
        registrar(req.method, req.url, erro.status, inicio, erro.error?.mensagem);
        // só desloga se havia sessão: visitante sem token não tem o que "expirar"
        if (erro.status === 401 && !ehRotaDeAuth && token) {
          auth.logout('expirou');
        }
      }
      return throwError(() => erro);
    }),
  );
};

function registrar(metodo: string, url: string, status: number, inicio: number, motivo?: string): void {
  const rota = url.replace(API_URL, '/api');
  const ms = Math.round(performance.now() - inicio);

  if (status === 0) {
    console.error(`[FALHOU] ${metodo} ${rota} -> sem resposta (API fora do ar?) (${ms} ms)`);
  } else if (status >= 500) {
    console.error(`[FALHOU] ${metodo} ${rota} -> ${status} (${ms} ms)`, motivo ?? '');
  } else if (status >= 400) {
    console.warn(`[FALHOU] ${metodo} ${rota} -> ${status} (${ms} ms)`, motivo ?? '');
  } else {
    console.info(`[OK] ${metodo} ${rota} -> ${status} (${ms} ms)`);
  }
}
