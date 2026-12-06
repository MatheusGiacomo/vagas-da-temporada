package br.edu.ifsp.vagastemporada.security;

import br.edu.ifsp.vagastemporada.model.Usuario;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Gera e valida os tokens JWT (assinatura HMAC-SHA256).
 * O "subject" do token e o e-mail do usuario: e dele que sai o dono dos dados.
 */
@Service
public class TokenService {

    private final SecretKey chave;
    private final Duration validade;
    private final String emissor;

    public TokenService(@Value("${api.jwt.secret}") String segredo,
                        @Value("${api.jwt.expiracao-horas}") long horas,
                        @Value("${api.jwt.emissor}") String emissor) {
        if (segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("api.jwt.secret precisa ter pelo menos 32 caracteres.");
        }
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        this.validade = Duration.ofHours(horas);
        this.emissor = emissor;
    }

    public TokenGerado gerar(Usuario usuario) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(validade);

        String token = Jwts.builder()
                .issuer(emissor)
                .subject(usuario.getEmail())
                .claim("id", usuario.getId())
                .claim("nome", usuario.getNome())
                .claim("perfil", usuario.getPerfil().name())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiraEm))
                .signWith(chave)
                .compact();

        return new TokenGerado(token, expiraEm);
    }

    /**
     * Devolve o e-mail (subject) se o token for valido.
     * Token expirado, adulterado ou de outro emissor devolve vazio.
     */
    public Optional<String> validarEObterEmail(String token) {
        try {
            String email = Jwts.parser()
                    .verifyWith(chave)
                    .requireIssuer(emissor)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
            return Optional.ofNullable(email);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public record TokenGerado(String token, Instant expiraEm) {
    }
}
