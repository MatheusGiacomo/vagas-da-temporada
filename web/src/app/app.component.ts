import { Component, DestroyRef, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from './core/auth.service';
import { NotificacoesService } from './core/notificacoes.service';
import { AvatarComponent } from './shared/avatar/avatar.component';
import { SinoComponent } from './shared/sino/sino.component';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, AvatarComponent, SinoComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css',
})
export class AppComponent {
  protected readonly auth = inject(AuthService);
  protected readonly menuAberto = signal(false);

  constructor() {
    const router = inject(Router);
    const notificacoes = inject(NotificacoesService);
    // abriu a página para onde um aviso levava (pelo sino ou não): o aviso já foi visto
    const inscricao = router.events
      .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
      .subscribe((e) => notificacoes.aoAbrirPagina(e.urlAfterRedirects.split(/[?#]/)[0]));
    inject(DestroyRef).onDestroy(() => inscricao.unsubscribe());
  }

  alternarMenu(): void {
    this.menuAberto.update((aberto) => !aberto);
  }

  fecharMenu(): void {
    this.menuAberto.set(false);
  }

  sair(): void {
    this.fecharMenu();
    this.auth.logout();
  }
}
