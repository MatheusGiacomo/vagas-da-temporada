package br.edu.ifsp.vagastemporada.model;

import jakarta.persistence.*;

/** Dados da empresa. Cada conta com perfil EMPRESA tem exatamente uma Empresa. */
@Entity
@Table(name = "empresa")
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Conta usada para entrar no sistema. O dono das vagas sai do token por aqui. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @Column(nullable = false, length = 100)
    private String nome;

    /** So os 14 digitos, sem pontuacao. */
    @Column(nullable = false, unique = true, length = 14)
    private String cnpj;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Segmento segmento;

    @Column(nullable = false, length = 60)
    private String bairro;

    /** So os digitos: DDD + numero. */
    @Column(nullable = false, length = 11)
    private String telefone;

    protected Empresa() {
        // exigido pelo JPA
    }

    public Empresa(Usuario usuario, String nome, String cnpj, Segmento segmento, String bairro, String telefone) {
        this.usuario = usuario;
        this.nome = nome;
        this.cnpj = cnpj;
        this.segmento = segmento;
        this.bairro = bairro;
        this.telefone = telefone;
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getNome() {
        return nome;
    }

    public String getCnpj() {
        return cnpj;
    }

    public Segmento getSegmento() {
        return segmento;
    }

    public String getBairro() {
        return bairro;
    }

    public String getTelefone() {
        return telefone;
    }
}
