-- Perfis: o antigo USUARIO vira CANDIDATO. A conta de teste da pousada vira EMPRESA
-- (os dados da empresa dela são criados pelo DadosIniciais na próxima subida da API).
UPDATE usuario SET perfil = 'EMPRESA'   WHERE email = 'pousada@vagas.com';
UPDATE usuario SET perfil = 'CANDIDATO' WHERE perfil = 'USUARIO';

CREATE TABLE empresa (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT       NOT NULL,
    nome       VARCHAR(100) NOT NULL,
    cnpj       CHAR(14)     NOT NULL,
    segmento   VARCHAR(20)  NOT NULL,
    bairro     VARCHAR(60)  NOT NULL,
    telefone   VARCHAR(11)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_empresa_usuario UNIQUE (usuario_id),
    CONSTRAINT uk_empresa_cnpj    UNIQUE (cnpj),
    CONSTRAINT fk_empresa_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);

CREATE TABLE vaga (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    empresa_id    BIGINT        NOT NULL,
    cargo         VARCHAR(100)  NOT NULL,
    descricao     VARCHAR(2000) NOT NULL,
    tipo_contrato VARCHAR(20)   NOT NULL,
    salario       DECIMAL(10,2) NOT NULL,
    quantidade    INT           NOT NULL,
    data_limite   DATE          NOT NULL,
    criada_em     DATETIME      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_vaga_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id) ON DELETE CASCADE,
    INDEX idx_vaga_data_limite (data_limite)
);

CREATE TABLE candidatura (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    vaga_id      BIGINT       NOT NULL,
    candidato_id BIGINT       NOT NULL,
    telefone     VARCHAR(11)  NOT NULL,
    mensagem     VARCHAR(500) NULL,
    status       VARCHAR(20)  NOT NULL,
    criada_em    DATETIME     NOT NULL,
    PRIMARY KEY (id),
    -- um candidato se candidata uma vez só a cada vaga
    CONSTRAINT uk_candidatura_vaga_candidato UNIQUE (vaga_id, candidato_id),
    CONSTRAINT fk_candidatura_vaga      FOREIGN KEY (vaga_id)      REFERENCES vaga (id) ON DELETE CASCADE,
    CONSTRAINT fk_candidatura_candidato FOREIGN KEY (candidato_id) REFERENCES usuario (id)
);
