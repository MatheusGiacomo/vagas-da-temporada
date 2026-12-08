package br.edu.ifsp.vagastemporada.dto;

/** Curriculo como aparece na candidatura: nome, tipo e tamanho, para a tela mostrar antes de baixar. */
public record ArquivoResumo(Long id, String nome, String tipo, int tamanho) {

    public static ArquivoResumo de(ArquivoInfo info) {
        return new ArquivoResumo(info.id(), info.nomeOriginal(), info.tipoConteudo(), info.tamanho());
    }
}
