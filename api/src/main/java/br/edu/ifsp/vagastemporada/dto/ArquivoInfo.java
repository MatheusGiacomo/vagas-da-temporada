package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.FinalidadeArquivo;

/** Dados de um arquivo sem os bytes: o que as consultas carregam no dia a dia. */
public record ArquivoInfo(
        Long id,
        Long donoId,
        FinalidadeArquivo finalidade,
        String tipoConteudo,
        String nomeOriginal,
        int tamanho,
        String sha256
) {
}
