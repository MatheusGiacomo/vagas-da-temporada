package br.edu.ifsp.vagastemporada.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Formato unico de erro da API. O campo "campos" so aparece em erros de validacao
 * e traz a mensagem de cada campo, para o Angular mostrar embaixo do input certo.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroResponse(
        int status,
        String mensagem,
        Map<String, String> campos,
        LocalDateTime dataHora
) {
    public static ErroResponse of(int status, String mensagem) {
        return new ErroResponse(status, mensagem, null, LocalDateTime.now());
    }

    public static ErroResponse of(int status, String mensagem, Map<String, String> campos) {
        return new ErroResponse(status, mensagem, campos, LocalDateTime.now());
    }
}
