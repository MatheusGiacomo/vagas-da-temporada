-- Arquivos enviados: fotos de perfil e curriculos.
-- Ficam no proprio MySQL (MEDIUMBLOB, ate 16 MB; a API limita bem abaixo disso):
-- entram no backup junto com os dados e somem junto quando o dono e apagado.
CREATE TABLE arquivo (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    dono_id       BIGINT       NOT NULL,
    finalidade    VARCHAR(20)  NOT NULL,   -- FOTO ou CURRICULO
    tipo_conteudo VARCHAR(50)  NOT NULL,   -- detectado pelos bytes, nao pela extensao
    nome_original VARCHAR(120) NULL,
    tamanho       INT          NOT NULL,
    largura       INT          NULL,
    altura        INT          NULL,
    sha256        CHAR(64)     NOT NULL,
    dados         MEDIUMBLOB   NOT NULL,
    criado_em     DATETIME     NOT NULL,
    PRIMARY KEY (id),
    -- o mesmo arquivo enviado de novo pelo mesmo dono e guardado uma vez so
    CONSTRAINT uk_arquivo_dono_hash UNIQUE (dono_id, finalidade, sha256),
    CONSTRAINT fk_arquivo_dono FOREIGN KEY (dono_id) REFERENCES usuario (id) ON DELETE CASCADE
);

ALTER TABLE usuario
    ADD COLUMN foto_id BIGINT NULL,
    ADD CONSTRAINT fk_usuario_foto FOREIGN KEY (foto_id) REFERENCES arquivo (id) ON DELETE SET NULL;

ALTER TABLE candidatura
    ADD COLUMN curriculo_id BIGINT NULL,
    ADD CONSTRAINT fk_candidatura_curriculo FOREIGN KEY (curriculo_id) REFERENCES arquivo (id);
