package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.EmpresaResponse;
import br.edu.ifsp.vagastemporada.dto.VagaResponse;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.service.EmpresaService;
import br.edu.ifsp.vagastemporada.service.VagaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Dados da empresa logada. A empresa vem do token, nunca de um id na URL. */
@RestController
@Tag(name = "Empresa", description = "Dados e vagas da empresa logada.")
@RequestMapping("/api/empresas/minha")
@PreAuthorize("hasRole('EMPRESA')")
public class EmpresaController {

    private final EmpresaService empresaService;
    private final VagaService vagaService;

    public EmpresaController(EmpresaService empresaService, VagaService vagaService) {
        this.empresaService = empresaService;
        this.vagaService = vagaService;
    }

    /** GET /api/empresas/minha */
    @GetMapping
    @Operation(summary = "Dados da empresa logada")
    public ResponseEntity<EmpresaResponse> minha(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(empresaService.minha(usuario));
    }

    /** GET /api/empresas/minha/vagas -> abertas e encerradas, com o total de candidaturas */
    @GetMapping("/vagas")
    @Operation(summary = "Vagas da empresa", description = "Abertas e encerradas, com o total de candidaturas de cada uma.")
    public ResponseEntity<List<VagaResponse>> vagas(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(vagaService.daEmpresa(usuario));
    }
}
