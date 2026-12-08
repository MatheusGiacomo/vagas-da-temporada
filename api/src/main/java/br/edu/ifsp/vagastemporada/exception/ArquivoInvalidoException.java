package br.edu.ifsp.vagastemporada.exception;

/**
 * Arquivo recusado: tipo nao aceito, grande demais, imagem com dimensoes exageradas
 * ou conteudo que nao confere com o tipo. Vira 400, com a mensagem no campo do formulario.
 */
public class ArquivoInvalidoException extends RuntimeException {

    private final String campo;

    public ArquivoInvalidoException(String campo, String mensagem) {
        super(mensagem);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
