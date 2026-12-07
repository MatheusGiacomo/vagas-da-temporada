package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.StatusCandidatura;
import jakarta.validation.constraints.NotNull;

public record StatusCandidaturaRequest(

        @NotNull(message = "Escolha a situação da candidatura.")
        StatusCandidatura status
) {
}
