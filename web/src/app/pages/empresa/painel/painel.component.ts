import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { RouterLink } from '@angular/router';
import { lerErroApi } from '../../../core/erro-api';
import { Empresa, Vaga } from '../../../core/models';
import { formatarCnpj, formatarTelefone, rotuloContrato, rotuloSegmento, textoPrazo } from '../../../core/rotulos';
import { VagasService } from '../../../core/vagas.service';
import { AvatarComponent } from '../../../shared/avatar/avatar.component';

/** Painel da empresa: dados da empresa e todas as vagas dela, abertas e encerradas. */
@Component({
  selector: 'app-painel-empresa',
  imports: [RouterLink, DatePipe, NgTemplateOutlet, AvatarComponent],
  templateUrl: './painel.component.html',
  styleUrl: './painel.component.css',
})
export class PainelEmpresaComponent implements OnInit {
  private readonly vagasService = inject(VagasService);

  /** ?aviso=criada|editada, vindo do formulário de vaga. */
  readonly aviso = input<string>();

  protected readonly empresa = signal<Empresa | null>(null);
  protected readonly vagas = signal<Vaga[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly mensagem = signal<string | null>(null);
  protected readonly excluindo = signal<number | null>(null);

  protected readonly abertas = computed(() => (this.vagas() ?? []).filter((v) => !v.encerrada));
  protected readonly encerradas = computed(() => (this.vagas() ?? []).filter((v) => v.encerrada));
  protected readonly totalCandidaturas = computed(() =>
    this.abertas().reduce((total, v) => total + (v.totalCandidaturas ?? 0), 0),
  );

  protected readonly rotuloSegmento = rotuloSegmento;
  protected readonly rotuloContrato = rotuloContrato;
  protected readonly formatarCnpj = formatarCnpj;
  protected readonly formatarTelefone = formatarTelefone;
  protected readonly textoPrazo = textoPrazo;

  ngOnInit(): void {
    const aviso = this.aviso();
    if (aviso === 'criada') this.mensagem.set('Vaga publicada. Ela já aparece na pesquisa de vagas.');
    if (aviso === 'editada') this.mensagem.set('Alterações salvas.');

    this.vagasService.minhaEmpresa().subscribe({
      next: (e) => this.empresa.set(e),
      error: (e) => this.erro.set(lerErroApi(e).mensagem),
    });
    this.carregarVagas();
  }

  private carregarVagas(): void {
    this.vagasService.minhasVagas().subscribe({
      next: (lista) => this.vagas.set(lista),
      error: (e) => {
        this.erro.set(lerErroApi(e).mensagem);
        this.vagas.set([]);
      },
    });
  }

  excluir(vaga: Vaga): void {
    const total = vaga.totalCandidaturas ?? 0;
    const aviso = total
      ? `Excluir a vaga "${vaga.cargo}"? As ${total} candidaturas dela também serão apagadas.`
      : `Excluir a vaga "${vaga.cargo}"?`;
    if (!confirm(aviso)) return;

    this.excluindo.set(vaga.id);
    this.vagasService.excluir(vaga.id).subscribe({
      next: () => {
        this.vagas.update((lista) => (lista ?? []).filter((v) => v.id !== vaga.id));
        this.mensagem.set(`Vaga "${vaga.cargo}" excluída.`);
        this.excluindo.set(null);
      },
      error: (e) => {
        this.erro.set(lerErroApi(e).mensagem);
        this.excluindo.set(null);
      },
    });
  }
}
