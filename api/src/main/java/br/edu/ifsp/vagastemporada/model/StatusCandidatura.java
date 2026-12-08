package br.edu.ifsp.vagastemporada.model;

/** Situacao da candidatura, definida pela empresa dona da vaga. */
public enum StatusCandidatura {
    EM_ANALISE("Em análise"),
    APROVADA("Aprovada"),
    RECUSADA("Recusada");

    private final String rotulo;

    StatusCandidatura(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Texto para pessoas (planilha exportada, notificacoes). */
    public String getRotulo() {
        return rotulo;
    }
}
