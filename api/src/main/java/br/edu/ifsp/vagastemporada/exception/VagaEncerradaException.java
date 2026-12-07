package br.edu.ifsp.vagastemporada.exception;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Regra de negocio: depois da data limite a vaga fica encerrada.
 * Nao pode mais ser editada nem receber candidaturas. Vira 422 no ControllerAdvice.
 */
public class VagaEncerradaException extends RuntimeException {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private VagaEncerradaException(String mensagem) {
        super(mensagem);
    }

    public static VagaEncerradaException aoEditar(LocalDate dataLimite) {
        return new VagaEncerradaException(
                "Esta vaga foi encerrada em " + DATA.format(dataLimite) + " e não pode mais ser editada.");
    }

    public static VagaEncerradaException aoCandidatar(LocalDate dataLimite) {
        return new VagaEncerradaException(
                "As inscrições para esta vaga terminaram em " + DATA.format(dataLimite) + ".");
    }
}
