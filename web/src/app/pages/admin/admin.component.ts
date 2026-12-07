import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { AuthService } from '../../core/auth.service';
import { lerErroApi } from '../../core/erro-api';
import { Usuario } from '../../core/models';

@Component({
  selector: 'app-inicio',
  imports: [DatePipe],
  templateUrl: './inicio.component.html',
  styleUrl: './inicio.component.css',
})
export class InicioComponent implements OnInit {
  protected readonly auth = inject(AuthService);

  protected readonly usuarios = signal<Usuario[]>([]);
  protected readonly erroUsuarios = signal<string | null>(null);

  ngOnInit(): void {
    // Atualiza os dados do usuário logado; o resultado vai para os logs, não para a tela.
    this.auth.eu().subscribe({ error: () => {} });

    if (this.auth.ehAdmin()) {
      this.auth.listarUsuarios().subscribe({
        next: (lista) => this.usuarios.set(lista),
        error: (e) => this.erroUsuarios.set(lerErroApi(e).mensagem),
      });
    }
  }

  primeiroNome(nome: string | undefined): string {
    return nome?.split(' ')[0] ?? '';
  }
}
