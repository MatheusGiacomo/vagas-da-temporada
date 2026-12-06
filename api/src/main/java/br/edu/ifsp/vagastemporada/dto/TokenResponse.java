package br.edu.ifsp.vagastemporada.dto;

import java.time.Instant;

/** Resposta do login: o token JWT e os dados basicos do usuario para o front-end. */
public record TokenResponse(
        String token,
        String tipo,
        Instant expiraEm,
        UsuarioResponse usuario
) {
}
