import { Component, ElementRef, HostListener, computed, inject, input, signal, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { Notificacao, TipoNotificacao } from '../../core/models';
import { NotificacoesService } from '../../core/notificacoes.service';

const ICONES: Record<TipoNotificacao, string> = {
  NOVA_CANDIDATURA: 'bi-person-plus',
  CANDIDATURA_APROVADA: 'bi-check-circle',
  CANDIDATURA_RECUSADA: 'bi-x-circle',
  CANDIDATURA_EM_ANALISE: 'bi-hourglass-split',
  VAGA_REMOVIDA: 'bi-calendar-x',
};

/** Sininho da barra de cima: número de não lidas e, ao clicar, a lista de avisos. */
@Component({
  selector: 'app-sino',
  templateUrl: './sino.component.html',
  styleUrl: './sino.component.css',
})
export class SinoComponent {
  private readonly elemento = inject(ElementRef<HTMLElement>);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  protected readonly notificacoes = inject(NotificacoesService);

  /** Sufixo para os ids (o sino aparece duas vezes: no celular e no computador). */
  readonly sufixo = input('');

  private readonly botao = viewChild.required<ElementRef<HTMLButtonElement>>('botao');
  protected readonly aberto = signal(false);

  protected readonly selo = computed(() => {
    const total = this.notificacoes.naoLidas();
    return total > 9 ? '9+' : String(total);
  });

  protected readonly rotulo = computed(() => {
    const total = this.notificacoes.naoLidas();
    if (total === 0) return 'Notificações';
    return `Notificações: ${total} ${total === 1 ? 'não lida' : 'não lidas'}`;
  });

  protected readonly textoVazio = computed(() =>
    this.auth.ehEmpresa()
      ? 'Quando alguém se candidatar a uma vaga sua, o aviso aparece aqui.'
      : 'Quando uma empresa responder a uma candidatura sua, o aviso aparece aqui.',
  );

  alternar(): void {
    if (this.aberto()) {
      this.fechar();
      return;
    }
    this.aberto.set(true);
    this.notificacoes.carregarLista();
  }

  fechar(devolverFoco = false): void {
    this.aberto.set(false);
    if (devolverFoco) this.botao().nativeElement.focus();
  }

  abrir(notificacao: Notificacao): void {
    this.notificacoes.marcarLida(notificacao);
    this.fechar();
    if (notificacao.link) this.router.navigateByUrl(notificacao.link);
  }

  protected icone(tipo: TipoNotificacao): string {
    return ICONES[tipo] ?? 'bi-bell';
  }

  protected quando(dataHora: string): string {
    return tempoRelativo(dataHora);
  }

  @HostListener('document:click', ['$event'])
  aoClicarFora(evento: MouseEvent): void {
    if (this.aberto() && !this.elemento.nativeElement.contains(evento.target as Node)) {
      this.fechar();
    }
  }

  @HostListener('document:keydown.escape')
  aoApertarEsc(): void {
    if (this.aberto()) this.fechar(true);
  }
}

/** "agora", "há 5 min", "há 2 h", "ontem", "há 3 dias" ou a data. */
export function tempoRelativo(dataHora: string, agora = Date.now()): string {
  const momento = new Date(dataHora).getTime();
  const minutos = Math.floor((agora - momento) / 60_000);
  if (minutos < 1) return 'agora';
  if (minutos < 60) return `há ${minutos} min`;
  const horas = Math.floor(minutos / 60);
  if (horas < 24) return `há ${horas} h`;
  const dias = Math.floor(horas / 24);
  if (dias === 1) return 'ontem';
  if (dias < 7) return `há ${dias} dias`;
  return new Date(momento).toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric' });
}
