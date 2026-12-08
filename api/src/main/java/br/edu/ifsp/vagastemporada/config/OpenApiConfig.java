package br.edu.ifsp.vagastemporada.config;

import br.edu.ifsp.vagastemporada.dto.ErroResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;

import java.util.Comparator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Documentacao da API (springdoc-openapi): /swagger-ui.html e /v3/api-docs.
 *
 * Toda rota exige o token por padrao (como no SecurityConfig); as publicas sao marcadas com
 * {@code @SecurityRequirements} vazio. O perfil exigido e as respostas 401/403 nao sao escritos
 * a mao em cada rota: saem do proprio {@code @PreAuthorize}, entao a documentacao nao tem como
 * ficar diferente da regra que a API aplica.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Vagas da Temporada API",
                version = "1.0",
                description = """
                        Vagas de trabalho temporário em Campos do Jordão: empresas publicam vagas, candidatos se \
                        candidatam (com currículo em PDF ou imagem) e acompanham a situação.

                        **Como testar as rotas protegidas:** faça login em `POST /api/auth/login` (ex.: \
                        `pousada@vagas.com` / `pousada123` para empresa, `candidato@vagas.com` / `candidato123` \
                        para candidato), copie o `token` da resposta, clique em **Authorize** e cole o token.

                        Todos os erros têm o mesmo formato (`ErroResponse`); erros de validação trazem a mensagem \
                        de cada campo em `campos`."""),
        security = @SecurityRequirement(name = OpenApiConfig.ESQUEMA))
@SecurityScheme(
        name = OpenApiConfig.ESQUEMA,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token devolvido por POST /api/auth/login (cole só o token, sem a palavra Bearer). Vale 2 horas.")
public class OpenApiConfig {

    static final String ESQUEMA = "token";

    private static final Pattern PERFIL = Pattern.compile("hasRole\\('(\\w+)'\\)");

    /** Acrescenta o perfil exigido e as respostas 401/403 a partir do @PreAuthorize de cada rota. */
    @Bean
    public OperationCustomizer regrasDeAcesso() {
        return (operacao, metodo) -> {
            if (ehPublica(metodo)) {
                return operacao;
            }
            responder(operacao, "401", "Sem token, ou token inválido ou expirado");

            PreAuthorize regra = metodo.getMethodAnnotation(PreAuthorize.class);
            if (regra == null) {
                regra = metodo.getBeanType().getAnnotation(PreAuthorize.class);
            }
            if (regra != null) {
                Matcher m = PERFIL.matcher(regra.value());
                String perfil = m.find() ? m.group(1) : regra.value();
                responder(operacao, "403", "Logado com outro perfil (esta rota é só para " + perfil + ")");
                String descricao = operacao.getDescription();
                operacao.setDescription("**Perfil:** " + perfil + (descricao == null ? "" : "\n\n" + descricao));
            }
            return operacao;
        };
    }

    /**
     * Toda resposta de erro (4xx/5xx) mostra o ErroResponse, que e o formato real de todos os erros da API
     * (sozinho, o springdoc repetiria nelas o corpo de sucesso). E as respostas ficam em ordem de codigo.
     */
    @Bean
    public OpenApiCustomizer formatoDosErros() {
        return api -> {
            ResolvedSchema erro = ModelConverters.getInstance().resolveAsResolvedSchema(
                    new io.swagger.v3.core.converter.AnnotatedType(ErroResponse.class));
            api.getComponents().addSchemas("ErroResponse", erro.schema);
            erro.referencedSchemas.forEach(api.getComponents()::addSchemas);

            Content corpoDoErro = new Content().addMediaType("application/json",
                    new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErroResponse")));

            api.getPaths().values().forEach(caminho -> caminho.readOperations().forEach(operacao -> {
                ApiResponses respostas = operacao.getResponses();
                if (respostas == null) {
                    return;
                }
                respostas.forEach((codigo, resposta) -> {
                    if (codigo.matches("[45]\\d\\d")) {
                        resposta.setContent(corpoDoErro);
                    }
                });
                ApiResponses ordenadas = new ApiResponses();
                respostas.entrySet().stream()
                        .sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
                        .forEach(e -> ordenadas.addApiResponse(e.getKey(), e.getValue()));
                operacao.setResponses(ordenadas);
            }));
        };
    }

    private static boolean ehPublica(HandlerMethod metodo) {
        return metodo.hasMethodAnnotation(SecurityRequirements.class)
                || metodo.getBeanType().isAnnotationPresent(SecurityRequirements.class);
    }

    private static void responder(Operation operacao, String codigo, String descricao) {
        if (operacao.getResponses() == null) {
            operacao.setResponses(new ApiResponses());
        }
        operacao.getResponses().putIfAbsent(codigo, new ApiResponse().description(descricao));
    }
}
