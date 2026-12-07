import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { aplicarErrosDeCampo, lerErroApi } from '../../core/erro-api';
import { PainelTemporadaComponent } from '../../shared/painel-temporada/painel-temporada.component';

type Tipo = 'candidato' | 'empresa';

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
  readonly tipo = input<string>();

  /** Opção escolhida: "Procuro vaga" ou "Sou empresa". */
  protected readonly tipoEscolhido = signal<Tipo>('candidato');
  protected readonly ehEmpresa = computed(() => this.tipoEscolhido() === 'empresa');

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
    if (this.tipo() === 'empresa') this.tipoEscolhido.set('empresa');
  }

  escolher(tipo: Tipo): void {
    this.tipoEscolhido.set(tipo);
    this.erro.set(null);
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
    const perfil = this.ehEmpresa() ? 'EMPRESA' : 'CANDIDATO';
    this.auth.login({ ...this.form.getRawValue(), perfil }).subscribe({
      next: () => {
        const destino = this.voltar();
        // só aceita caminhos internos ("/vagas/3"), nunca "//site-externo.com"
        const seguro = destino && destino.startsWith('/') && !destino.startsWith('//');
        this.router.navigateByUrl(seguro ? destino : this.auth.rotaInicial());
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
