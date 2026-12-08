package br.edu.ifsp.vagastemporada.controller;

import br.edu.ifsp.vagastemporada.dto.NotificacaoResponse;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.service.NotificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Avisos de quem esta logado (o sininho). Cada pessoa so ve e mexe nos proprios. */
@RestController
@RequestMapping("/api/notificacoes")
@Tag(name = "Notificações", description = "Avisos do sininho: nova candidatura (para a empresa), "
        + "aprovação, recusa e vaga removida (para o candidato).")
public class NotificacaoController {

    private final NotificacaoService notificacaoService;

    public NotificacaoController(NotificacaoService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @GetMapping
    @Operation(summary = "Lista as 30 notificações mais recentes",
            description = "Lidas e não lidas, das mais novas para as mais antigas.")
    public ResponseEntity<List<NotificacaoResponse>> listar(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(notificacaoService.recentes(usuario));
    }

    @GetMapping("/nao-lidas")
    @Operation(summary = "Quantas notificações não foram lidas",
            description = "Resposta mínima, feita para o número no sininho, que o site consulta a cada minuto.")
    public ResponseEntity<NotificacaoResponse.NaoLidas> naoLidas(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new NotificacaoResponse.NaoLidas(notificacaoService.naoLidas(usuario)));
    }

    @PatchMapping("/{id}/lida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Marca uma notificação como lida")
    @ApiResponse(responseCode = "404", description = "Notificação não existe ou é de outra pessoa")
    public ResponseEntity<Void> marcarLida(@AuthenticationPrincipal Usuario usuario, @PathVariable Long id) {
        notificacaoService.marcarLida(usuario, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/lidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Marca várias notificações como lidas",
            description = "Sem `link`, marca todas. Com `link`, só as que levam para aquela página: "
                    + "o site chama assim quando a pessoa abre a página, porque ela já está vendo o que o aviso dizia.")
    public ResponseEntity<Void> marcarLidas(
            @AuthenticationPrincipal Usuario usuario,
            @Parameter(description = "Rota do front-end", example = "/minhas-candidaturas")
            @RequestParam(required = false) String link) {
        notificacaoService.marcarLidas(usuario, link);
        return ResponseEntity.noContent().build();
    }
}
