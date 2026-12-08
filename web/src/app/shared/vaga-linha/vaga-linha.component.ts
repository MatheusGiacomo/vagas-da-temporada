import { Component, computed, input } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AvatarComponent } from '../avatar/avatar.component';
import { Vaga } from '../../core/models';
import { diasAte, periodoSalario, rotuloContrato, rotuloSegmento, textoPrazo } from '../../core/rotulos';

/** Uma vaga na lista (página inicial e pesquisa). A linha inteira leva ao detalhe. */
@Component({
  selector: 'app-vaga-linha',
  imports: [RouterLink, CurrencyPipe, AvatarComponent],
  templateUrl: './vaga-linha.component.html',
  styleUrl: './vaga-linha.component.css',
})
export class VagaLinhaComponent {
  readonly vaga = input.required<Vaga>();
  /** Selo "Você se candidatou" para o candidato logado. */
  readonly candidatado = input(false);

  protected readonly segmento = computed(() => rotuloSegmento(this.vaga().empresa.segmento));
  protected readonly contrato = computed(() => rotuloContrato(this.vaga().tipoContrato));
  protected readonly periodo = computed(() => periodoSalario(this.vaga().tipoContrato));
  protected readonly prazo = computed(() => textoPrazo(this.vaga().dataLimite));
  protected readonly urgente = computed(() => {
    const dias = diasAte(this.vaga().dataLimite);
    return dias >= 0 && dias <= 7;
  });
}
