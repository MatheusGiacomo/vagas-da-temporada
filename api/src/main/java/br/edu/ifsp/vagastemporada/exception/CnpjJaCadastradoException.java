package br.edu.ifsp.vagastemporada.exception;

/** Cadastro de empresa com um CNPJ que ja existe. Vira 409 no ControllerAdvice. */
public class CnpjJaCadastradoException extends RuntimeException {

    public CnpjJaCadastradoException() {
        super("Já existe uma empresa com este CNPJ.");
    }
}
