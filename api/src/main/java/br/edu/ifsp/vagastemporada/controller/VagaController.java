package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.CandidatoResponse;
import br.edu.ifsp.vagastemporada.dto.CandidaturaRequest;
import br.edu.ifsp.vagastemporada.dto.CandidaturaResponse;
import br.edu.ifsp.vagastemporada.dto.ResumoResponse;
import br.edu.ifsp.vagastemporada.dto.VagaRequest;
import br.edu.ifsp.vagastemporada.dto.VagaResponse;
import br.edu.ifsp.vagastemporada.model.Segmento;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.service.CandidaturaService;
import br.edu.ifsp.vagastemporada.service.VagaService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * GET (pesquisa e detalhe) e publico: qualquer pessoa ve as vagas.
 * Criar, editar, excluir e ver candidatos: so EMPRESA, e so nas proprias vagas.
 * Candidatar-se: so CANDIDATO.
 */
@RestController
@RequestMapping("/api/vagas")
public class VagaController {

    private final VagaService vagaService;
    private final CandidaturaService candidaturaService;

    public VagaController(VagaService vagaService, CandidaturaService candidaturaService) {
        this.vagaService = vagaService;
        this.candidaturaService = candidaturaService;
    }

    /** GET /api/vagas?cargo=garcom&segmento=GASTRONOMIA -> vagas abertas */
    @GetMapping
    public ResponseEntity<List<VagaResponse>> pesquisar(@RequestParam(required = false) String cargo,
                                                        @RequestParam(required = false) Segmento segmento) {
        return ResponseEntity.ok(vagaService.pesquisar(cargo, segmento));
    }

    /** GET /api/vagas/resumo -> numeros da pagina inicial */
    @GetMapping("/resumo")
    public ResponseEntity<ResumoResponse> resumo() {
        return ResponseEntity.ok(vagaService.resumo());
    }

    /** GET /api/vagas/{id} -> 200 ou 404 */
    @GetMapping("/{id}")
    public ResponseEntity<VagaResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(vagaService.buscar(id));
    }

    /** POST /api/vagas -> 201 Created, com a vaga na empresa de quem esta logado */
    @PostMapping
    @PreAuthorize("hasRole('EMPRESA')")
    public ResponseEntity<VagaResponse> criar(@AuthenticationPrincipal Usuario usuario,
                                              @RequestBody @Valid VagaRequest dados) {
        VagaResponse criada = vagaService.criar(usuario, dados);
        URI local = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(local).body(criada);
    }

    /** PUT /api/vagas/{id} -> 200, 404 (nao e sua) ou 422 (encerrada) */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('EMPRESA')")
    public ResponseEntity<VagaResponse> atualizar(@AuthenticationPrincipal Usuario usuario,
                                                  @PathVariable Long id,
                                                  @RequestBody @Valid VagaRequest dados) {
        return ResponseEntity.ok(vagaService.atualizar(usuario, id, dados));
    }

    /** DELETE /api/vagas/{id} -> 204 ou 404 */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('EMPRESA')")
    public ResponseEntity<Void> excluir(@AuthenticationPrincipal Usuario usuario, @PathVariable Long id) {
        vagaService.excluir(usuario, id);
        return ResponseEntity.noContent().build();
    }

    /** GET /api/vagas/{id}/candidaturas -> quem se candidatou (so a empresa dona) */
    @GetMapping("/{id}/candidaturas")
    @PreAuthorize("hasRole('EMPRESA')")
    public ResponseEntity<List<CandidatoResponse>> candidatos(@AuthenticationPrincipal Usuario usuario,
                                                              @PathVariable Long id) {
        return ResponseEntity.ok(vagaService.candidatos(usuario, id));
    }

    /**
     * POST /api/vagas/{id}/candidaturas (JSON, sem arquivo) -> 201, 404, 409 (repetida) ou 422 (encerrada).
     * Aceita "curriculoId" para reaproveitar um curriculo ja enviado.
     */
    @PostMapping(value = "/{id}/candidaturas", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('CANDIDATO')")
    public ResponseEntity<CandidaturaResponse> candidatar(@AuthenticationPrincipal Usuario usuario,
                                                          @PathVariable Long id,
                                                          @RequestBody @Valid CandidaturaRequest dados) {
        return candidaturaCriada(candidaturaService.candidatar(usuario, id, dados, null));
    }

    /**
     * POST /api/vagas/{id}/candidaturas (multipart) com o curriculo:
     * parte "dados" (JSON com telefone e mensagem) e parte "curriculo" (PDF ou imagem, opcional).
     */
    @PostMapping(value = "/{id}/candidaturas", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CANDIDATO')")
    public ResponseEntity<CandidaturaResponse> candidatarComCurriculo(
            @AuthenticationPrincipal Usuario usuario,
            @PathVariable Long id,
            @RequestPart("dados") @Valid CandidaturaRequest dados,
            @RequestPart(value = "curriculo", required = false) MultipartFile curriculo) {
        return candidaturaCriada(candidaturaService.candidatar(usuario, id, dados, curriculo));
    }

    private ResponseEntity<CandidaturaResponse> candidaturaCriada(CandidaturaResponse criada) {
        URI local = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/candidaturas/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(local).body(criada);
    }
}
