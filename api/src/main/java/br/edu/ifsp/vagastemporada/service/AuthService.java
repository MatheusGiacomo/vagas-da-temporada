package br.edu.ifsp.vagastemporada.service;

import br.edu.ifsp.vagastemporada.dto.LoginRequest;
import br.edu.ifsp.vagastemporada.dto.TokenResponse;
import br.edu.ifsp.vagastemporada.dto.UsuarioResponse;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.security.TokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthService(AuthenticationManager authenticationManager, TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    /**
     * Confere e-mail e senha (o AuthenticationManager compara com o hash BCrypt)
     * e devolve um token JWT. Se estiver errado, lanca BadCredentialsException (401).
     */
    public TokenResponse login(LoginRequest dados) {
        Authentication autenticacao = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dados.email().trim().toLowerCase(), dados.senha()));

        Usuario usuario = (Usuario) autenticacao.getPrincipal();
        TokenService.TokenGerado gerado = tokenService.gerar(usuario);

        return new TokenResponse(gerado.token(), "Bearer", gerado.expiraEm(), UsuarioResponse.de(usuario));
    }
}
