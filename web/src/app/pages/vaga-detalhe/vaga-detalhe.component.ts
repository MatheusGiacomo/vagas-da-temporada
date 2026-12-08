import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpEventType } from '@angular/common/http';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { CandidaturasService } from '../../core/candidaturas.service';
import { aplicarErrosDeCampo, lerErroApi } from '../../core/erro-api';
import { ArquivoResumo, Candidatura, Vaga } from '../../core/models';
import { ArquivoPreparado, ErroArquivo, TIPOS_CURRICULO, formatarTamanho, prepararCurriculo } from '../../core/arquivos';
import { AvatarComponent } from '../../shared/avatar/avatar.component';
import { periodoSalario, rotuloContrato, rotuloSegmento, rotuloStatus, textoPrazo } from '../../core/rotulos';
import { telefoneValido } from '../../core/validadores';
import { VagasService } from '../../core/vagas.service';

@Component({
  selector: 'app-vaga-detalhe',
  imports: [ReactiveFormsModule, RouterLink, CurrencyPipe, DatePipe, AvatarComponent],
  templateUrl: './vaga-detalhe.component.html',
  styleUrl: './vaga-detalhe.component.css',
})
export class VagaDetalheComponent implements OnInit {
  private readonly vagasService = inject(VagasService);
  private readonly candidaturasService = inject(CandidaturasService);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly auth = inject(AuthService);

  /** :id da rota (withComponentInputBinding). */
  readonly id = input.required<string>();

  protected readonly vaga = signal<Vaga | null>(null);
  protected readonly erroCarregar = signal<string | null>(null);

  /** Candidatura do candidato logado nesta vaga, se houver. */
  protected readonly candidatura = signal<Candidatura | null>(null);
  protected readonly acabouDeEnviar = signal(false);
  /** Id da empresa logada (só quando o perfil é EMPRESA). */
  private readonly idEmpresaLogada = signal<number | null>(null);
  /** A empresa logada é a dona desta vaga? Não importa qual resposta chega primeiro. */
  protected readonly ehDona = computed(() => {
    const vaga = this.vaga();
    return !!vaga && vaga.empresa.id === this.idEmpresaLogada();
  });

  protected readonly enviando = signal(false);
  protected readonly erroEnvio = signal<string | null>(null);
  /** Progresso do envio do currículo, de 0 a 100 (null = sem envio em andamento). */
  protected readonly progresso = signal<number | null>(null);

  // ---------- currículo ----------
  protected readonly tiposCurriculo = TIPOS_CURRICULO;
  protected readonly formatarTamanho = formatarTamanho;
  /** Último currículo que o candidato já enviou (pode ser reaproveitado sem enviar de novo). */
  protected readonly curriculoAnterior = signal<(ArquivoResumo & { cargo: string }) | null>(null);
  protected readonly opcaoCurriculo = signal<'anterior' | 'novo' | 'nenhum'>('novo');
  protected readonly curriculoNovo = signal<ArquivoPreparado | null>(null);
  protected readonly preparandoCurriculo = signal(false);
  protected readonly erroCurriculo = signal<string | null>(null);

  protected readonly rotuloSegmento = rotuloSegmento;
  protected readonly rotuloContrato = rotuloContrato;
  protected readonly rotuloStatus = rotuloStatus;
  protected readonly periodoSalario = periodoSalario;
  protected readonly prazo = computed(() => {
    const v = this.vaga();
    return v ? textoPrazo(v.dataLimite) : '';
  });

  protected readonly form = this.fb.group({
    telefone: ['', [Validators.required, telefoneValido]],
    mensagem: ['', [Validators.maxLength(500)]],
  });

  ngOnInit(): void {
    this.carregarVaga();

    if (this.auth.ehCandidato()) {
      this.carregarMinhaCandidatura();
    }
    if (this.auth.ehEmpresa()) {
      this.vagasService.minhaEmpresa().subscribe({
        next: (empresa) => this.idEmpresaLogada.set(empresa.id),
        error: () => {},
      });
    }
  }

  private carregarVaga(): void {
    const id = Number(this.id());
    if (!Number.isInteger(id) || id <= 0) {
      this.erroCarregar.set('Vaga não encontrada.');
      return;
    }
    this.vagasService.buscar(id).subscribe({
      next: (vaga) => this.vaga.set(vaga),
      error: (e) => this.erroCarregar.set(lerErroApi(e).mensagem),
    });
  }

  private carregarMinhaCandidatura(): void {
    const id = Number(this.id());
    this.candidaturasService.minhas().subscribe({
      next: (lista) => {
        const minha = lista.find((c) => c.vaga.id === id) ?? null;
        this.candidatura.set(minha);
        // a lista vem da mais recente para a mais antiga
        const comCurriculo = lista.find((c) => c.curriculo);
        if (!minha && comCurriculo?.curriculo) {
          this.curriculoAnterior.set({ ...comCurriculo.curriculo, cargo: comCurriculo.vaga.cargo });
          this.opcaoCurriculo.set('anterior');
        }
        // sugere o último telefone usado em outra candidatura
        if (!minha && lista.length && !this.form.controls.telefone.value) {
          this.form.controls.telefone.setValue(lista[0].telefone);
        }
      },
      error: () => {},
    });
  }

  invalido(campo: 'telefone' | 'mensagem'): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  /** Prepara o arquivo assim que é escolhido (reduz imagens), para mostrar o tamanho final antes de enviar. */
  async escolherCurriculo(evento: Event): Promise<void> {
    const campo = evento.target as HTMLInputElement;
    const arquivo = campo.files?.[0];
    campo.value = '';
    if (!arquivo) return;

    this.erroCurriculo.set(null);
    this.curriculoNovo.set(null);
    this.preparandoCurriculo.set(true);
    try {
      this.curriculoNovo.set(await prepararCurriculo(arquivo));
      this.opcaoCurriculo.set('novo');
    } catch (e) {
      this.erroCurriculo.set(e instanceof ErroArquivo ? e.message : 'Não foi possível ler o arquivo.');
    } finally {
      this.preparandoCurriculo.set(false);
    }
  }

  tirarCurriculo(): void {
    this.curriculoNovo.set(null);
    this.erroCurriculo.set(null);
  }

  candidatar(): void {
    const vaga = this.vaga();
    if (!vaga) return;
    this.erroEnvio.set(null);
    if (this.form.invalid || this.preparandoCurriculo()) {
      this.form.markAllAsTouched();
      return;
    }

    const opcao = this.opcaoCurriculo();
    const anterior = this.curriculoAnterior();
    const novo = opcao === 'novo' ? this.curriculoNovo() : null;
    const dados = {
      ...this.form.getRawValue(),
      curriculoId: opcao === 'anterior' && anterior ? anterior.id : null,
    };

    this.enviando.set(true);
    this.progresso.set(novo ? 0 : null);
    this.candidaturasService.candidatar(vaga.id, dados, novo).subscribe({
      next: (evento) => {
        if (evento.type === HttpEventType.UploadProgress && evento.total) {
          this.progresso.set(Math.round((100 * evento.loaded) / evento.total));
        } else if (evento.type === HttpEventType.Response && evento.body) {
          this.candidatura.set(evento.body);
          this.acabouDeEnviar.set(true);
          this.enviando.set(false);
          this.progresso.set(null);
        }
      },
      error: (e) => {
        const erro = lerErroApi(e);
        this.enviando.set(false);
        this.progresso.set(null);
        if (erro.campos?.['curriculo']) {
          this.erroCurriculo.set(erro.campos['curriculo']);
        }
        if (erro.status === 409) {
          // já tinha se candidatado (ex.: em outra aba): mostra a candidatura existente
          this.carregarMinhaCandidatura();
          return;
        }
        if (erro.status === 422) {
          // a vaga encerrou enquanto a página estava aberta
          this.carregarVaga();
        }
        this.erroEnvio.set(erro.mensagem);
        aplicarErrosDeCampo(this.form, erro.campos);
      },
    });
  }
}
