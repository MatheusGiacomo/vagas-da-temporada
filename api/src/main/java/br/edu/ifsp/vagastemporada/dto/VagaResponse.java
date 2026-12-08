package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.Empresa;
import br.edu.ifsp.vagastemporada.model.Segmento;
import br.edu.ifsp.vagastemporada.model.TipoContrato;
import br.edu.ifsp.vagastemporada.model.Vaga;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Vaga como aparece na pesquisa e no detalhe.
 * "totalCandidaturas" so vem preenchido para a empresa dona da vaga.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record VagaResponse(
        Long id,
        String cargo,
        String descricao,
        TipoContrato tipoContrato,
        BigDecimal salario,
        int quantidade,
        LocalDate dataLimite,
        boolean encerrada,
        LocalDateTime criadaEm,
        EmpresaResumo empresa,
        Long totalCandidaturas
) {
    /** Dados publicos da empresa: sem CNPJ, telefone ou e-mail. "fotoId" e o logotipo. */
    public record EmpresaResumo(Long id, String nome, Segmento segmento, String bairro, Long fotoId) {
        static EmpresaResumo de(Empresa empresa) {
            return new EmpresaResumo(empresa.getId(), empresa.getNome(), empresa.getSegmento(), empresa.getBairro(),
                    empresa.getUsuario().getFotoId());
        }
    }

    public static VagaResponse de(Vaga vaga) {
        return de(vaga, null);
    }

    public static VagaResponse de(Vaga vaga, Long totalCandidaturas) {
        return new VagaResponse(
                vaga.getId(),
                vaga.getCargo(),
                vaga.getDescricao(),
                vaga.getTipoContrato(),
                vaga.getSalario(),
                vaga.getQuantidade(),
                vaga.getDataLimite(),
                vaga.isEncerrada(),
                vaga.getCriadaEm(),
                EmpresaResumo.de(vaga.getEmpresa()),
                totalCandidaturas
        );
    }
}
