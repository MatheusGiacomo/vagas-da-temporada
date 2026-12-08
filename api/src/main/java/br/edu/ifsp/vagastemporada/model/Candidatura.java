package br.edu.ifsp.vagastemporada.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Um candidato interessado numa vaga. O par (vaga, candidato) e unico. */
@Entity
@Table(name = "candidatura")
public class Candidatura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vaga_id", nullable = false)
    private Vaga vaga;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidato_id", nullable = false)
    private Usuario candidato;

    /** Telefone para a empresa entrar em contato (so os digitos). */
    @Column(nullable = false, length = 11)
    private String telefone;

    @Column(length = 500)
    private String mensagem;

    /** Curriculo enviado (tabela arquivo), opcional. So o id: a lista de candidaturas nao carrega os bytes. */
    @Column(name = "curriculo_id")
    private Long curriculoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusCandidatura status;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected Candidatura() {
        // exigido pelo JPA
    }

    public Candidatura(Vaga vaga, Usuario candidato, String telefone, String mensagem) {
        this(vaga, candidato, telefone, mensagem, null);
    }

    public Candidatura(Vaga vaga, Usuario candidato, String telefone, String mensagem, Long curriculoId) {
        this.curriculoId = curriculoId;
        this.vaga = vaga;
        this.candidato = candidato;
        this.telefone = telefone;
        this.mensagem = mensagem;
        this.status = StatusCandidatura.EM_ANALISE;
    }

    @PrePersist
    void antesDeSalvar() {
        if (criadaEm == null) {
            criadaEm = LocalDateTime.now(Vaga.FUSO);
        }
    }

    public void alterarStatus(StatusCandidatura novo) {
        this.status = novo;
    }

    public Long getId() {
        return id;
    }

    public Vaga getVaga() {
        return vaga;
    }

    public Usuario getCandidato() {
        return candidato;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getMensagem() {
        return mensagem;
    }

    public Long getCurriculoId() {
        return curriculoId;
    }

    public StatusCandidatura getStatus() {
        return status;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }
}
