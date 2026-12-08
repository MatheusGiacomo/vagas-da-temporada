import { HttpClient, HttpParams } from '@angular/common/http';
import { DestroyRef, Injectable, effect, inject, signal } from '@angular/core';
import { API_URL } from './api.config';
import { AuthService } from './auth.service';
import { Notificacao } from './models';

/** De quanto em quanto tempo o sininho pergunta se há novidade. */
const INTERVALO_MS = 60_000;

/**
 * Estado do sininho, compartilhado por toda a aplicação.
 *
 * Para ficar leve: enquanto a pessoa está logada, só o contador ("quantas não lidas", uma resposta
 * de poucos bytes) é consultado, a cada minuto e só com a aba visível. A lista é buscada quando
 * o sininho é aberto. Ao voltar para a aba, o contador é atualizado na hora.
 */
@Injectable({ providedIn: 'root' })
export class NotificacoesService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  private readonly _naoLidas = signal(0);
  private readonly _lista = signal<Notificacao[] | null>(null);
  private readonly _erro = signal(false);

  readonly naoLidas = this._naoLidas.asReadonly();
  readonly lista = this._lista.asReadonly();
  readonly erro = this._erro.asReadonly();

  private intervalo?: ReturnType<typeof setInterval>;
  /** Até o primeiro contador chegar, não dá para saber se há algo a marcar. */
  private contagemConhecida = false;

  constructor() {
    // liga e desliga junto com o login
    effect(() => (this.auth.logado() ? this.iniciar() : this.parar()));

    const aoMudarVisibilidade = () => {
      if (document.visibilityState === 'visible' && this.auth.logado()) this.atualizarContagem();
    };
    document.addEventListener('visibilitychange', aoMudarVisibilidade);
    inject(DestroyRef).onDestroy(() => {
      document.removeEventListener('visibilitychange', aoMudarVisibilidade);
      this.parar();
    });
  }

  /** Busca a lista (ao abrir o sininho). */
  carregarLista(): void {
    this._erro.set(false);
    this.http.get<Notificacao[]>(`${API_URL}/notificacoes`).subscribe({
      next: (lista) => this._lista.set(lista),
      error: () => {
        this._erro.set(true);
        this._lista.update((atual) => atual ?? []);
      },
    });
  }

  marcarLida(notificacao: Notificacao): void {
    if (notificacao.lida) return;
    this.marcarLocalmente((n) => n.id === notificacao.id);
    this.http.patch<void>(`${API_URL}/notificacoes/${notificacao.id}/lida`, null).subscribe({
      error: () => this.atualizarContagem(),
    });
  }

  marcarTodas(): void {
    this.marcarLocalmente(() => true);
    this._naoLidas.set(0);
    this.http.post<void>(`${API_URL}/notificacoes/lidas`, null).subscribe({
      error: () => this.atualizarContagem(),
    });
  }

  /**
   * A pessoa abriu uma página: os avisos que levavam para ela já foram "vistos".
   * Só chama a API se houver algo não lido (ou se o contador ainda não chegou, logo depois de entrar).
   */
  aoAbrirPagina(caminho: string): void {
    if (!this.auth.sessaoValida() || (this.contagemConhecida && this._naoLidas() === 0)) return;
    const params = new HttpParams().set('link', caminho);
    this.http.post<void>(`${API_URL}/notificacoes/lidas`, null, { params }).subscribe({
      next: () => {
        this.marcarLocalmente((n) => n.link === caminho);
        this.atualizarContagem();
      },
      error: () => {},
    });
  }

  private iniciar(): void {
    this.parar();
    this.atualizarContagem();
    this.intervalo = setInterval(() => {
      if (document.visibilityState === 'visible') this.atualizarContagem();
    }, INTERVALO_MS);
  }

  private parar(): void {
    clearInterval(this.intervalo);
    this.intervalo = undefined;
    this.contagemConhecida = false;
    this._naoLidas.set(0);
    this._lista.set(null);
  }

  private atualizarContagem(): void {
    // token vencido: não pergunta (o interceptor deslogaria a pessoa no meio da leitura de uma página)
    if (!this.auth.sessaoValida()) return;
    this.http.get<{ total: number }>(`${API_URL}/notificacoes/nao-lidas`).subscribe({
      next: ({ total }) => {
        // chegou novidade: a lista guardada ficou velha e é buscada de novo ao abrir o sininho
        if (total !== this._naoLidas()) this._lista.set(null);
        this._naoLidas.set(total);
        this.contagemConhecida = true;
      },
      error: () => {},
    });
  }

  private marcarLocalmente(condicao: (n: Notificacao) => boolean): void {
    let marcadas = 0;
    this._lista.update((lista) =>
      lista?.map((n) => {
        if (n.lida || !condicao(n)) return n;
        marcadas++;
        return { ...n, lida: true };
      }) ?? null,
    );
    if (marcadas) this._naoLidas.update((total) => Math.max(0, total - marcadas));
  }
}
