import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Só deixa entrar quem está logado; os outros vão para o login. */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.logado()) return true;
  return inject(Router).createUrlTree(['/login'], { queryParams: { voltar: state.url } });
};

/** Login e cadastro: quem já está logado vai direto para o início. */
export const visitanteGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.logado() ? inject(Router).createUrlTree(['/inicio']) : true;
};
