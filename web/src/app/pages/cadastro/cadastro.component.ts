import { Component, inject, input, signal } from '@angular/core';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { aplicarErrosDeCampo, lerErroApi } from '../../core/erro-api';
import { PainelTemporadaComponent } from '../../shared/painel-temporada/painel-temporada.component';

type Campo = 'nome' | 'email' | 'senha' | 'confirmacao';

/** Confere se "confirmação" é igual à senha. */
const senhasIguais: ValidatorFn = (grupo: AbstractControl): ValidationErrors | null => {
  const senha = grupo.get('senha')?.value;
  const confirmacao = grupo.get('confirmacao');
  if (!confirmacao) return null;

  const erros = { ...(confirmacao.errors ?? {}) };
  if (confirmacao.value && senha !== confirmacao.value) {
    erros['diferente'] = true;
  } else {
    delete erros['diferente'];
  }
  confirmacao.setErrors(Object.keys(erros).length ? erros : null);
  return null;
};

@Component({
  selector: 'app-cadastro',
  imports: [ReactiveFormsModule, RouterLink, PainelTemporadaComponent],
  templateUrl: './cadastro.component.html',
})
export class CadastroComponent {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Página para voltar depois do login (ex.: a vaga em que a pessoa queria se candidatar). */
  readonly voltar = input<string>();

  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly mostrarSenha = signal(false);

  protected readonly form = this.fb.group(
    {
      nome: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(100)]],
      email: ['', [Validators.required, Validators.email, Validators.maxLength(120)]],
      senha: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(60)]],
      confirmacao: ['', [Validators.required]],
    },
    { validators: senhasIguais },
  );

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

  criarConta(): void {
    this.erro.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { nome, email, senha } = this.form.getRawValue();
    this.enviando.set(true);

    this.auth.cadastrarCandidato({ nome, email, senha }).subscribe({
      next: (usuario) => {
        this.router.navigate(['/login'], {
          queryParams: { cadastro: 'ok', email: usuario.email, tipo: 'candidato', voltar: this.voltar() || null },
        });
      },
      error: (e) => {
        const erro = lerErroApi(e);
        this.erro.set(erro.mensagem);
        aplicarErrosDeCampo(this.form, erro.campos);
        this.enviando.set(false);
      },
    });
  }
}
