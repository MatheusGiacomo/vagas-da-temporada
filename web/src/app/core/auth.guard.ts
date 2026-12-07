import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Perfil } from './models';
import { AuthService } from './auth.service';

/** Só deixa entrar quem está logado; os outros vão para o login. */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.logado()) return true;
  return inject(Router).createUrlTree(['/login'], { queryParams: { voltar: state.url } });
};

/**
 * Só deixa entrar quem está logado com um destes perfis.
 * Logado com outro perfil vai para a página inicial dele.
 */
export function perfilGuard(...perfis: Perfil[]): CanActivateFn {
  return (route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.logado()) {
      const tipo = perfis.includes('EMPRESA') ? 'empresa' : 'candidato';
      return router.createUrlTree(['/login'], { queryParams: { voltar: state.url, tipo } });
    }
    const perfil = auth.usuario()?.perfil;
    return perfil && perfis.includes(perfil) ? true : router.parseUrl(auth.rotaInicial());
  };
}

/** Login e cadastro: quem já está logado vai direto para a sua página inicial. */
export const visitanteGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.logado() ? inject(Router).parseUrl(auth.rotaInicial()) : true;
};
