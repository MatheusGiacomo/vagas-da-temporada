import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { CandidaturasService } from '../../core/candidaturas.service';
import { lerErroApi } from '../../core/erro-api';
import { Segmento, Vaga } from '../../core/models';
import { SEGMENTOS, rotuloSegmento } from '../../core/rotulos';
import { VagasService } from '../../core/vagas.service';
import { VagaLinhaComponent } from '../../shared/vaga-linha/vaga-linha.component';

/** Pesquisa pública de vagas. Os filtros ficam na URL (?cargo=&segmento=), então o link pode ser compartilhado. */
@Component({
  selector: 'app-vagas',
  imports: [FormsModule, RouterLink, VagaLinhaComponent],
  templateUrl: './vagas.component.html',
  styleUrl: './vagas.component.css',
})
export class VagasComponent {
  private readonly vagasService = inject(VagasService);
  private readonly candidaturasService = inject(CandidaturasService);
  private readonly router = inject(Router);
  protected readonly auth = inject(AuthService);

  // query params da URL (withComponentInputBinding)
  readonly cargo = input<string>();
  readonly segmento = input<string>();

  protected readonly segmentos = SEGMENTOS;
  protected campoCargo = '';
  protected campoSegmento: Segmento | '' = '';

  protected readonly vagas = signal<Vaga[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  /** Ids das vagas em que o candidato logado já se candidatou. */
  protected readonly candidatadas = signal<Set<number>>(new Set());

  protected readonly temFiltro = computed(() => !!this.cargo()?.trim() || !!this.segmentoValido());

  protected readonly descricaoFiltro = computed(() => {
    const partes: string[] = [];
    const cargo = this.cargo()?.trim();
    const segmento = this.segmentoValido();
    if (cargo) partes.push(`"${cargo}"`);
    if (segmento) partes.push(rotuloSegmento(segmento));
    return partes.join(' em ');
  });

  constructor() {
    // Toda vez que a URL muda, preenche o formulário e pesquisa de novo.
    effect(() => {
      const cargo = this.cargo() ?? '';
      const segmento = this.segmentoValido();
      this.campoCargo = cargo;
      this.campoSegmento = segmento ?? '';
      this.carregar(cargo, segmento);
    });

    if (this.auth.ehCandidato()) {
      this.candidaturasService.minhas().subscribe({
        next: (lista) => this.candidatadas.set(new Set(lista.map((c) => c.vaga.id))),
        error: () => {},
      });
    }
  }

  private segmentoValido(): Segmento | null {
    const s = this.segmento();
    return SEGMENTOS.some((i) => i.valor === s) ? (s as Segmento) : null;
  }

  private carregar(cargo: string, segmento: Segmento | null): void {
    this.vagas.set(null);
    this.erro.set(null);
    this.vagasService.pesquisar({ cargo, segmento }).subscribe({
      next: (lista) => this.vagas.set(lista),
      error: (e) => {
        this.erro.set(lerErroApi(e).mensagem);
        this.vagas.set([]);
      },
    });
  }

  pesquisar(): void {
    this.router.navigate(['/vagas'], {
      queryParams: { cargo: this.campoCargo.trim() || null, segmento: this.campoSegmento || null },
    });
  }

  escolherSegmento(valor: Segmento | ''): void {
    this.campoSegmento = valor;
    this.pesquisar();
  }
}
