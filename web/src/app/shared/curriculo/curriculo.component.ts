import { Component, inject, input, signal } from '@angular/core';
import { CandidaturasService } from '../../core/candidaturas.service';
import { abrirEmNovaAba, formatarTamanho, nomeDoCabecalho, salvarArquivo } from '../../core/arquivos';
import { ArquivoResumo } from '../../core/models';

/**
 * Currículo de uma candidatura: mostra tipo e tamanho e deixa abrir ou baixar.
 * O arquivo é protegido (precisa do token), por isso é baixado pelo HttpClient
 * e não por um link comum.
 */
@Component({
  selector: 'app-curriculo',
  template: `
    <span class="curriculo">
      <i class="bi" [class.bi-file-earmark-pdf]="ehPdf()" [class.bi-file-earmark-image]="!ehPdf()" aria-hidden="true"></i>
      <span class="info">Currículo {{ ehPdf() ? 'PDF' : 'em imagem' }}, {{ tamanho() }}</span>
      <button type="button" class="btn btn-sm btn-link" (click)="abrir()" [disabled]="carregando()">Abrir</button>
      <button type="button" class="btn btn-sm btn-link" (click)="baixar()" [disabled]="carregando()"
              [attr.aria-label]="'Baixar currículo'"><i class="bi bi-download" aria-hidden="true"></i></button>
      @if (erro(); as mensagem) {
        <span class="erro" role="alert">{{ mensagem }}</span>
      }
    </span>
  `,
  styles: `
    .curriculo {
      display: inline-flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0.15rem 0.5rem;
      font-size: 0.9rem;
    }
    .bi { color: var(--pinhao); font-size: 1.1rem; }
    .info { color: var(--tinta-suave); }
    .btn-link { --bs-btn-padding-x: 0.2rem; --bs-btn-padding-y: 0; font-weight: 600; }
    .erro { color: #b3362f; flex-basis: 100%; }
  `,
})
export class CurriculoComponent {
  private readonly candidaturasService = inject(CandidaturasService);

  readonly candidaturaId = input.required<number>();
  readonly arquivo = input.required<ArquivoResumo>();

  protected readonly carregando = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected ehPdf(): boolean {
    return this.arquivo().tipo === 'application/pdf';
  }

  protected tamanho(): string {
    return formatarTamanho(this.arquivo().tamanho);
  }

  abrir(): void {
    const aba = abrirEmNovaAba(); // abre já no clique, senão o navegador bloqueia
    this.buscar((blob, nome) => aba.mostrar(blob, nome), () => aba.cancelar());
  }

  baixar(): void {
    this.buscar((blob, nome) => salvarArquivo(blob, nome));
  }

  private buscar(usar: (blob: Blob, nome: string) => void, aoFalhar?: () => void): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.candidaturasService.baixarCurriculo(this.candidaturaId()).subscribe({
      next: (resposta) => {
        const nome = nomeDoCabecalho(resposta.headers.get('Content-Disposition'), 'curriculo');
        usar(resposta.body!, nome);
        this.carregando.set(false);
      },
      error: (e) => {
        aoFalhar?.();
        this.erro.set(e?.status === 404 ? 'O currículo não está mais disponível.' : 'Não foi possível baixar o currículo.');
        this.carregando.set(false);
      },
    });
  }
}
