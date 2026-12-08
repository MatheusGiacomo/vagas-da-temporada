package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.ArquivoBaixado;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * GET (pesquisa e detalhe) e publico: qualquer pessoa ve as vagas.
 * Criar, editar, excluir e ver candidatos: so EMPRESA, e so nas proprias vagas.
 * Candidatar-se: so CANDIDATO.
 */
@RestController
@Tag(name = "Vagas", description = "Pesquisa pública, publicação pela empresa e candidatura.")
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
    @SecurityRequirements
    @Operation(summary = "Pesquisa vagas abertas", description = "Pública. Filtros opcionais: parte do cargo (sem diferenciar acentos e maiúsculas) e segmento. Vagas com a data limite vencida não aparecem.")
    @ApiResponse(responseCode = "200", description = "Vagas abertas, das mais recentes para as mais antigas")
    @ApiResponse(responseCode = "400", description = "Segmento inválido")
    public ResponseEntity<List<VagaResponse>> pesquisar(@RequestParam(required = false) String cargo,
                                                        @RequestParam(required = false) Segmento segmento) {
        return ResponseEntity.ok(vagaService.pesquisar(cargo, segmento));
    }

    /** GET /api/vagas/resumo -> numeros da pagina inicial */
    @GetMapping("/resumo")
    @SecurityRequirements
    @Operation(summary = "Números da página inicial", description = "Pública: vagas abertas, postos somados e empresas contratando.")
    public ResponseEntity<ResumoResponse> resumo() {
        return ResponseEntity.ok(vagaService.resumo());
    }

    /** GET /api/vagas/{id} -> 200 ou 404 */
    @GetMapping("/{id}")
    @SecurityRequirements
    @Operation(summary = "Detalhe de uma vaga", description = "Pública. Também mostra vagas encerradas, para quem tem o link.")
    @ApiResponse(responseCode = "200", description = "A vaga")
    @ApiResponse(responseCode = "404", description = "Vaga não existe")
    public ResponseEntity<VagaResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(vagaService.buscar(id));
    }

    /** POST /api/vagas -> 201 Created, com a vaga na empresa de quem esta logado */
    @PostMapping
    @PreAuthorize("hasRole('EMPRESA')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Publica uma vaga", description = "A vaga fica na empresa de quem está logado (vem do token). Responde com o cabeçalho Location.")
    @ApiResponse(responseCode = "400", description = "Campos inválidos (mensagem de cada um em `campos`)")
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
    @Operation(summary = "Edita uma vaga da empresa")
    @ApiResponse(responseCode = "200", description = "Vaga editada")
    @ApiResponse(responseCode = "400", description = "Campos inválidos")
    @ApiResponse(responseCode = "404", description = "Vaga não existe ou é de outra empresa")
    @ApiResponse(responseCode = "422", description = "Vaga encerrada (data limite já passou): VagaEncerradaException")
    public ResponseEntity<VagaResponse> atualizar(@AuthenticationPrincipal Usuario usuario,
                                                  @PathVariable Long id,
                                                  @RequestBody @Valid VagaRequest dados) {
        return ResponseEntity.ok(vagaService.atualizar(usuario, id, dados));
    }

    /** DELETE /api/vagas/{id} -> 204 ou 404 */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('EMPRESA')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui uma vaga da empresa", description = "As candidaturas saem junto, e os candidatos que não tinham sido recusados recebem uma notificação.")
    @ApiResponse(responseCode = "404", description = "Vaga não existe ou é de outra empresa")
    public ResponseEntity<Void> excluir(@AuthenticationPrincipal Usuario usuario, @PathVariable Long id) {
        vagaService.excluir(usuario, id);
        return ResponseEntity.noContent().build();
    }

    /** GET /api/vagas/{id}/candidaturas -> quem se candidatou (so a empresa dona) */
    @GetMapping("/{id}/candidaturas")
    @PreAuthorize("hasRole('EMPRESA')")
    @Operation(summary = "Quem se candidatou a uma vaga", description = "Com contato, foto e currículo de cada candidato.")
    @ApiResponse(responseCode = "200", description = "Candidatos, por ordem de chegada")
    @ApiResponse(responseCode = "404", description = "Vaga não existe ou é de outra empresa")
    public ResponseEntity<List<CandidatoResponse>> candidatos(@AuthenticationPrincipal Usuario usuario,
                                                              @PathVariable Long id) {
        return ResponseEntity.ok(vagaService.candidatos(usuario, id));
    }

    /** GET /api/vagas/{id}/candidaturas/exportar -> planilha CSV com os candidatos (so a empresa dona) */
    @GetMapping("/{id}/candidaturas/exportar")
    @PreAuthorize("hasRole('EMPRESA')")
    @Operation(summary = "Baixa os candidatos em planilha (CSV)", description = "CSV com separador `;` e UTF-8 com BOM, para abrir direto no Excel em português. Colunas: nome, e-mail, telefone, situação, data, se enviou currículo e mensagem.")
    @ApiResponse(responseCode = "200", description = "Planilha (anexo `candidatos-<cargo>-<data>.csv`)",
            content = @Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "404", description = "Vaga não existe ou é de outra empresa")
    public ResponseEntity<byte[]> exportarCandidatos(@AuthenticationPrincipal Usuario usuario,
                                                     @PathVariable Long id) {
        ArquivoBaixado planilha = vagaService.exportarCandidatos(usuario, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(planilha.tipo()))
                .contentLength(planilha.dados().length)
                .cacheControl(CacheControl.noStore().cachePrivate()) // dados pessoais dos candidatos
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(planilha.nome(), StandardCharsets.UTF_8).build().toString())
                .body(planilha.dados());
    }

    /**
     * POST /api/vagas/{id}/candidaturas (JSON, sem arquivo) -> 201, 404, 409 (repetida) ou 422 (encerrada).
     * Aceita "curriculoId" para reaproveitar um curriculo ja enviado.
     */
    @PostMapping(value = "/{id}/candidaturas", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('CANDIDATO')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Candidata-se a uma vaga", description = "Envie JSON (sem arquivo; `curriculoId` reaproveita um currículo já enviado) **ou** multipart com a parte `dados` (JSON) e a parte `curriculo` (PDF, JPEG, PNG ou WebP até 2 MB). A empresa recebe uma notificação.")
    @ApiResponse(responseCode = "400", description = "Campos ou arquivo inválidos")
    @ApiResponse(responseCode = "404", description = "Vaga não existe")
    @ApiResponse(responseCode = "409", description = "Já se candidatou a esta vaga")
    @ApiResponse(responseCode = "413", description = "Arquivo grande demais")
    @ApiResponse(responseCode = "422", description = "Vaga encerrada: VagaEncerradaException")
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
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Candidata-se a uma vaga")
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
