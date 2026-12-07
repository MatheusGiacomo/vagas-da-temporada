package br.edu.ifsp.vagastemporada.exception;

/** O candidato tentou se candidatar de novo a mesma vaga. Vira 409. */
public class CandidaturaDuplicadaException extends RuntimeException {

    public CandidaturaDuplicadaException() {
        super("Você já se candidatou a esta vaga.");
    }
}
