package br.edu.ifsp.vagastemporada.security;

import br.edu.ifsp.vagastemporada.config.LogRequisicoesFilter;
import br.edu.ifsp.vagastemporada.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Le o cabecalho "Authorization: Bearer <token>" de cada requisicao.
 * Se o token for valido, coloca o usuario no contexto de seguranca.
 * Se nao houver token ou ele for invalido, a requisicao segue sem usuario
 * e o Spring Security responde 401 nas rotas protegidas.
 *
 * Nao e um @Component de proposito: e criado no SecurityConfig para rodar
 * apenas dentro da cadeia do Spring Security (e nao duas vezes).
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIXO = "Bearer ";

    private final TokenService tokenService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthFilter(TokenService tokenService, UsuarioRepository usuarioRepository) {
        this.tokenService = tokenService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String cabecalho = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (cabecalho != null && cabecalho.startsWith(PREFIXO)
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            String token = cabecalho.substring(PREFIXO.length()).trim();

            tokenService.validarEObterEmail(token)
                    .flatMap(usuarioRepository::findByEmailIgnoreCase)
                    .ifPresent(usuario -> {
                        var autenticacao = new UsernamePasswordAuthenticationToken(
                                usuario, null, usuario.getAuthorities());
                        autenticacao.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(autenticacao);
                        // para o LogRequisicoesFilter mostrar quem fez a requisição
                        request.setAttribute(LogRequisicoesFilter.ATRIBUTO_USUARIO, usuario.getEmail());
                    });
        }

        chain.doFilter(request, response);
    }
}
