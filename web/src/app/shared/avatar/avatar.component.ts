import { Component, computed, input, signal } from '@angular/core';
import { urlFoto } from '../../core/arquivos';

const CORES = ['#1e3d31', '#3f6b55', '#5867b8', '#8a5636', '#45529a'];

/**
 * Foto de perfil ou logotipo. Sem foto (ou se ela não carregar), mostra as iniciais
 * sobre uma cor fixa para cada nome.
 */
@Component({
  selector: 'app-avatar',
  template: `
    <span class="avatar" [class.quadrado]="forma() === 'quadrado'"
          [style.width.px]="tamanho()" [style.height.px]="tamanho()"
          [style.font-size.px]="tamanho() * 0.4" [style.background-color]="mostrarFoto() ? '#fff' : cor()">
      @if (mostrarFoto()) {
        <img [src]="url()" [attr.alt]="alt()" [width]="tamanho()" [height]="tamanho()"
             loading="lazy" decoding="async" (error)="falhou.set(true)">
      } @else {
        <span aria-hidden="true">{{ iniciais() }}</span>
      }
    </span>
  `,
  styles: `
    :host { display: inline-flex; flex-shrink: 0; }
    .avatar {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      overflow: hidden;
      border-radius: 50%;
      color: #fff;
      font-family: var(--fonte-titulo);
      font-weight: 700;
      line-height: 1;
      box-shadow: inset 0 0 0 1px rgba(20, 42, 34, 0.08);
    }
    .quadrado { border-radius: 22%; }
    img { width: 100%; height: 100%; object-fit: cover; display: block; }
  `,
})
export class AvatarComponent {
  readonly fotoId = input<number | null | undefined>(null);
  readonly nome = input('');
  readonly tamanho = input(40);
  /** Pessoas em círculo; empresas (logotipo) em quadrado arredondado. */
  readonly forma = input<'circulo' | 'quadrado'>('circulo');
  /** Texto alternativo. Vazio quando o nome já aparece ao lado (imagem decorativa). */
  readonly alt = input('');

  protected readonly falhou = signal(false);
  protected readonly mostrarFoto = computed(() => !!this.fotoId() && !this.falhou());
  protected readonly url = computed(() => (this.fotoId() ? urlFoto(this.fotoId()!) : ''));

  protected readonly iniciais = computed(() => {
    const partes = this.nome().trim().split(/\s+/).filter(Boolean);
    if (!partes.length) return '?';
    const primeira = partes[0][0];
    const ultima = partes.length > 1 ? partes[partes.length - 1][0] : '';
    return (primeira + ultima).toUpperCase();
  });

  protected readonly cor = computed(() => {
    let soma = 0;
    for (const letra of this.nome()) soma = (soma * 31 + letra.charCodeAt(0)) >>> 0;
    return CORES[soma % CORES.length];
  });
}
