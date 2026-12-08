package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.Notificacao;
import br.edu.ifsp.vagastemporada.model.TipoNotificacao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record NotificacaoResponse(
        Long id,
        TipoNotificacao tipo,
        @Schema(example = "3 novas candidaturas")
        String titulo,
        @Schema(example = "Ana Clara Souza e mais 2 pessoas se candidataram a Garçom.")
        String mensagem,
        @Schema(description = "Rota do front-end para onde o aviso leva", example = "/empresa/vagas/5/candidatos")
        String link,
        @Schema(description = "Quantos acontecimentos o aviso agrupa", example = "3")
        int quantidade,
        boolean lida,
        LocalDateTime criadaEm
) {
    public static NotificacaoResponse de(Notificacao n) {
        return new NotificacaoResponse(n.getId(), n.getTipo(), n.getTitulo(), n.getMensagem(), n.getLink(),
                n.getQuantidade(), n.isLida(), n.getCriadaEm());
    }

    /** Resposta do contador do sininho. */
    public record NaoLidas(@Schema(example = "2") long total) {
    }
}
