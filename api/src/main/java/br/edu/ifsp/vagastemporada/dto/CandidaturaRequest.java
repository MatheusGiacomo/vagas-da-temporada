package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.util.Documentos;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CandidaturaRequest(

        @NotBlank(message = "Informe um telefone para a empresa falar com você.")
        @Pattern(regexp = Documentos.REGEX_TELEFONE, message = "Informe o telefone com DDD, ex.: (12) 99999-9999.")
        @Schema(example = "(12) 99999-8888")
        String telefone,

        @Size(max = 500, message = "A mensagem deve ter no máximo 500 caracteres.")
        @Schema(example = "Trabalhei na temporada passada em uma pousada.")
        String mensagem,

        /**
         * Reaproveita um curriculo que o candidato ja enviou em outra candidatura
         * (sem mandar o arquivo de novo). Ignorado se vier um arquivo novo.
         */
        @Schema(description = "Id de um currículo já enviado, para reaproveitar (opcional)")
        Long curriculoId
) {
}
