package br.edu.ifsp.vagastemporada.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Arquivo enviado (foto ou curriculo), com os bytes no banco.
 * So e carregado inteiro na hora de salvar: as consultas do dia a dia usam
 * projecoes (ArquivoInfo) ou buscam so a coluna "dados", nunca a entidade toda.
 */
@Entity
@Table(name = "arquivo")
public class Arquivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dono_id", nullable = false)
    private Long donoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FinalidadeArquivo finalidade;

    @Column(name = "tipo_conteudo", nullable = false, length = 50)
    private String tipoConteudo;

    @Column(name = "nome_original", length = 120)
    private String nomeOriginal;

    @Column(nullable = false)
    private int tamanho;

    private Integer largura;

    private Integer altura;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(nullable = false)
    private byte[] dados;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    protected Arquivo() {
        // exigido pelo JPA
    }

    public Arquivo(Long donoId, FinalidadeArquivo finalidade, String tipoConteudo, String nomeOriginal,
                   Integer largura, Integer altura, String sha256, byte[] dados) {
        this.donoId = donoId;
        this.finalidade = finalidade;
        this.tipoConteudo = tipoConteudo;
        this.nomeOriginal = nomeOriginal;
        this.tamanho = dados.length;
        this.largura = largura;
        this.altura = altura;
        this.sha256 = sha256;
        this.dados = dados;
    }

    @PrePersist
    void antesDeSalvar() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now(Vaga.FUSO);
        }
    }

    public Long getId() {
        return id;
    }

    public Long getDonoId() {
        return donoId;
    }

    public FinalidadeArquivo getFinalidade() {
        return finalidade;
    }

    public String getTipoConteudo() {
        return tipoConteudo;
    }

    public String getNomeOriginal() {
        return nomeOriginal;
    }

    public int getTamanho() {
        return tamanho;
    }

    public String getSha256() {
        return sha256;
    }
}
