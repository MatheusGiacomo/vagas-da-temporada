package br.edu.ifsp.vagastemporada.service;

import br.edu.ifsp.vagastemporada.dto.ArquivoBaixado;
import br.edu.ifsp.vagastemporada.dto.ArquivoInfo;
import br.edu.ifsp.vagastemporada.dto.ArquivoResumo;
import br.edu.ifsp.vagastemporada.dto.CandidatoResponse;
import br.edu.ifsp.vagastemporada.dto.CandidaturaRequest;
import br.edu.ifsp.vagastemporada.dto.CandidaturaResponse;
import br.edu.ifsp.vagastemporada.exception.ArquivoInvalidoException;
import br.edu.ifsp.vagastemporada.exception.CandidaturaDuplicadaException;
import br.edu.ifsp.vagastemporada.exception.RecursoNaoEncontradoException;
import br.edu.ifsp.vagastemporada.exception.VagaEncerradaException;
import br.edu.ifsp.vagastemporada.model.Candidatura;
import br.edu.ifsp.vagastemporada.model.Empresa;
import br.edu.ifsp.vagastemporada.model.FinalidadeArquivo;
import br.edu.ifsp.vagastemporada.model.Perfil;
import br.edu.ifsp.vagastemporada.model.StatusCandidatura;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.model.Vaga;
import br.edu.ifsp.vagastemporada.repository.CandidaturaRepository;
import br.edu.ifsp.vagastemporada.repository.UsuarioRepository;
import br.edu.ifsp.vagastemporada.repository.VagaRepository;
import br.edu.ifsp.vagastemporada.util.Documentos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class CandidaturaService {

    private final CandidaturaRepository candidaturaRepository;
    private final VagaRepository vagaRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmpresaService empresaService;
    private final ArquivoService arquivoService;
    private final NotificacaoService notificacaoService;

    public CandidaturaService(CandidaturaRepository candidaturaRepository,
                              VagaRepository vagaRepository,
                              UsuarioRepository usuarioRepository,
                              EmpresaService empresaService,
                              ArquivoService arquivoService,
                              NotificacaoService notificacaoService) {
        this.candidaturaRepository = candidaturaRepository;
        this.vagaRepository = vagaRepository;
        this.usuarioRepository = usuarioRepository;
        this.empresaService = empresaService;
        this.arquivoService = arquivoService;
        this.notificacaoService = notificacaoService;
    }

    /**
     * Candidato se candidata a uma vaga, opcionalmente com curriculo
     * (arquivo novo, ou o id de um que ele ja enviou antes).
     * 404 se a vaga nao existe, 422 se ja encerrou, 409 se ja se candidatou, 400 se o arquivo nao serve.
     */
    @Transactional
    public CandidaturaResponse candidatar(Usuario candidato, Long vagaId, CandidaturaRequest dados,
                                          MultipartFile arquivoCurriculo) {
        Vaga vaga = vagaRepository.buscarComEmpresa(vagaId)
                .orElseThrow(RecursoNaoEncontradoException::vaga);

        // as regras da vaga vem antes do arquivo: nao adianta validar/gravar um curriculo que nao sera usado
        if (vaga.isEncerrada()) {
            throw VagaEncerradaException.aoCandidatar(vaga.getDataLimite());
        }
        if (candidaturaRepository.existsByVagaIdAndCandidatoId(vagaId, candidato.getId())) {
            throw new CandidaturaDuplicadaException();
        }

        ArquivoInfo curriculo = resolverCurriculo(candidato, dados.curriculoId(), arquivoCurriculo);

        String mensagem = dados.mensagem() == null || dados.mensagem().isBlank() ? null : dados.mensagem().trim();
        Candidatura candidatura = new Candidatura(
                vaga,
                usuarioRepository.getReferenceById(candidato.getId()),
                Documentos.apenasDigitos(dados.telefone()),
                mensagem,
                curriculo == null ? null : curriculo.id());

        Candidatura salva = candidaturaRepository.saveAndFlush(candidatura);
        notificacaoService.aoReceberCandidatura(vaga, candidato.getNome());
        return CandidaturaResponse.de(salva, curriculo == null ? null : ArquivoResumo.de(curriculo));
    }

    /** Arquivo novo tem prioridade; senao, reaproveita um curriculo do proprio candidato; senao, nenhum. */
    private ArquivoInfo resolverCurriculo(Usuario candidato, Long curriculoId, MultipartFile arquivo) {
        if (arquivo != null && !arquivo.isEmpty()) {
            return arquivoService.salvar(candidato.getId(), FinalidadeArquivo.CURRICULO, arquivo);
        }
        if (curriculoId == null) {
            return null;
        }
        return arquivoService.info(curriculoId)
                .filter(a -> a.finalidade() == FinalidadeArquivo.CURRICULO && a.donoId().equals(candidato.getId()))
                .orElseThrow(() -> new ArquivoInvalidoException("curriculo",
                        "Esse currículo não foi encontrado. Envie o arquivo de novo."));
    }

    @Transactional(readOnly = true)
    public List<CandidaturaResponse> minhas(Usuario candidato) {
        List<Candidatura> lista = candidaturaRepository.listarDoCandidato(candidato.getId());
        Map<Long, ArquivoResumo> curriculos = arquivoService.resumos(
                lista.stream().map(Candidatura::getCurriculoId).filter(Objects::nonNull).toList());
        return lista.stream()
                .map(c -> CandidaturaResponse.de(c, curriculos.get(c.getCurriculoId())))
                .toList();
    }

    /** O candidato desiste: so pode apagar a propria candidatura. O curriculo sai junto se nao for usado em outra. */
    @Transactional
    public void desistir(Usuario candidato, Long id) {
        Candidatura candidatura = candidaturaRepository.findById(id)
                .filter(c -> c.getCandidato().getId().equals(candidato.getId()))
                .orElseThrow(RecursoNaoEncontradoException::candidatura);
        candidaturaRepository.delete(candidatura);
        if (candidatura.getCurriculoId() != null) {
            candidaturaRepository.flush();
            arquivoService.limparCurriculosSemUso();
        }
    }

    /** A empresa dona da vaga muda a situacao (em analise, aprovada, recusada). */
    @Transactional
    public CandidatoResponse alterarStatus(Usuario usuarioEmpresa, Long id, StatusCandidatura status) {
        Empresa empresa = empresaService.daConta(usuarioEmpresa);
        Candidatura candidatura = candidaturaRepository.buscarCompleta(id)
                .filter(c -> c.getVaga().pertenceA(empresa))
                .orElseThrow(RecursoNaoEncontradoException::candidatura);

        StatusCandidatura anterior = candidatura.getStatus();
        candidatura.alterarStatus(status);
        notificacaoService.aoAlterarStatus(candidatura, anterior);
        Long curriculoId = candidatura.getCurriculoId();
        ArquivoResumo curriculo = curriculoId == null ? null
                : arquivoService.info(curriculoId).map(ArquivoResumo::de).orElse(null);
        return CandidatoResponse.de(candidatura, curriculo);
    }

    /**
     * Curriculo de uma candidatura. So o proprio candidato e a empresa dona da vaga podem baixar;
     * para qualquer outra pessoa a resposta e 404, como se nao existisse.
     */
    @Transactional(readOnly = true)
    public ArquivoBaixado curriculo(Usuario usuario, Long candidaturaId) {
        Candidatura candidatura = candidaturaRepository.buscarCompleta(candidaturaId)
                .filter(c -> podeVerCurriculo(usuario, c))
                .orElseThrow(RecursoNaoEncontradoException::candidatura);

        Long curriculoId = candidatura.getCurriculoId();
        if (curriculoId == null) {
            throw new RecursoNaoEncontradoException("Esta candidatura não tem currículo.");
        }
        ArquivoInfo info = arquivoService.info(curriculoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Currículo não encontrado."));
        byte[] bytes = arquivoService.dados(curriculoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Currículo não encontrado."));

        return new ArquivoBaixado(bytes, info.tipoConteudo(),
                nomeDoArquivo(candidatura.getCandidato().getNome(), info.tipoConteudo()));
    }

    private boolean podeVerCurriculo(Usuario usuario, Candidatura c) {
        if (c.getCandidato().getId().equals(usuario.getId())) {
            return true;
        }
        return usuario.getPerfil() == Perfil.EMPRESA
                && c.getVaga().getEmpresa().getUsuario().getId().equals(usuario.getId());
    }

    /** "Ana Clara Souza" + PDF -> "curriculo-ana-clara-souza.pdf" (a empresa baixa varios, o nome ajuda). */
    private static String nomeDoArquivo(String nomeCandidato, String tipo) {
        String extensao = switch (tipo) {
            case ArquivoService.PDF -> "pdf";
            case ArquivoService.PNG -> "png";
            case ArquivoService.WEBP -> "webp";
            default -> "jpg";
        };
        return "curriculo-" + Documentos.slug(nomeCandidato, "candidato") + "." + extensao;
    }
}
