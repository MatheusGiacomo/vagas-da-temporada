package br.edu.ifsp.vagastemporada.exception;

/**
 * Registro inexistente, ou que pertence a outro usuario (para nao revelar
 * que ele existe, a resposta e a mesma). Vira 404.
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }

    public static RecursoNaoEncontradoException vaga() {
        return new RecursoNaoEncontradoException("Vaga não encontrada.");
    }

    public static RecursoNaoEncontradoException candidatura() {
        return new RecursoNaoEncontradoException("Candidatura não encontrada.");
    }
}
