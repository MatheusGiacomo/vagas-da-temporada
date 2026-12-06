package br.edu.ifsp.vagastemporada.exception;

/** Lancada no cadastro quando ja existe um usuario com o mesmo e-mail. Vira 409 no ControllerAdvice. */
public class EmailJaCadastradoException extends RuntimeException {

    public EmailJaCadastradoException() {
        super("Já existe uma conta com este e-mail.");
    }
}
