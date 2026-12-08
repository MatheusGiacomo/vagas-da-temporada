package br.edu.ifsp.vagastemporada.repository;

import br.edu.ifsp.vagastemporada.model.StatusCandidatura;

/** So o necessario para avisar os candidatos quando a vaga e excluida (sem carregar entidades). */
public record CandidaturaDaVaga(Long id, Long candidatoId, StatusCandidatura status) {
}
