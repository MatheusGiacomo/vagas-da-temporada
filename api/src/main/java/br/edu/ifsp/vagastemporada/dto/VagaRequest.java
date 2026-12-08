package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.TipoContrato;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Corpo do POST e do PUT de vaga. A empresa nao vem aqui: sai do token. */
public record VagaRequest(

        @NotBlank(message = "Informe o cargo.")
        @Size(min = 3, max = 100, message = "O cargo deve ter entre 3 e 100 caracteres.")
        @Schema(example = "Recepcionista bilíngue")
        String cargo,

        @NotBlank(message = "Descreva a vaga.")
        @Size(min = 20, max = 2000, message = "A descrição deve ter entre 20 e 2000 caracteres.")
        @Schema(example = "Atendimento na recepção, check-in e check-out de hóspedes. Inglês intermediário.")
        String descricao,

        @NotNull(message = "Escolha o tipo de contrato.")
        TipoContrato tipoContrato,

        @NotNull(message = "Informe a remuneração.")
        @DecimalMin(value = "1.00", message = "A remuneração deve ser maior que zero.")
        @Digits(integer = 8, fraction = 2, message = "Informe um valor válido, ex.: 2200,00.")
        @Schema(example = "2400.00")
        BigDecimal salario,

        @NotNull(message = "Informe a quantidade de vagas.")
        @Min(value = 1, message = "Deve haver pelo menos 1 vaga.")
        @Max(value = 500, message = "No máximo 500 vagas por anúncio.")
        @Schema(example = "2")
        Integer quantidade,

        @NotNull(message = "Informe a data limite.")
        @FutureOrPresent(message = "A data limite não pode estar no passado.")
        @Schema(example = "2027-07-15")
        LocalDate dataLimite
) {
}
