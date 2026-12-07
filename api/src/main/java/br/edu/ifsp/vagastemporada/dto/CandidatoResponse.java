package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.Candidatura;
import br.edu.ifsp.vagastemporada.model.StatusCandidatura;

import java.time.LocalDateTime;

/** Candidatura vista pela empresa: com os dados de contato do candidato. */
public record CandidatoResponse(
        Long id,
        String nome,
        String email,
        String telefone,
        String mensagem,
        StatusCandidatura status,
        LocalDateTime criadaEm
) {
    public static CandidatoResponse de(Candidatura c) {
        return new CandidatoResponse(
                c.getId(),
                c.getCandidato().getNome(),
                c.getCandidato().getEmail(),
                c.getTelefone(),
                c.getMensagem(),
                c.getStatus(),
                c.getCriadaEm());
    }
}
