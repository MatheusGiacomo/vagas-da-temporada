import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { aplicarErrosDeCampo, lerErroApi } from '../../../core/erro-api';
import { TipoContrato, Vaga, VagaRequest } from '../../../core/models';
import { TIPOS_CONTRATO, hojeIso, periodoSalario } from '../../../core/rotulos';
import { dataNaoPassada } from '../../../core/validadores';
import { VagasService } from '../../../core/vagas.service';

type Campo = keyof VagaRequest;

/** Publicar vaga (/empresa/vagas/nova) e editar vaga (/empresa/vagas/:id/editar). */
@Component({
  selector: 'app-vaga-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './vaga-form.component.html',
  styleUrl: './vaga-form.component.css',
})
export class VagaFormComponent implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly vagasService = inject(VagasService);
  private readonly router = inject(Router);

  /** :id da rota; vazio = vaga nova. */
  readonly id = input<string>();

  protected readonly tipos = TIPOS_CONTRATO;
  protected readonly hoje = hojeIso();
  protected readonly editando = computed(() => !!this.id());

  protected readonly carregando = signal(false);
  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly naoEncontrada = signal(false);
  /** Vaga carregada para edição. */
  protected readonly original = signal<Vaga | null>(null);
  /** Regra de negócio: vaga encerrada não pode ser editada (a API responde 422). */
  protected readonly bloqueada = computed(() => !!this.original()?.encerrada);

  protected readonly form = this.fb.group({
    cargo: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(100)]],
    descricao: ['', [Validators.required, Validators.minLength(20), Validators.maxLength(2000)]],
    tipoContrato: this.fb.control<TipoContrato>('TEMPORARIO', [Validators.required]),
    salario: this.fb.control<number | null>(null, [Validators.required, Validators.min(1), Validators.max(99999999)]),
    quantidade: this.fb.control<number | null>(1, [Validators.required, Validators.min(1), Validators.max(500)]),
    dataLimite: ['', [Validators.required, dataNaoPassada(hojeIso)]],
  });

  private readonly tipoAtual = toSignal(this.form.controls.tipoContrato.valueChanges, {
    initialValue: this.form.controls.tipoContrato.value,
  });
  protected readonly periodo = computed(() => periodoSalario(this.tipoAtual()));

  ngOnInit(): void {
    const id = Number(this.id());
    if (!this.editando()) return;

    this.carregando.set(true);
    // busca entre as vagas da própria empresa: vaga de outra empresa não aparece
    this.vagasService.minhasVagas().subscribe({
      next: (lista) => {
        const vaga = lista.find((v) => v.id === id) ?? null;
        this.carregando.set(false);
        if (!vaga) {
          this.naoEncontrada.set(true);
          return;
        }
        this.original.set(vaga);
        this.form.setValue({
          cargo: vaga.cargo,
          descricao: vaga.descricao,
          tipoContrato: vaga.tipoContrato,
          salario: vaga.salario,
          quantidade: vaga.quantidade,
          dataLimite: vaga.dataLimite,
        });
        if (vaga.encerrada) this.form.disable();
      },
      error: (e) => {
        this.carregando.set(false);
        this.erro.set(lerErroApi(e).mensagem);
      },
    });
  }

  invalido(campo: Campo): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  tem(campo: Campo, erro: string): boolean {
    return this.form.controls[campo].hasError(erro);
  }

  erroApi(campo: Campo): string | null {
    return this.form.controls[campo].getError('api') ?? null;
  }

  salvar(): void {
    this.erro.set(null);
    if (this.bloqueada()) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const valor = this.form.getRawValue();
    const dados: VagaRequest = {
      cargo: valor.cargo.trim(),
      descricao: valor.descricao.trim(),
      tipoContrato: valor.tipoContrato,
      salario: Number(valor.salario),
      quantidade: Number(valor.quantidade),
      dataLimite: valor.dataLimite,
    };

    const original = this.original();
    const requisicao = original ? this.vagasService.atualizar(original.id, dados) : this.vagasService.criar(dados);

    this.enviando.set(true);
    requisicao.subscribe({
      next: () => {
        this.router.navigate(['/empresa'], { queryParams: { aviso: original ? 'editada' : 'criada' } });
      },
      error: (e) => {
        const erro = lerErroApi(e);
        this.erro.set(erro.mensagem);
        aplicarErrosDeCampo(this.form, erro.campos);
        if (erro.status === 422 && original) {
          // encerrou enquanto a página estava aberta
          this.original.set({ ...original, encerrada: true });
          this.form.disable();
        }
        this.enviando.set(false);
      },
    });
  }
}
