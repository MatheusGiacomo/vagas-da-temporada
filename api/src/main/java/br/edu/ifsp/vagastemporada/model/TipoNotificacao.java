package br.edu.ifsp.vagastemporada.model;

/** O que aconteceu. O front-end usa para escolher o icone e a cor. */
public enum TipoNotificacao {
    /** Para a empresa: alguem se candidatou a uma vaga dela. */
    NOVA_CANDIDATURA,
    /** Para o candidato: a empresa aprovou. */
    CANDIDATURA_APROVADA,
    /** Para o candidato: a empresa recusou. */
    CANDIDATURA_RECUSADA,
    /** Para o candidato: a empresa voltou a candidatura para "em analise". */
    CANDIDATURA_EM_ANALISE,
    /** Para o candidato: a empresa excluiu a vaga, e a candidatura saiu junto. */
    VAGA_REMOVIDA
}
