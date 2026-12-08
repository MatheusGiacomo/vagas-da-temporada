package br.edu.ifsp.vagastemporada.model;

/** Para que o arquivo serve: define os tipos aceitos, o tamanho maximo e quem pode ver. */
public enum FinalidadeArquivo {
    /** Foto de perfil do candidato ou logotipo da empresa. Publica. */
    FOTO,
    /** Curriculo enviado numa candidatura. So o candidato e a empresa da vaga veem. */
    CURRICULO
}
