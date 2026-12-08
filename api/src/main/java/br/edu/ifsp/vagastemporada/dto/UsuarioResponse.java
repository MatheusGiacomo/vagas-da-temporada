package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.Perfil;
import br.edu.ifsp.vagastemporada.model.Usuario;

import java.time.LocalDateTime;

/** Dados publicos do usuario. A senha nunca sai da API. */
public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        Perfil perfil,
        LocalDateTime criadoEm,
        /** Id da foto de perfil (GET /api/arquivos/fotos/{fotoId}), ou null. */
        Long fotoId
) {
    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil(),
                usuario.getCriadoEm(),
                usuario.getFotoId()
        );
    }
}
