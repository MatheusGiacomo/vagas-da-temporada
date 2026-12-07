import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

/** Mesmo formato aceito pela API: DDD + 8 ou 9 dígitos, com ou sem pontuação. */
const REGEX_TELEFONE = /^\(?\d{2}\)?[\s-]?9?\d{4}[\s-]?\d{4}$/;

export const telefoneValido: ValidatorFn = (c: AbstractControl): ValidationErrors | null => {
  const valor = String(c.value ?? '').trim();
  return !valor || REGEX_TELEFONE.test(valor) ? null : { telefone: true };
};

/** Confere os dois dígitos verificadores do CNPJ (a API confere de novo). */
export const cnpjValido: ValidatorFn = (c: AbstractControl): ValidationErrors | null => {
  const valor = String(c.value ?? '').trim();
  if (!valor) return null;
  if (!/^[\d./-]+$/.test(valor)) return { cnpj: true };

  const d = valor.replace(/\D/g, '');
  if (d.length !== 14 || /^(\d)\1{13}$/.test(d)) return { cnpj: true };

  const calcular = (base: string) => {
    const pesos = base.length === 12 ? [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2] : [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2];
    const soma = base.split('').reduce((total, n, i) => total + Number(n) * pesos[i], 0) % 11;
    return soma < 2 ? 0 : 11 - soma;
  };
  const dv1 = calcular(d.slice(0, 12));
  const dv2 = calcular(d.slice(0, 12) + dv1);
  return d.endsWith(`${dv1}${dv2}`) ? null : { cnpj: true };
};

/** Data no formato yyyy-MM-dd que não esteja no passado. */
export function dataNaoPassada(hoje: () => string): ValidatorFn {
  return (c: AbstractControl): ValidationErrors | null => {
    const valor = String(c.value ?? '');
    return !valor || valor >= hoje() ? null : { passado: true };
  };
}
