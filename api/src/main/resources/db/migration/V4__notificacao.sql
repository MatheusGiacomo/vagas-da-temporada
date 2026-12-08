-- Notificacoes dentro do sistema (o sininho da barra de cima).
CREATE TABLE notificacao (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT       NOT NULL,
    tipo       VARCHAR(30)  NOT NULL,
    titulo     VARCHAR(120) NOT NULL,
    mensagem   VARCHAR(300) NOT NULL,
    link       VARCHAR(200) NULL,       -- rota do front-end, ex.: /minhas-candidaturas
    -- agrupa avisos do mesmo assunto: enquanto nao for lida, uma nova candidatura na mesma vaga
    -- atualiza a notificacao existente ("3 novas candidaturas") em vez de criar outra
    chave      VARCHAR(60)  NOT NULL,
    quantidade INT          NOT NULL DEFAULT 1,
    lida       BOOLEAN      NOT NULL DEFAULT FALSE,
    criada_em  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_notificacao_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE
);

-- o sininho consulta "quantas nao lidas" a cada minuto: essa contagem usa so o indice
CREATE INDEX idx_notificacao_nao_lidas ON notificacao (usuario_id, lida);
CREATE INDEX idx_notificacao_recentes ON notificacao (usuario_id, criada_em);
CREATE INDEX idx_notificacao_chave ON notificacao (usuario_id, chave);
