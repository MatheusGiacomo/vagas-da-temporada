import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { CandidaturasService } from '../../core/candidaturas.service';
import { aplicarErrosDeCampo, lerErroApi } from '../../core/erro-api';
import { Candidatura, Vaga } from '../../core/models';
import { periodoSalario, rotuloContrato, rotuloSegmento, rotuloStatus, textoPrazo } from '../../core/rotulos';
import { telefoneValido } from '../../core/validadores';
import { VagasService } from '../../core/vagas.service';

@Component({
  selector: 'app-vaga-detalhe',
  imports: [ReactiveFormsModule, RouterLink, CurrencyPipe, DatePipe],
  templateUrl: './vaga-detalhe.component.html',
  styleUrl: './vaga-detalhe.component.css',
})
export class VagaDetalheComponent implements OnInit {
  private readonly vagasService = inject(VagasService);
  private readonly candidaturasService = inject(CandidaturasService);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly auth = inject(AuthService);

  /** :id da rota (withComponentInputBinding). */
  readonly id = input.required<string>();

  protected readonly vaga = signal<Vaga | null>(null);
  protected readonly erroCarregar = signal<string | null>(null);

  /** Candidatura do candidato logado nesta vaga, se houver. */
  protected readonly candidatura = signal<Candidatura | null>(null);
  protected readonly acabouDeEnviar = signal(false);
  /** Id da empresa logada (só quando o perfil é EMPRESA). */
  private readonly idEmpresaLogada = signal<number | null>(null);
  /** A empresa logada é a dona desta vaga? Não importa qual resposta chega primeiro. */
  protected readonly ehDona = computed(() => {
    const vaga = this.vaga();
    return !!vaga && vaga.empresa.id === this.idEmpresaLogada();
  });

  protected readonly enviando = signal(false);
  protected readonly erroEnvio = signal<string | null>(null);

  protected readonly rotuloSegmento = rotuloSegmento;
  protected readonly rotuloContrato = rotuloContrato;
  protected readonly rotuloStatus = rotuloStatus;
  protected readonly periodoSalario = periodoSalario;
  protected readonly prazo = computed(() => {
    const v = this.vaga();
    return v ? textoPrazo(v.dataLimite) : '';
  });

  protected readonly form = this.fb.group({
    telefone: ['', [Validators.required, telefoneValido]],
    mensagem: ['', [Validators.maxLength(500)]],
  });

  ngOnInit(): void {
    this.carregarVaga();

    if (this.auth.ehCandidato()) {
      this.carregarMinhaCandidatura();
    }
    if (this.auth.ehEmpresa()) {
      this.vagasService.minhaEmpresa().subscribe({
        next: (empresa) => this.idEmpresaLogada.set(empresa.id),
        error: () => {},
      });
    }
  }

  private carregarVaga(): void {
    const id = Number(this.id());
    if (!Number.isInteger(id) || id <= 0) {
      this.erroCarregar.set('Vaga não encontrada.');
      return;
    }
    this.vagasService.buscar(id).subscribe({
      next: (vaga) => this.vaga.set(vaga),
      error: (e) => this.erroCarregar.set(lerErroApi(e).mensagem),
    });
  }

  private carregarMinhaCandidatura(): void {
    const id = Number(this.id());
    this.candidaturasService.minhas().subscribe({
      next: (lista) => {
        const minha = lista.find((c) => c.vaga.id === id) ?? null;
        this.candidatura.set(minha);
        // sugere o último telefone usado em outra candidatura
        if (!minha && lista.length && !this.form.controls.telefone.value) {
          this.form.controls.telefone.setValue(lista[0].telefone);
        }
      },
      error: () => {},
    });
  }

  invalido(campo: 'telefone' | 'mensagem'): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  candidatar(): void {
    const vaga = this.vaga();
    if (!vaga) return;
    this.erroEnvio.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.enviando.set(true);
    this.candidaturasService.candidatar(vaga.id, this.form.getRawValue()).subscribe({
      next: (c) => {
        this.candidatura.set(c);
        this.acabouDeEnviar.set(true);
        this.enviando.set(false);
      },
      error: (e) => {
        const erro = lerErroApi(e);
        this.enviando.set(false);
        if (erro.status === 409) {
          // já tinha se candidatado (ex.: em outra aba): mostra a candidatura existente
          this.carregarMinhaCandidatura();
          return;
        }
        if (erro.status === 422) {
          // a vaga encerrou enquanto a página estava aberta
          this.carregarVaga();
        }
        this.erroEnvio.set(erro.mensagem);
        aplicarErrosDeCampo(this.form, erro.campos);
      },
    });
  }
}
