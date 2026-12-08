package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.ArquivoInfo;
import br.edu.ifsp.vagastemporada.exception.RecursoNaoEncontradoException;
import br.edu.ifsp.vagastemporada.model.FinalidadeArquivo;
import br.edu.ifsp.vagastemporada.service.ArquivoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

import java.time.Duration;

/** Entrega as fotos de perfil e logotipos (publicos). Curriculos nao passam por aqui. */
@RestController
@Tag(name = "Arquivos", description = "Fotos de perfil e logotipos (públicos).")
@SecurityRequirements
@RequestMapping("/api/arquivos")
public class ArquivoController {

    private final ArquivoService arquivoService;

    public ArquivoController(ArquivoService arquivoService) {
        this.arquivoService = arquivoService;
    }

    /**
     * GET /api/arquivos/fotos/{id}
     *
     * Trocar a foto cria um id novo, entao o conteudo de um id nunca muda: o navegador pode
     * guardar por 1 ano sem perguntar de novo ("immutable"). O ETag (hash) responde 304 a quem
     * perguntar mesmo assim, e nesse caso os bytes nem saem do banco.
     */
    @GetMapping("/fotos/{id}")
    @Operation(summary = "Foto de perfil ou logotipo", description = "Pública. Cache de 1 ano (`immutable`): trocar a foto gera outro id. Com `If-None-Match` igual ao ETag, responde 304 sem corpo.")
    @ApiResponse(responseCode = "200", description = "A imagem (WebP, JPEG ou PNG)",
            content = @Content(mediaType = "image/*", schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "304", description = "Não mudou (ETag igual)")
    @ApiResponse(responseCode = "404", description = "Foto não existe")
    public ResponseEntity<byte[]> foto(@PathVariable Long id, WebRequest requisicao) {
        ArquivoInfo info = arquivoService.info(id)
                .filter(a -> a.finalidade() == FinalidadeArquivo.FOTO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto não encontrada."));

        String etag = "\"" + info.sha256() + "\"";
        CacheControl cache = CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable();
        if (requisicao.checkNotModified(etag)) {
            return ResponseEntity.status(304).eTag(etag).cacheControl(cache).build();
        }

        byte[] dados = arquivoService.dados(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto não encontrada."));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(info.tipoConteudo()))
                .contentLength(dados.length)
                .eTag(etag)
                .cacheControl(cache)
                .header("X-Content-Type-Options", "nosniff")
                .body(dados);
    }
}
