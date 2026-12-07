package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.Perfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * "perfil" e opcional: indica por qual opcao a pessoa entrou (CANDIDATO ou EMPRESA).
 * Se vier e nao bater com a conta, o login e recusado com uma mensagem explicando.
 */
public record LoginRequest(

        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "Informe um e-mail válido.")
        String email,

        @NotBlank(message = "Informe a senha.")
        String senha,

        Perfil perfil
) {
}
