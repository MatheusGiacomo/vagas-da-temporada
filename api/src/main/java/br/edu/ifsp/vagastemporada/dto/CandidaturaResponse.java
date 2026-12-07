package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.Candidatura;
import br.edu.ifsp.vagastemporada.model.StatusCandidatura;

import java.time.LocalDateTime;

/** Candidatura vista pelo candidato: com os dados da vaga. */
public record CandidaturaResponse(
        Long id,
        StatusCandidatura status,
        String telefone,
        String mensagem,
        LocalDateTime criadaEm,
        VagaResponse vaga
) {
    public static CandidaturaResponse de(Candidatura c) {
        return new CandidaturaResponse(
                c.getId(), c.getStatus(), c.getTelefone(), c.getMensagem(), c.getCriadaEm(),
                VagaResponse.de(c.getVaga()));
    }
}
