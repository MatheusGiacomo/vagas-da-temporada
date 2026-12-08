import { Component, OnDestroy, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { ArquivoPreparado, ErroArquivo, TIPOS_FOTO, formatarTamanho, prepararFoto } from '../../core/arquivos';
import { lerErroApi } from '../../core/erro-api';
import { AvatarComponent } from '../../shared/avatar/avatar.component';

/** Perfil de quem está logado: foto (candidato) ou logotipo (empresa). */
@Component({
  selector: 'app-perfil',
  imports: [RouterLink, AvatarComponent],
  templateUrl: './perfil.component.html',
  styleUrl: './perfil.component.css',
})
export class PerfilComponent implements OnDestroy {
  protected readonly auth = inject(AuthService);

  protected readonly tipos = TIPOS_FOTO;
  protected readonly formatarTamanho = formatarTamanho;

  /** Foto escolhida e já reduzida, esperando o "Salvar". */
  protected readonly escolhida = signal<ArquivoPreparado | null>(null);
  protected readonly previa = signal<string | null>(null);
  protected readonly preparando = signal(false);
  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly mensagem = signal<string | null>(null);

  protected readonly palavra = computed(() => (this.auth.ehEmpresa() ? 'logotipo' : 'foto'));
  protected readonly rotuloPerfil = computed(() => {
    switch (this.auth.perfil()) {
      case 'EMPRESA':
        return 'Empresa';
      case 'ADMIN':
        return 'Administrador';
      default:
        return 'Candidato';
    }
  });

  async escolher(evento: Event): Promise<void> {
    const campo = evento.target as HTMLInputElement;
    const arquivo = campo.files?.[0];
    campo.value = ''; // permite escolher o mesmo arquivo de novo
    if (!arquivo) return;

    this.erro.set(null);
    this.mensagem.set(null);
    this.preparando.set(true);
    try {
      // empresa: o logotipo inteiro cabe no quadrado; pessoa: recorta o centro
      const pronta = await prepararFoto(arquivo, this.auth.ehEmpresa() ? 'conter' : 'cobrir');
      this.trocarPrevia(pronta);
    } catch (e) {
      this.erro.set(e instanceof ErroArquivo ? e.message : 'Não foi possível abrir esta imagem.');
    } finally {
      this.preparando.set(false);
    }
  }

  salvar(): void {
    const foto = this.escolhida();
    if (!foto) return;
    this.enviando.set(true);
    this.erro.set(null);
    this.auth.trocarFoto(foto.blob, foto.nome).subscribe({
      next: () => {
        this.trocarPrevia(null);
        this.mensagem.set(this.auth.ehEmpresa() ? 'Logotipo atualizado.' : 'Foto atualizada.');
        this.enviando.set(false);
      },
      error: (e) => {
        const erro = lerErroApi(e);
        this.erro.set(erro.campos?.['foto'] ?? erro.mensagem);
        this.enviando.set(false);
      },
    });
  }

  cancelar(): void {
    this.trocarPrevia(null);
  }

  remover(): void {
    if (!confirm(`Remover ${this.auth.ehEmpresa() ? 'o logotipo' : 'a foto'}?`)) return;
    this.enviando.set(true);
    this.auth.removerFoto().subscribe({
      next: () => {
        this.mensagem.set(this.auth.ehEmpresa() ? 'Logotipo removido.' : 'Foto removida.');
        this.enviando.set(false);
      },
      error: (e) => {
        this.erro.set(lerErroApi(e).mensagem);
        this.enviando.set(false);
      },
    });
  }

  ngOnDestroy(): void {
    this.trocarPrevia(null);
  }

  /** Guarda a foto escolhida e cria (ou libera) a URL temporária da prévia. */
  private trocarPrevia(foto: ArquivoPreparado | null): void {
    const anterior = this.previa();
    if (anterior) URL.revokeObjectURL(anterior);
    this.escolhida.set(foto);
    this.previa.set(foto ? URL.createObjectURL(foto.blob) : null);
  }
}
