package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.CadastroEmpresaRequest;
import br.edu.ifsp.vagastemporada.dto.CadastroRequest;
import br.edu.ifsp.vagastemporada.dto.LoginRequest;
import br.edu.ifsp.vagastemporada.dto.TokenResponse;
import br.edu.ifsp.vagastemporada.dto.UsuarioResponse;
import br.edu.ifsp.vagastemporada.service.AuthService;
import br.edu.ifsp.vagastemporada.service.EmpresaService;
import br.edu.ifsp.vagastemporada.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/** Rotas publicas: cadastro (de candidato e de empresa) e login. */
@RestController
@Tag(name = "Autenticação", description = "Cadastro e login (rotas públicas).")
@SecurityRequirements
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService usuarioService;
    private final EmpresaService empresaService;
    private final AuthService authService;

    public AuthController(UsuarioService usuarioService, EmpresaService empresaService, AuthService authService) {
        this.usuarioService = usuarioService;
        this.empresaService = empresaService;
        this.authService = authService;
    }

    /** POST /api/auth/cadastro -> 201 Created (conta de candidato) */
    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um candidato")
    @ApiResponse(responseCode = "400", description = "Campos inválidos")
    @ApiResponse(responseCode = "409", description = "E-mail já cadastrado")
    public ResponseEntity<UsuarioResponse> cadastrar(@RequestBody @Valid CadastroRequest dados) {
        return criado(usuarioService.cadastrarCandidato(dados));
    }

    /** POST /api/auth/cadastro/empresa -> 201 Created (conta de empresa + dados da empresa) */
    @PostMapping("/cadastro/empresa")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra uma empresa", description = "Cria a conta e os dados da empresa juntos. O CNPJ é validado pelos dígitos verificadores.")
    @ApiResponse(responseCode = "400", description = "Campos inválidos")
    @ApiResponse(responseCode = "409", description = "E-mail ou CNPJ já cadastrado")
    public ResponseEntity<UsuarioResponse> cadastrarEmpresa(@RequestBody @Valid CadastroEmpresaRequest dados) {
        return criado(empresaService.cadastrar(dados));
    }

    private ResponseEntity<UsuarioResponse> criado(UsuarioResponse criado) {
        URI local = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/usuarios/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(local).body(criado);
    }

    /** POST /api/auth/login -> 200 com o token JWT */
    @PostMapping("/login")
    @Operation(summary = "Entra e recebe o token JWT", description = "`perfil` é opcional (CANDIDATO ou EMPRESA): indica por qual opção a pessoa entrou e, se não bater com a conta, o login é recusado com uma mensagem explicando.")
    @ApiResponse(responseCode = "200", description = "Token JWT e dados do usuário")
    @ApiResponse(responseCode = "400", description = "Campos inválidos")
    @ApiResponse(responseCode = "401", description = "E-mail ou senha incorretos")
    @ApiResponse(responseCode = "403", description = "Conta de outro perfil (ex.: empresa entrando como candidato)")
    public ResponseEntity<TokenResponse> login(@RequestBody @Valid LoginRequest dados) {
        return ResponseEntity.ok(authService.login(dados));
    }
}
