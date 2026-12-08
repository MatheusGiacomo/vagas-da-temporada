package br.edu.ifsp.vagastemporada.service;

import br.edu.ifsp.vagastemporada.dto.ArquivoBaixado;
import br.edu.ifsp.vagastemporada.dto.ArquivoResumo;
import br.edu.ifsp.vagastemporada.dto.CandidatoResponse;
import br.edu.ifsp.vagastemporada.dto.ResumoResponse;
import br.edu.ifsp.vagastemporada.dto.VagaRequest;
import br.edu.ifsp.vagastemporada.dto.VagaResponse;
import br.edu.ifsp.vagastemporada.exception.RecursoNaoEncontradoException;
import br.edu.ifsp.vagastemporada.exception.VagaEncerradaException;
import br.edu.ifsp.vagastemporada.model.Candidatura;
import br.edu.ifsp.vagastemporada.model.Empresa;
import br.edu.ifsp.vagastemporada.model.Segmento;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.model.Vaga;
import br.edu.ifsp.vagastemporada.repository.CandidaturaRepository;
import br.edu.ifsp.vagastemporada.repository.VagaRepository;
import br.edu.ifsp.vagastemporada.util.Documentos;
import br.edu.ifsp.vagastemporada.util.Planilha;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class VagaService {

    private final VagaRepository vagaRepository;
    private final CandidaturaRepository candidaturaRepository;
    private final EmpresaService empresaService;
    private final ArquivoService arquivoService;
    private final NotificacaoService notificacaoService;

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public VagaService(VagaRepository vagaRepository,
                       CandidaturaRepository candidaturaRepository,
                       EmpresaService empresaService,
                       ArquivoService arquivoService,
                       NotificacaoService notificacaoService) {
        this.vagaRepository = vagaRepository;
        this.candidaturaRepository = candidaturaRepository;
        this.empresaService = empresaService;
        this.arquivoService = arquivoService;
        this.notificacaoService = notificacaoService;
    }

    // ---------- publico ----------

    /** Vagas abertas, filtrando por cargo e segmento (os dois sao opcionais). */
    @Transactional(readOnly = true)
    public List<VagaResponse> pesquisar(String cargo, Segmento segmento) {
        String termo = (cargo == null || cargo.isBlank()) ? null : cargo.trim();
        return vagaRepository.pesquisarAbertas(Vaga.hoje(), termo, segmento).stream()
                .map(VagaResponse::de)
                .toList();
    }

    /** Detalhe de uma vaga (inclusive encerrada, para quem tem o link). */
    @Transactional(readOnly = true)
    public VagaResponse buscar(Long id) {
        return vagaRepository.buscarComEmpresa(id)
                .map(VagaResponse::de)
                .orElseThrow(RecursoNaoEncontradoException::vaga);
    }

    @Transactional(readOnly = true)
    public ResumoResponse resumo() {
        LocalDate hoje = Vaga.hoje();
        return new ResumoResponse(
                vagaRepository.countByDataLimiteGreaterThanEqual(hoje),
                vagaRepository.somarPostosAbertos(hoje),
                vagaRepository.contarEmpresasComVagaAberta(hoje));
    }

    // ---------- empresa (dona dos dados vem do token) ----------

    /** Todas as vagas da empresa logada, abertas e encerradas, com o total de candidaturas. */
    @Transactional(readOnly = true)
    public List<VagaResponse> daEmpresa(Usuario usuario) {
        Empresa empresa = empresaService.daConta(usuario);

        Map<Long, Long> totais = new HashMap<>();
        for (Object[] linha : candidaturaRepository.contarPorVaga(empresa)) {
            totais.put((Long) linha[0], (Long) linha[1]);
        }

        return vagaRepository.findByEmpresaOrderByCriadaEmDescIdDesc(empresa).stream()
                .map(v -> VagaResponse.de(v, totais.getOrDefault(v.getId(), 0L)))
                .toList();
    }

    @Transactional
    public VagaResponse criar(Usuario usuario, VagaRequest dados) {
        Empresa empresa = empresaService.daConta(usuario);
        Vaga vaga = new Vaga(empresa, dados.cargo().trim(), dados.descricao().trim(), dados.tipoContrato(),
                dados.salario(), dados.quantidade(), dados.dataLimite());
        return VagaResponse.de(vagaRepository.save(vaga), 0L);
    }

    /** Edita a vaga. Se a data limite ja passou, lanca VagaEncerradaException (422). */
    @Transactional
    public VagaResponse atualizar(Usuario usuario, Long id, VagaRequest dados) {
        Vaga vaga = buscarDaEmpresa(usuario, id);

        if (vaga.isEncerrada()) {
            throw VagaEncerradaException.aoEditar(vaga.getDataLimite());
        }

        vaga.atualizar(dados.cargo().trim(), dados.descricao().trim(), dados.tipoContrato(),
                dados.salario(), dados.quantidade(), dados.dataLimite());
        return VagaResponse.de(vaga);
    }

    /**
     * Exclui a vaga e, pelo ON DELETE CASCADE, as candidaturas dela.
     * Os candidatos sao avisados, e os curriculos que so essas candidaturas usavam sao apagados.
     */
    @Transactional
    public void excluir(Usuario usuario, Long id) {
        Vaga vaga = buscarDaEmpresa(usuario, id);
        notificacaoService.aoRemoverVaga(vaga, candidaturaRepository.resumirDaVaga(vaga.getId()));
        vagaRepository.delete(vaga);
        vagaRepository.flush(); // o DELETE precisa chegar ao banco antes da limpeza
        arquivoService.limparCurriculosSemUso();
    }

    /** Quem se candidatou a uma vaga da empresa logada. */
    @Transactional(readOnly = true)
    public List<CandidatoResponse> candidatos(Usuario usuario, Long id) {
        Vaga vaga = buscarDaEmpresa(usuario, id);
        List<Candidatura> lista = candidaturaRepository.listarDaVaga(vaga);
        // os curriculos de todos os candidatos numa consulta so (sem os bytes)
        Map<Long, ArquivoResumo> curriculos = arquivoService.resumos(
                lista.stream().map(Candidatura::getCurriculoId).filter(Objects::nonNull).toList());
        return lista.stream()
                .map(c -> CandidatoResponse.de(c, curriculos.get(c.getCurriculoId())))
                .toList();
    }

    /**
     * Os candidatos da vaga numa planilha CSV (abre no Excel), na mesma ordem da tela.
     * O currículo aparece como "Sim (PDF)"/"Não": o arquivo em si fica no sistema, com acesso controlado.
     */
    @Transactional(readOnly = true)
    public ArquivoBaixado exportarCandidatos(Usuario usuario, Long id) {
        Vaga vaga = buscarDaEmpresa(usuario, id);
        List<Candidatura> lista = candidaturaRepository.listarDaVaga(vaga);
        Map<Long, ArquivoResumo> curriculos = arquivoService.resumos(
                lista.stream().map(Candidatura::getCurriculoId).filter(Objects::nonNull).toList());

        Planilha planilha = new Planilha()
                .linha("Nome", "E-mail", "Telefone", "Situação", "Candidatou-se em", "Currículo", "Mensagem");
        for (Candidatura c : lista) {
            ArquivoResumo curriculo = curriculos.get(c.getCurriculoId());
            planilha.linha(
                    c.getCandidato().getNome(),
                    c.getCandidato().getEmail(),
                    Documentos.formatarTelefone(c.getTelefone()),
                    c.getStatus().getRotulo(),
                    c.getCriadaEm().format(DATA_HORA),
                    curriculo == null ? "Não" : "Sim (" + rotuloTipo(curriculo.tipo()) + ")",
                    c.getMensagem());
        }

        String nome = "candidatos-%s-%s.csv".formatted(Documentos.slug(vaga.getCargo(), "vaga"), Vaga.hoje());
        return new ArquivoBaixado(planilha.bytes(), "text/csv;charset=UTF-8", nome);
    }

    private static String rotuloTipo(String tipoConteudo) {
        return ArquivoService.PDF.equals(tipoConteudo) ? "PDF" : "imagem";
    }

    /**
     * Busca a vaga garantindo que ela e da empresa logada.
     * Vaga de outra empresa responde 404, como se nao existisse.
     */
    private Vaga buscarDaEmpresa(Usuario usuario, Long id) {
        Empresa empresa = empresaService.daConta(usuario);
        return vagaRepository.buscarComEmpresa(id)
                .filter(v -> v.pertenceA(empresa))
                .orElseThrow(RecursoNaoEncontradoException::vaga);
    }
}
