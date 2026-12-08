import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { nomeDoCabecalho, salvarArquivo } from '../../../core/arquivos';
import { CandidaturasService } from '../../../core/candidaturas.service';
import { lerErroApi } from '../../../core/erro-api';
import { Candidato, StatusCandidatura, Vaga } from '../../../core/models';
import { STATUS_CANDIDATURA, formatarTelefone, linkWhatsapp, rotuloStatus } from '../../../core/rotulos';
import { VagasService } from '../../../core/vagas.service';
import { AvatarComponent } from '../../../shared/avatar/avatar.component';
import { CurriculoComponent } from '../../../shared/curriculo/curriculo.component';

/** Quem se candidatou a uma vaga da empresa logada. */
@Component({
  selector: 'app-candidatos',
  imports: [RouterLink, DatePipe, AvatarComponent, CurriculoComponent],
  templateUrl: './candidatos.component.html',
  styleUrl: './candidatos.component.css',
})
export class CandidatosComponent implements OnInit {
  private readonly vagasService = inject(VagasService);
  private readonly candidaturasService = inject(CandidaturasService);

  readonly id = input.required<string>();

  protected readonly vaga = signal<Vaga | null>(null);
  protected readonly candidatos = signal<Candidato[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly salvando = signal<number | null>(null);
  protected readonly exportando = signal(false);

  protected readonly opcoes = STATUS_CANDIDATURA;
  protected readonly rotuloStatus = rotuloStatus;
  protected readonly formatarTelefone = formatarTelefone;
  protected readonly linkWhatsapp = linkWhatsapp;

  protected readonly contagem = computed(() => {
    const lista = this.candidatos() ?? [];
    const conta = (s: StatusCandidatura) => lista.filter((c) => c.status === s).length;
    return { total: lista.length, analise: conta('EM_ANALISE'), aprovadas: conta('APROVADA') };
  });

  ngOnInit(): void {
    const id = Number(this.id());
    this.vagasService.minhasVagas().subscribe({
      next: (lista) => this.vaga.set(lista.find((v) => v.id === id) ?? null),
      error: () => {},
    });
    this.vagasService.candidatos(id).subscribe({
      next: (lista) => this.candidatos.set(lista),
      error: (e) => {
        this.erro.set(lerErroApi(e).mensagem);
        this.candidatos.set([]);
      },
    });
  }

  /** Baixa a planilha CSV (abre no Excel). A situação que acabou de mudar já sai atualizada. */
  exportar(): void {
    this.exportando.set(true);
    this.erro.set(null);
    this.vagasService.exportarCandidatos(Number(this.id())).subscribe({
      next: (resposta) => {
        salvarArquivo(resposta.body!, nomeDoCabecalho(resposta.headers.get('Content-Disposition'), 'candidatos.csv'));
        this.exportando.set(false);
      },
      error: (e) => {
        // a resposta veio como Blob, então a mensagem da API não é lida aqui
        this.erro.set(e?.status === 404 ? 'Vaga não encontrada.' : 'Não foi possível gerar a planilha. Tente novamente.');
        this.exportando.set(false);
      },
    });
  }

  /** Muda a situação na hora e desfaz se a API recusar. */
  alterar(candidato: Candidato, status: StatusCandidatura): void {
    if (candidato.status === status) return;
    const anterior = candidato.status;
    this.trocar(candidato.id, status);
    this.salvando.set(candidato.id);
    this.erro.set(null);

    this.candidaturasService.alterarStatus(candidato.id, status).subscribe({
      next: () => this.salvando.set(null),
      error: (e) => {
        this.trocar(candidato.id, anterior);
        this.erro.set(lerErroApi(e).mensagem);
        this.salvando.set(null);
      },
    });
  }

  private trocar(id: number, status: StatusCandidatura): void {
    this.candidatos.update((lista) => (lista ?? []).map((c) => (c.id === id ? { ...c, status } : c)));
  }
}
