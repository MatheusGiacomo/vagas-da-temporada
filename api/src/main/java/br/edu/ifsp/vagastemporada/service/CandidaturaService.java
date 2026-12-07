package br.edu.ifsp.vagastemporada.service;

import br.edu.ifsp.vagastemporada.dto.CandidatoResponse;
import br.edu.ifsp.vagastemporada.dto.CandidaturaRequest;
import br.edu.ifsp.vagastemporada.dto.CandidaturaResponse;
import br.edu.ifsp.vagastemporada.exception.CandidaturaDuplicadaException;
import br.edu.ifsp.vagastemporada.exception.RecursoNaoEncontradoException;
import br.edu.ifsp.vagastemporada.exception.VagaEncerradaException;
import br.edu.ifsp.vagastemporada.model.Candidatura;
import br.edu.ifsp.vagastemporada.model.Empresa;
import br.edu.ifsp.vagastemporada.model.StatusCandidatura;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.model.Vaga;
import br.edu.ifsp.vagastemporada.repository.CandidaturaRepository;
import br.edu.ifsp.vagastemporada.repository.UsuarioRepository;
import br.edu.ifsp.vagastemporada.repository.VagaRepository;
import br.edu.ifsp.vagastemporada.util.Documentos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CandidaturaService {

    private final CandidaturaRepository candidaturaRepository;
    private final VagaRepository vagaRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmpresaService empresaService;

    public CandidaturaService(CandidaturaRepository candidaturaRepository,
                              VagaRepository vagaRepository,
                              UsuarioRepository usuarioRepository,
                              EmpresaService empresaService) {
        this.candidaturaRepository = candidaturaRepository;
        this.vagaRepository = vagaRepository;
        this.usuarioRepository = usuarioRepository;
        this.empresaService = empresaService;
    }

    /**
     * Candidato se candidata a uma vaga.
     * 404 se a vaga nao existe, 422 se ja encerrou, 409 se ja se candidatou.
     */
    @Transactional
    public CandidaturaResponse candidatar(Usuario candidato, Long vagaId, CandidaturaRequest dados) {
        Vaga vaga = vagaRepository.buscarComEmpresa(vagaId)
                .orElseThrow(RecursoNaoEncontradoException::vaga);

        if (vaga.isEncerrada()) {
            throw VagaEncerradaException.aoCandidatar(vaga.getDataLimite());
        }
        if (candidaturaRepository.existsByVagaIdAndCandidatoId(vagaId, candidato.getId())) {
            throw new CandidaturaDuplicadaException();
        }

        String mensagem = dados.mensagem() == null || dados.mensagem().isBlank() ? null : dados.mensagem().trim();
        Candidatura candidatura = new Candidatura(
                vaga,
                usuarioRepository.getReferenceById(candidato.getId()),
                Documentos.apenasDigitos(dados.telefone()),
                mensagem);

        return CandidaturaResponse.de(candidaturaRepository.saveAndFlush(candidatura));
    }

    @Transactional(readOnly = true)
    public List<CandidaturaResponse> minhas(Usuario candidato) {
        return candidaturaRepository.listarDoCandidato(candidato.getId()).stream()
                .map(CandidaturaResponse::de)
                .toList();
    }

    /** O candidato desiste: so pode apagar a propria candidatura. */
    @Transactional
    public void desistir(Usuario candidato, Long id) {
        Candidatura candidatura = candidaturaRepository.findById(id)
                .filter(c -> c.getCandidato().getId().equals(candidato.getId()))
                .orElseThrow(RecursoNaoEncontradoException::candidatura);
        candidaturaRepository.delete(candidatura);
    }

    /** A empresa dona da vaga muda a situacao (em analise, aprovada, recusada). */
    @Transactional
    public CandidatoResponse alterarStatus(Usuario usuarioEmpresa, Long id, StatusCandidatura status) {
        Empresa empresa = empresaService.daConta(usuarioEmpresa);
        Candidatura candidatura = candidaturaRepository.buscarCompleta(id)
                .filter(c -> c.getVaga().pertenceA(empresa))
                .orElseThrow(RecursoNaoEncontradoException::candidatura);

        candidatura.alterarStatus(status);
        return CandidatoResponse.de(candidatura);
    }
}
