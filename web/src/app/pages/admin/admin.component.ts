import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { AuthService } from '../../core/auth.service';
import { lerErroApi } from '../../core/erro-api';
import { Perfil, Usuario } from '../../core/models';

/** Página do administrador: lista de usuários (rota protegida por @PreAuthorize na API). */
@Component({
  selector: 'app-admin',
  imports: [DatePipe],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css',
})
export class AdminComponent implements OnInit {
  protected readonly auth = inject(AuthService);

  protected readonly usuarios = signal<Usuario[] | null>(null);
  protected readonly erro = signal<string | null>(null);

  protected readonly totais = computed(() => {
    const lista = this.usuarios() ?? [];
    const conta = (p: Perfil) => lista.filter((u) => u.perfil === p).length;
    return { candidatos: conta('CANDIDATO'), empresas: conta('EMPRESA') };
  });

  protected readonly rotuloPerfil: Record<Perfil, string> = {
    ADMIN: 'Administrador',
    CANDIDATO: 'Candidato',
    EMPRESA: 'Empresa',
  };

  ngOnInit(): void {
    // Atualiza os dados do usuário logado (mostra no log que o token funciona).
    this.auth.eu().subscribe({ error: () => {} });

    this.auth.listarUsuarios().subscribe({
      next: (lista) => this.usuarios.set(lista),
      error: (e) => {
        this.erro.set(lerErroApi(e).mensagem);
        this.usuarios.set([]);
      },
    });
  }
}
