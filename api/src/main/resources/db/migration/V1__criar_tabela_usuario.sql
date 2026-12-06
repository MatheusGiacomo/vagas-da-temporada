CREATE TABLE usuario (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    nome      VARCHAR(100) NOT NULL,
    email     VARCHAR(120) NOT NULL,
    senha     VARCHAR(100) NOT NULL,
    perfil    VARCHAR(20)  NOT NULL,
    criado_em DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuario_email UNIQUE (email)
);
