package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.CadastroRequest;
import br.edu.ifsp.vagastemporada.dto.LoginRequest;
import br.edu.ifsp.vagastemporada.dto.TokenResponse;
import br.edu.ifsp.vagastemporada.dto.UsuarioResponse;
import br.edu.ifsp.vagastemporada.service.AuthService;
import br.edu.ifsp.vagastemporada.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/** Rotas publicas: cadastro e login. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService usuarioService;
    private final AuthService authService;

    public AuthController(UsuarioService usuarioService, AuthService authService) {
        this.usuarioService = usuarioService;
        this.authService = authService;
    }

    /** POST /api/auth/cadastro -> 201 Created */
    @PostMapping("/cadastro")
    public ResponseEntity<UsuarioResponse> cadastrar(@RequestBody @Valid CadastroRequest dados) {
        UsuarioResponse criado = usuarioService.cadastrar(dados);
        URI local = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/usuarios/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(local).body(criado);
    }

    /** POST /api/auth/login -> 200 com o token JWT */
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody @Valid LoginRequest dados) {
        return ResponseEntity.ok(authService.login(dados));
    }
}
