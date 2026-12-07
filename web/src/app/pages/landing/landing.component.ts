import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { lerErroApi } from '../../core/erro-api';
import { Resumo, Segmento, Vaga } from '../../core/models';
import { SEGMENTOS } from '../../core/rotulos';
import { VagaLinhaComponent } from '../../shared/vaga-linha/vaga-linha.component';
import { VagasService } from '../../core/vagas.service';

type Movimento = 'alta' | 'media' | 'baixa';

interface MesTemporada {
  sigla: string;
  nome: string;
  movimento: Movimento;
  nota?: string;
}

/** Página inicial pública: busca, vagas recentes, como funciona e o calendário da temporada. */
@Component({
  selector: 'app-landing',
  imports: [FormsModule, RouterLink, VagaLinhaComponent],
  templateUrl: './landing.component.html',
  styleUrl: './landing.component.css',
})
export class LandingComponent implements OnInit {
  private readonly vagasService = inject(VagasService);
  private readonly router = inject(Router);
  protected readonly auth = inject(AuthService);

  protected readonly segmentos = SEGMENTOS;
  protected readonly procurados = ['Garçom', 'Recepcionista', 'Camareira', 'Vendedor', 'Cozinha'];

  protected cargo = '';
  protected segmento: Segmento | '' = '';

  protected readonly vagas = signal<Vaga[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly resumo = signal<Resumo | null>(null);

  /** Movimento turístico aproximado ao longo do ano (qualitativo, não é estatística). */
  protected readonly meses: MesTemporada[] = [
    { sigla: 'jan', nome: 'janeiro', movimento: 'media', nota: 'Férias de verão' },
    { sigla: 'fev', nome: 'fevereiro', movimento: 'baixa' },
    { sigla: 'mar', nome: 'março', movimento: 'baixa' },
    { sigla: 'abr', nome: 'abril', movimento: 'baixa' },
    { sigla: 'mai', nome: 'maio', movimento: 'media', nota: 'Contratações' },
    { sigla: 'jun', nome: 'junho', movimento: 'alta' },
    { sigla: 'jul', nome: 'julho', movimento: 'alta', nota: 'Festival de Inverno' },
    { sigla: 'ago', nome: 'agosto', movimento: 'baixa' },
    { sigla: 'set', nome: 'setembro', movimento: 'baixa' },
    { sigla: 'out', nome: 'outubro', movimento: 'baixa' },
    { sigla: 'nov', nome: 'novembro', movimento: 'baixa' },
    { sigla: 'dez', nome: 'dezembro', movimento: 'media', nota: 'Fim de ano' },
  ];

  protected readonly rotuloMovimento: Record<Movimento, string> = {
    alta: 'alta temporada',
    media: 'movimento médio',
    baixa: 'baixa temporada',
  };

  ngOnInit(): void {
    this.vagasService.pesquisar().subscribe({
      next: (lista) => this.vagas.set(lista.slice(0, 5)),
      error: (e) => {
        this.erro.set(lerErroApi(e).mensagem);
        this.vagas.set([]);
      },
    });
    this.vagasService.resumo().subscribe({
      next: (r) => this.resumo.set(r),
      error: () => this.resumo.set(null),
    });
  }

  pesquisar(): void {
    this.router.navigate(['/vagas'], {
      queryParams: {
        cargo: this.cargo.trim() || null,
        segmento: this.segmento || null,
      },
    });
  }

  plural(n: number, um: string, varios: string): string {
    return `${n} ${n === 1 ? um : varios}`;
  }
}
