import { Component, inject, signal } from '@angular/core';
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
import { Segmento } from '../../core/models';
import { SEGMENTOS, formatarCnpj, formatarTelefone } from '../../core/rotulos';
import { cnpjValido, telefoneValido } from '../../core/validadores';
import { PainelTemporadaComponent } from '../../shared/painel-temporada/painel-temporada.component';

type Campo = 'nome' | 'cnpj' | 'segmento' | 'bairro' | 'telefone' | 'email' | 'senha' | 'confirmacao';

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
  selector: 'app-cadastro-empresa',
  imports: [ReactiveFormsModule, RouterLink, PainelTemporadaComponent],
  templateUrl: './cadastro-empresa.component.html',
})
export class CadastroEmpresaComponent {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly segmentos = SEGMENTOS;
  /** Sugestões no campo de bairro (dá para digitar outro). */
  protected readonly bairros = [
    'Capivari', 'Vila Capivari', 'Alto do Capivari', 'Abernéssia', 'Jaguaribe',
    'Vila Inglesa', 'Descansópolis', 'Vila Albertina', 'Alto da Boa Vista',
  ];

  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly mostrarSenha = signal(false);

  protected readonly form = this.fb.group(
    {
      nome: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(100)]],
      cnpj: ['', [Validators.required, cnpjValido]],
      segmento: this.fb.control<Segmento | ''>('', [Validators.required]),
      bairro: ['', [Validators.required, Validators.maxLength(60)]],
      telefone: ['', [Validators.required, telefoneValido]],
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

  /** Ao sair do campo, mostra o CNPJ e o telefone já com a pontuação. */
  formatar(campo: 'cnpj' | 'telefone'): void {
    const controle = this.form.controls[campo];
    if (controle.valid) {
      controle.setValue(campo === 'cnpj' ? formatarCnpj(controle.value) : formatarTelefone(controle.value));
    }
  }

  cadastrar(): void {
    this.erro.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { nome, cnpj, segmento, bairro, telefone, email, senha } = this.form.getRawValue();
    this.enviando.set(true);

    this.auth.cadastrarEmpresa({ nome, cnpj, segmento: segmento as Segmento, bairro, telefone, email, senha }).subscribe({
      next: (usuario) => {
        this.router.navigate(['/login'], { queryParams: { cadastro: 'ok', email: usuario.email, tipo: 'empresa' } });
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
