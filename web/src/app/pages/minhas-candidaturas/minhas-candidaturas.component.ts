import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { CandidaturasService } from '../../core/candidaturas.service';
import { lerErroApi } from '../../core/erro-api';
import { Candidatura } from '../../core/models';
import { formatarTelefone, periodoSalario, rotuloStatus, textoPrazo } from '../../core/rotulos';
import { AvatarComponent } from '../../shared/avatar/avatar.component';
import { CurriculoComponent } from '../../shared/curriculo/curriculo.component';

@Component({
  selector: 'app-minhas-candidaturas',
  imports: [RouterLink, DatePipe, CurrencyPipe, AvatarComponent, CurriculoComponent],
  templateUrl: './minhas-candidaturas.component.html',
  styleUrl: './minhas-candidaturas.component.css',
})
export class MinhasCandidaturasComponent implements OnInit {
  private readonly candidaturasService = inject(CandidaturasService);
  protected readonly auth = inject(AuthService);

  protected readonly candidaturas = signal<Candidatura[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly mensagem = signal<string | null>(null);
  protected readonly removendo = signal<number | null>(null);

  protected readonly aprovadas = computed(() => (this.candidaturas() ?? []).filter((c) => c.status === 'APROVADA').length);

  protected readonly rotuloStatus = rotuloStatus;
  protected readonly periodoSalario = periodoSalario;
  protected readonly textoPrazo = textoPrazo;
  protected readonly formatarTelefone = formatarTelefone;

  ngOnInit(): void {
    this.candidaturasService.minhas().subscribe({
      next: (lista) => this.candidaturas.set(lista),
      error: (e) => {
        this.erro.set(lerErroApi(e).mensagem);
        this.candidaturas.set([]);
      },
    });
  }

  primeiroNome(): string {
    return this.auth.usuario()?.nome.split(' ')[0] ?? '';
  }

  desistir(c: Candidatura): void {
    if (!confirm(`Desistir da vaga "${c.vaga.cargo}"? A empresa deixa de ver a sua candidatura.`)) return;

    this.removendo.set(c.id);
    this.candidaturasService.desistir(c.id).subscribe({
      next: () => {
        this.candidaturas.update((lista) => (lista ?? []).filter((i) => i.id !== c.id));
        this.mensagem.set(`Você desistiu da vaga "${c.vaga.cargo}".`);
        this.removendo.set(null);
      },
      error: (e) => {
        this.erro.set(lerErroApi(e).mensagem);
        this.removendo.set(null);
      },
    });
  }
}
