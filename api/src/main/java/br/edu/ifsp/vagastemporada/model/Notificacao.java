package br.edu.ifsp.vagastemporada.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Aviso para um usuario. Guarda so o id do destinatario (sem @ManyToOne):
 * o sininho lista e conta notificacoes sem precisar carregar o usuario.
 */
@Entity
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoNotificacao tipo;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false, length = 300)
    private String mensagem;

    @Column(length = 200)
    private String link;

    /** Assunto, ex.: "vaga:5:candidaturas". Avisos nao lidos com a mesma chave sao agrupados. */
    @Column(nullable = false, length = 60)
    private String chave;

    @Column(nullable = false)
    private int quantidade = 1;

    @Column(nullable = false)
    private boolean lida;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected Notificacao() {
        // exigido pelo JPA
    }

    public Notificacao(Long usuarioId, TipoNotificacao tipo, String chave, String titulo, String mensagem, String link) {
        this.usuarioId = usuarioId;
        this.tipo = tipo;
        this.chave = chave;
        this.titulo = cortar(titulo, 120);
        this.mensagem = cortar(mensagem, 300);
        this.link = link;
        this.criadaEm = LocalDateTime.now(Vaga.FUSO);
    }

    /** Troca o texto de um aviso ainda nao lido e o traz para o topo da lista. */
    public void atualizar(TipoNotificacao tipo, String titulo, String mensagem, int quantidade) {
        this.tipo = tipo;
        this.titulo = cortar(titulo, 120);
        this.mensagem = cortar(mensagem, 300);
        this.quantidade = quantidade;
        this.criadaEm = LocalDateTime.now(Vaga.FUSO);
    }

    private static String cortar(String texto, int limite) {
        return texto.length() <= limite ? texto : texto.substring(0, limite - 1) + "…";
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public TipoNotificacao getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public String getLink() {
        return link;
    }

    public String getChave() {
        return chave;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public boolean isLida() {
        return lida;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }
}
