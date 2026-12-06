import { Component, OnInit, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { aplicarErrosDeCampo, lerErroApi } from '../../core/erro-api';
import { PainelTemporadaComponent } from '../../shared/painel-temporada/painel-temporada.component';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink, PainelTemporadaComponent],
  templateUrl: './login.component.html',
})
export class LoginComponent implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  // query params da URL (withComponentInputBinding)
  readonly email = input<string>();
  readonly cadastro = input<string>();
  readonly motivo = input<string>();
  readonly voltar = input<string>();

  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly mostrarSenha = signal(false);

  protected readonly form = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
    senha: ['', [Validators.required]],
  });

  ngOnInit(): void {
    const email = this.email();
    if (email) this.form.controls.email.setValue(email);
  }

  invalido(campo: 'email' | 'senha'): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  entrar(): void {
    this.erro.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.enviando.set(true);
    this.auth.login(this.form.getRawValue()).subscribe({
      next: () => {
        const destino = this.voltar();
        this.router.navigateByUrl(destino && destino.startsWith('/') ? destino : '/inicio');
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
