package br.edu.ifsp.vagastemporada.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Registra no log cada requisição feita para a API, com o código de resposta.
 *
 *   [OK]     GET /api/usuarios/me -> 200 OK (12 ms) usuario=teste@teste.com
 *   [FALHOU] POST /api/auth/login -> 401 Unauthorized (84 ms)
 *
 * 2xx/3xx saem como INFO, 4xx como WARN e 5xx como ERROR.
 * Roda antes do Spring Security, então também registra os 401 e 403.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LogRequisicoesFilter extends OncePerRequestFilter {

    /** Atributo preenchido pelo JwtAuthFilter quando o token é válido. */
    public static final String ATRIBUTO_USUARIO = "usuarioLogado";

    private static final Logger log = LoggerFactory.getLogger("requisicoes");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // só rotas da API; ignora o "preflight" OPTIONS do CORS, que só polui o log
        return !request.getRequestURI().startsWith("/api")
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long inicio = System.currentTimeMillis();
        boolean estourou = false;
        try {
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException e) {
            estourou = true;
            throw e;
        } finally {
            int status = estourou ? 500 : response.getStatus();
            registrar(request, status, System.currentTimeMillis() - inicio);
        }
    }

    private void registrar(HttpServletRequest request, int status, long ms) {
        HttpStatus httpStatus = HttpStatus.resolve(status);
        String descricao = httpStatus != null ? httpStatus.getReasonPhrase() : "";
        Object usuario = request.getAttribute(ATRIBUTO_USUARIO);

        String mensagem = "%s %s %s -> %d %s (%d ms)%s".formatted(
                status < 400 ? "[OK]    " : "[FALHOU]",
                request.getMethod(),
                request.getRequestURI(),
                status,
                descricao,
                ms,
                usuario != null ? " usuario=" + usuario : "");

        if (status >= 500) {
            log.error(mensagem);
        } else if (status >= 400) {
            log.warn(mensagem);
        } else {
            log.info(mensagem);
        }
    }
}
