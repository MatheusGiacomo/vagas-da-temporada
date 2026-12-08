import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { authGuard, perfilGuard, visitanteGuard } from './core/auth.guard';
import { AuthService } from './core/auth.service';

const SUFIXO = ' · Vagas da Temporada';

export const routes: Routes = [
  // ---------- públicas ----------
  {
    path: '',
    pathMatch: 'full',
    title: 'Vagas da Temporada · Campos do Jordão',
    loadComponent: () => import('./pages/landing/landing.component').then((m) => m.LandingComponent),
  },
  {
    path: 'vagas',
    title: 'Vagas abertas' + SUFIXO,
    loadComponent: () => import('./pages/vagas/vagas.component').then((m) => m.VagasComponent),
  },
  {
    path: 'vagas/:id',
    title: 'Vaga' + SUFIXO,
    loadComponent: () => import('./pages/vaga-detalhe/vaga-detalhe.component').then((m) => m.VagaDetalheComponent),
  },

  // ---------- visitante ----------
  {
    path: 'login',
    title: 'Entrar' + SUFIXO,
    canActivate: [visitanteGuard],
    loadComponent: () => import('./pages/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'cadastro',
    title: 'Criar conta' + SUFIXO,
    canActivate: [visitanteGuard],
    loadComponent: () => import('./pages/cadastro/cadastro.component').then((m) => m.CadastroComponent),
  },
  {
    path: 'cadastro/empresa',
    title: 'Cadastrar empresa' + SUFIXO,
    canActivate: [visitanteGuard],
    loadComponent: () =>
      import('./pages/cadastro-empresa/cadastro-empresa.component').then((m) => m.CadastroEmpresaComponent),
  },

  // "Meu painel": cada perfil vai para a sua página (visitante vai para o login)
  {
    path: 'inicio',
    redirectTo: () => inject(AuthService).rotaInicial(),
  },

  // ---------- qualquer pessoa logada ----------
  {
    path: 'perfil',
    title: 'Meu perfil' + SUFIXO,
    canActivate: [authGuard],
    loadComponent: () => import('./pages/perfil/perfil.component').then((m) => m.PerfilComponent),
  },

  // ---------- candidato ----------
  {
    path: 'minhas-candidaturas',
    title: 'Minhas candidaturas' + SUFIXO,
    canActivate: [perfilGuard('CANDIDATO')],
    loadComponent: () =>
      import('./pages/minhas-candidaturas/minhas-candidaturas.component').then((m) => m.MinhasCandidaturasComponent),
  },

  // ---------- empresa ----------
  {
    path: 'empresa',
    canActivate: [perfilGuard('EMPRESA')],
    children: [
      {
        path: '',
        title: 'Minhas vagas' + SUFIXO,
        loadComponent: () => import('./pages/empresa/painel/painel.component').then((m) => m.PainelEmpresaComponent),
      },
      {
        path: 'vagas/nova',
        title: 'Publicar vaga' + SUFIXO,
        loadComponent: () => import('./pages/empresa/vaga-form/vaga-form.component').then((m) => m.VagaFormComponent),
      },
      {
        path: 'vagas/:id/editar',
        title: 'Editar vaga' + SUFIXO,
        loadComponent: () => import('./pages/empresa/vaga-form/vaga-form.component').then((m) => m.VagaFormComponent),
      },
      {
        path: 'vagas/:id/candidatos',
        title: 'Candidatos' + SUFIXO,
        loadComponent: () =>
          import('./pages/empresa/candidatos/candidatos.component').then((m) => m.CandidatosComponent),
      },
    ],
  },

  // ---------- admin ----------
  {
    path: 'admin',
    title: 'Usuários' + SUFIXO,
    canActivate: [perfilGuard('ADMIN')],
    loadComponent: () => import('./pages/admin/admin.component').then((m) => m.AdminComponent),
  },

  { path: '**', redirectTo: '' },
];
