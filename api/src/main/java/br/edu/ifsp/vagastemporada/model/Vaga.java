package br.edu.ifsp.vagastemporada.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "vaga")
public class Vaga {

    /** As datas limite valem no horario de Campos do Jordao, independente do servidor. */
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Uma empresa tem varias vagas; cada vaga pertence a uma empresa. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(nullable = false, length = 100)
    private String cargo;

    @Column(nullable = false, length = 2000)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_contrato", nullable = false, length = 20)
    private TipoContrato tipoContrato;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal salario;

    @Column(nullable = false)
    private int quantidade;

    /** Ultimo dia para se candidatar. Depois dele a vaga fica encerrada. */
    @Column(name = "data_limite", nullable = false)
    private LocalDate dataLimite;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected Vaga() {
        // exigido pelo JPA
    }

    public Vaga(Empresa empresa, String cargo, String descricao, TipoContrato tipoContrato,
                BigDecimal salario, int quantidade, LocalDate dataLimite) {
        this.empresa = empresa;
        atualizar(cargo, descricao, tipoContrato, salario, quantidade, dataLimite);
    }

    @PrePersist
    void antesDeSalvar() {
        if (criadaEm == null) {
            criadaEm = LocalDateTime.now(FUSO);
        }
    }

    public static LocalDate hoje() {
        return LocalDate.now(FUSO);
    }

    /** Encerrada = a data limite ja passou (no proprio dia limite ainda esta aberta). */
    public boolean isEncerrada() {
        return dataLimite.isBefore(hoje());
    }

    public void atualizar(String cargo, String descricao, TipoContrato tipoContrato,
                          BigDecimal salario, int quantidade, LocalDate dataLimite) {
        this.cargo = cargo;
        this.descricao = descricao;
        this.tipoContrato = tipoContrato;
        this.salario = salario;
        this.quantidade = quantidade;
        this.dataLimite = dataLimite;
    }

    public boolean pertenceA(Empresa outra) {
        return empresa.getId().equals(outra.getId());
    }

    public Long getId() {
        return id;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public String getCargo() {
        return cargo;
    }

    public String getDescricao() {
        return descricao;
    }

    public TipoContrato getTipoContrato() {
        return tipoContrato;
    }

    public BigDecimal getSalario() {
        return salario;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public LocalDate getDataLimite() {
        return dataLimite;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }
}
