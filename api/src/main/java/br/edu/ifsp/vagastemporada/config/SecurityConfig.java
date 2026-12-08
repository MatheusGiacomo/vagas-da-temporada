package br.edu.ifsp.vagastemporada.config;

import br.edu.ifsp.vagastemporada.repository.UsuarioRepository;
import br.edu.ifsp.vagastemporada.security.JwtAuthFilter;
import br.edu.ifsp.vagastemporada.security.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
@EnableMethodSecurity // libera o uso de @PreAuthorize nos controllers
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           TokenService tokenService,
                                           UsuarioRepository usuarioRepository) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)              // API sem sessao/cookie
                .cors(Customizer.withDefaults())                    // usa o corsConfigurationSource abaixo
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/cadastro", "/api/auth/cadastro/empresa",
                                "/api/auth/login").permitAll()
                        // pesquisa, resumo e detalhe de vaga sao publicos ("*" e um segmento so:
                        // /api/vagas/1/candidaturas continua exigindo login)
                        .requestMatchers(HttpMethod.GET, "/api/vagas", "/api/vagas/*").permitAll()
                        // fotos de perfil e logotipos sao publicos (curriculos nao: ficam em /api/candidaturas)
                        .requestMatchers(HttpMethod.GET, "/api/arquivos/fotos/*").permitAll()
                        // documentacao da API (Swagger UI e o JSON do OpenAPI)
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        // sem token ou token invalido
                        .authenticationEntryPoint((req, res, e) ->
                                escreverErro(res, 401, "Faça login para continuar."))
                        // logado, mas sem permissao
                        .accessDeniedHandler((req, res, e) ->
                                escreverErro(res, 403, "Você não tem permissão para acessar este recurso."))
                )
                .addFilterBefore(new JwtAuthFilter(tokenService, usuarioRepository),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Usado pelo AuthenticationManager no login: busca o usuario pelo e-mail. */
    @Bean
    public UserDetailsService userDetailsService(UsuarioRepository usuarioRepository) {
        return email -> usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado."));
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${api.cors.origem}") String origem) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(origem));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Location", "Content-Disposition"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    private static void escreverErro(jakarta.servlet.http.HttpServletResponse res,
                                     int status, String mensagem) throws java.io.IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write("""
                {"status":%d,"mensagem":"%s","dataHora":"%s"}"""
                .formatted(status, mensagem, LocalDateTime.now()));
    }
}
