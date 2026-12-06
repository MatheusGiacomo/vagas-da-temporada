import { Component, input } from '@angular/core';

interface Mes {
  sigla: string;
  nome: string;
  alta: boolean;
}

/**
 * Painel lateral das telas de login e cadastro: a serra com araucárias
 * e o calendário que destaca a alta temporada de inverno.
 */
@Component({
  selector: 'app-painel-temporada',
  templateUrl: './painel-temporada.component.html',
  styleUrl: './painel-temporada.component.css',
})
export class PainelTemporadaComponent {
  readonly titulo = input('As vagas da temporada de Campos do Jordão, num lugar só.');
  readonly texto = input(
    'Hotéis, restaurantes e lojas publicam aqui as vagas que antes ficavam espalhadas em grupos de WhatsApp.',
  );

  protected readonly meses: Mes[] = [
    ['jan', 'janeiro'], ['fev', 'fevereiro'], ['mar', 'março'], ['abr', 'abril'],
    ['mai', 'maio'], ['jun', 'junho'], ['jul', 'julho'], ['ago', 'agosto'],
    ['set', 'setembro'], ['out', 'outubro'], ['nov', 'novembro'], ['dez', 'dezembro'],
  ].map(([sigla, nome]) => ({ sigla, nome, alta: sigla === 'jun' || sigla === 'jul' }));
}
