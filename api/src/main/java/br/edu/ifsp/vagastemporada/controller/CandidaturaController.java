package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.ArquivoBaixado;
import br.edu.ifsp.vagastemporada.dto.CandidatoResponse;
import br.edu.ifsp.vagastemporada.dto.CandidaturaResponse;
import br.edu.ifsp.vagastemporada.dto.StatusCandidaturaRequest;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.service.CandidaturaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@Tag(name = "Candidaturas", description = "Acompanhamento pelo candidato e decisão da empresa.")
@RequestMapping("/api/candidaturas")
public class CandidaturaController {

    private final CandidaturaService candidaturaService;

    public CandidaturaController(CandidaturaService candidaturaService) {
        this.candidaturaService = candidaturaService;
    }

    /** GET /api/candidaturas/minhas -> candidaturas de quem esta logado */
    @GetMapping("/minhas")
    @PreAuthorize("hasRole('CANDIDATO')")
    @Operation(summary = "Minhas candidaturas", description = "Com a vaga, a empresa, a situação e o currículo enviado.")
    public ResponseEntity<List<CandidaturaResponse>> minhas(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(candidaturaService.minhas(usuario));
    }

    /** DELETE /api/candidaturas/{id} -> 204: o candidato desiste */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('CANDIDATO')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desiste de uma candidatura")
    @ApiResponse(responseCode = "404", description = "Candidatura não existe ou é de outra pessoa")
    public ResponseEntity<Void> desistir(@AuthenticationPrincipal Usuario usuario, @PathVariable Long id) {
        candidaturaService.desistir(usuario, id);
        return ResponseEntity.noContent().build();
    }

    /**
     * GET /api/candidaturas/{id}/curriculo -> o arquivo (PDF ou imagem).
     * So o candidato e a empresa dona da vaga; para os outros, 404.
     * "private, no-store": dado pessoal, nao fica em cache compartilhado nem no disco do navegador.
     */
    @GetMapping("/{id}/curriculo")
    @Operation(summary = "Baixa o currículo de uma candidatura", description = "Só o próprio candidato e a empresa dona da vaga. Vai com `Cache-Control: private, no-store`.")
    @ApiResponse(responseCode = "200", description = "O arquivo",
            content = {@Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = "image/*", schema = @Schema(type = "string", format = "binary"))})
    @ApiResponse(responseCode = "404", description = "Sem currículo, ou a pessoa logada não pode vê-lo")
    public ResponseEntity<byte[]> curriculo(@AuthenticationPrincipal Usuario usuario, @PathVariable Long id) {
        ArquivoBaixado arquivo = candidaturaService.curriculo(usuario, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.tipo()))
                .contentLength(arquivo.dados().length)
                .cacheControl(CacheControl.noStore().cachePrivate())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(arquivo.nome(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(arquivo.dados());
    }

    /** PATCH /api/candidaturas/{id}/status -> a empresa aprova ou recusa */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('EMPRESA')")
    @Operation(summary = "Aprova ou recusa uma candidatura", description = "EM_ANALISE, APROVADA ou RECUSADA. O candidato recebe uma notificação.")
    @ApiResponse(responseCode = "200", description = "Candidatura com a nova situação")
    @ApiResponse(responseCode = "404", description = "Candidatura não existe ou é de vaga de outra empresa")
    public ResponseEntity<CandidatoResponse> alterarStatus(@AuthenticationPrincipal Usuario usuario,
                                                           @PathVariable Long id,
                                                           @RequestBody @Valid StatusCandidaturaRequest dados) {
        return ResponseEntity.ok(candidaturaService.alterarStatus(usuario, id, dados.status()));
    }
}
