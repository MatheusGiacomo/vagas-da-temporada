package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.UsuarioResponse;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.service.UsuarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Rotas protegidas: exigem o token JWT no cabecalho Authorization. */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    /**
     * GET /api/usuarios/me -> dados de quem esta logado.
     * O usuario vem do token (@AuthenticationPrincipal), nunca de um id enviado pelo cliente.
     */
    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> eu(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(UsuarioResponse.de(usuario));
    }

    /**
     * PUT /api/usuarios/me/foto (multipart, campo "foto") -> 200 com o usuario e o novo fotoId.
     * Serve para a foto do candidato e para o logotipo da empresa.
     */
    @PutMapping(value = "/me/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UsuarioResponse> trocarFoto(@AuthenticationPrincipal Usuario usuario,
                                                      @RequestPart("foto") MultipartFile foto) {
        return ResponseEntity.ok(usuarioService.trocarFoto(usuario, foto));
    }

    /** DELETE /api/usuarios/me/foto -> 200 com o usuario sem foto */
    @DeleteMapping("/me/foto")
    public ResponseEntity<UsuarioResponse> removerFoto(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(usuarioService.removerFoto(usuario));
    }

    /** GET /api/usuarios -> somente ADMIN (demonstra o @PreAuthorize). */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UsuarioResponse>> listar() {
        return ResponseEntity.ok(usuarioService.listarTodos());
    }
}
