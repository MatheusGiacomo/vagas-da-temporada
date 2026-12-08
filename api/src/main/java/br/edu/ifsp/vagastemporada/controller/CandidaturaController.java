package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.CandidatoResponse;
import br.edu.ifsp.vagastemporada.dto.CandidaturaResponse;
import br.edu.ifsp.vagastemporada.dto.StatusCandidaturaRequest;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.service.CandidaturaService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/candidaturas")
public class CandidaturaController {

    private final CandidaturaService candidaturaService;

    public CandidaturaController(CandidaturaService candidaturaService) {
        this.candidaturaService = candidaturaService;
    }

    /** GET /api/candidaturas/minhas -> candidaturas de quem esta logado */
    @GetMapping("/minhas")
    @PreAuthorize("hasRole('CANDIDATO')")
    public ResponseEntity<List<CandidaturaResponse>> minhas(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(candidaturaService.minhas(usuario));
    }

    /** DELETE /api/candidaturas/{id} -> 204: o candidato desiste */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('CANDIDATO')")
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
    public ResponseEntity<byte[]> curriculo(@AuthenticationPrincipal Usuario usuario, @PathVariable Long id) {
        CandidaturaService.ArquivoBaixado arquivo = candidaturaService.curriculo(usuario, id);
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
    public ResponseEntity<CandidatoResponse> alterarStatus(@AuthenticationPrincipal Usuario usuario,
                                                           @PathVariable Long id,
                                                           @RequestBody @Valid StatusCandidaturaRequest dados) {
        return ResponseEntity.ok(candidaturaService.alterarStatus(usuario, id, dados.status()));
    }
}
