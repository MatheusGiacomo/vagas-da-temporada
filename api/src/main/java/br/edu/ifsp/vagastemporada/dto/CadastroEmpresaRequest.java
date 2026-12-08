package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.Segmento;
import br.edu.ifsp.vagastemporada.util.Documentos;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CNPJ;

/** Cadastro publico de empresa: cria a conta (e-mail e senha) e os dados da empresa juntos. */
public record CadastroEmpresaRequest(

        @NotBlank(message = "Informe o nome da empresa.")
        @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres.")
        @Schema(example = "Hotel Mirante")
        String nome,

        @NotBlank(message = "Informe o CNPJ.")
        @CNPJ(message = "Informe um CNPJ válido.")
        @Schema(example = "12.345.678/0001-95")
        String cnpj,

        @NotNull(message = "Escolha o segmento.")
        Segmento segmento,

        @NotBlank(message = "Informe o bairro.")
        @Size(max = 60, message = "O bairro deve ter no máximo 60 caracteres.")
        @Schema(example = "Capivari")
        String bairro,

        @NotBlank(message = "Informe o telefone.")
        @Pattern(regexp = Documentos.REGEX_TELEFONE, message = "Informe o telefone com DDD, ex.: (12) 99999-9999.")
        @Schema(example = "(12) 3663-1234")
        String telefone,

        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "Informe um e-mail válido.")
        @Size(max = 120, message = "O e-mail deve ter no máximo 120 caracteres.")
        @Schema(example = "contato@hotelmirante.com")
        String email,

        @NotBlank(message = "Informe a senha.")
        @Size(min = 6, max = 60, message = "A senha deve ter entre 6 e 60 caracteres.")
        @Schema(example = "senha123")
        String senha
) {
}
