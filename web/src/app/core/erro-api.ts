import { HttpErrorResponse } from '@angular/common/http';
import { AbstractControl, FormGroup } from '@angular/forms';
import { ErroApi } from './models';

/** Transforma qualquer erro HTTP em um ErroApi com mensagem em português. */
export function lerErroApi(erro: unknown): ErroApi {
  if (erro instanceof HttpErrorResponse) {
    if (erro.status === 0) {
      return {
        status: 0,
        mensagem: 'Não foi possível falar com a API. Confira se ela está rodando em localhost:8080.',
      };
    }
    const corpo = erro.error as Partial<ErroApi> | null;
    if (corpo && typeof corpo.mensagem === 'string') {
      return { status: erro.status, mensagem: corpo.mensagem, campos: corpo.campos };
    }
    return { status: erro.status, mensagem: `A API respondeu com erro ${erro.status}.` };
  }
  return { status: -1, mensagem: 'Erro inesperado. Tente novamente.' };
}

/**
 * Coloca as mensagens de campo vindas da API nos controles do formulário,
 * para aparecerem embaixo do input certo (ex.: "Já existe uma conta com este e-mail.").
 */
export function aplicarErrosDeCampo(form: FormGroup, campos?: Record<string, string>): void {
  if (!campos) return;
  for (const [nome, mensagem] of Object.entries(campos)) {
    const controle: AbstractControl | null = form.get(nome);
    if (controle) {
      controle.setErrors({ ...(controle.errors ?? {}), api: mensagem });
      controle.markAsTouched();
    }
  }
}
