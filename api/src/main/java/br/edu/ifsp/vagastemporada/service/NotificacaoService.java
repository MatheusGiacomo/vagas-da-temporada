package br.edu.ifsp.vagastemporada.service;

import br.edu.ifsp.vagastemporada.dto.NotificacaoResponse;
import br.edu.ifsp.vagastemporada.exception.RecursoNaoEncontradoException;
import br.edu.ifsp.vagastemporada.model.Candidatura;
import br.edu.ifsp.vagastemporada.model.Notificacao;
import br.edu.ifsp.vagastemporada.model.StatusCandidatura;
import br.edu.ifsp.vagastemporada.model.TipoNotificacao;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.model.Vaga;
import br.edu.ifsp.vagastemporada.repository.CandidaturaDaVaga;
import br.edu.ifsp.vagastemporada.repository.NotificacaoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Avisos do sininho. Os servicos de vaga e candidatura chamam os metodos "ao..." dentro da
 * propria transacao: se a operacao falhar, o aviso tambem nao fica gravado.
 *
 * Avisos nao lidos sobre o mesmo assunto sao agrupados (pela "chave"): dez candidaturas na mesma
 * vaga viram um aviso "10 novas candidaturas", e a empresa que muda a situacao de uma candidatura
 * varias vezes gera um aviso so, com a situacao final.
 */
@Service
public class NotificacaoService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);

    /** Quantas o sininho mostra. */
    private static final int LIMITE_LISTA = 30;

    private final NotificacaoRepository repository;

    public NotificacaoService(NotificacaoRepository repository) {
        this.repository = repository;
    }

    // ---------- leitura (rotas /api/notificacoes) ----------

    @Transactional(readOnly = true)
    public List<NotificacaoResponse> recentes(Usuario usuario) {
        return repository.findByUsuarioIdOrderByCriadaEmDescIdDesc(usuario.getId(), Limit.of(LIMITE_LISTA))
                .stream()
                .map(NotificacaoResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public long naoLidas(Usuario usuario) {
        return repository.countByUsuarioIdAndLidaFalse(usuario.getId());
    }

    /** Marca uma como lida. Notificacao de outra pessoa responde 404. */
    @Transactional
    public void marcarLida(Usuario usuario, Long id) {
        if (repository.marcarLida(id, usuario.getId()) == 0) {
            throw new RecursoNaoEncontradoException("Notificação não encontrada.");
        }
    }

    /** Sem link: marca todas. Com link: so as que levam para aquela pagina (a pessoa ja esta nela). */
    @Transactional
    public int marcarLidas(Usuario usuario, String link) {
        return link == null || link.isBlank()
                ? repository.marcarTodasLidas(usuario.getId())
                : repository.marcarLidasDoLink(usuario.getId(), link.trim());
    }

    // ---------- acontecimentos ----------

    /** Para a empresa: alguem se candidatou. Agrupa com o aviso ainda nao lido da mesma vaga. */
    @Transactional
    public void aoReceberCandidatura(Vaga vaga, String nomeCandidato) {
        Long empresaId = vaga.getEmpresa().getUsuario().getId();
        String chave = chaveDaVaga(vaga.getId());
        String link = "/empresa/vagas/" + vaga.getId() + "/candidatos";

        Optional<Notificacao> pendente = repository.findFirstByUsuarioIdAndChaveAndLidaFalseOrderByIdDesc(empresaId, chave);
        if (pendente.isPresent()) {
            int total = pendente.get().getQuantidade() + 1;
            String outras = total == 2 ? "mais 1 pessoa" : "mais " + (total - 1) + " pessoas";
            pendente.get().atualizar(TipoNotificacao.NOVA_CANDIDATURA,
                    total + " novas candidaturas",
                    "%s e %s se candidataram a %s.".formatted(nomeCandidato, outras, vaga.getCargo()),
                    total);
            return;
        }
        repository.save(new Notificacao(empresaId, TipoNotificacao.NOVA_CANDIDATURA, chave,
                "Nova candidatura",
                "%s se candidatou a %s.".formatted(nomeCandidato, vaga.getCargo()),
                link));
    }

    /**
     * Para o candidato: a empresa mudou a situacao. Se ainda houver um aviso nao lido desta
     * candidatura, ele e atualizado; se a empresa voltou para "em analise" antes de o candidato
     * ver o aviso, ele simplesmente some (para o candidato, nada mudou).
     */
    @Transactional
    public void aoAlterarStatus(Candidatura candidatura, StatusCandidatura anterior) {
        StatusCandidatura novo = candidatura.getStatus();
        if (novo == anterior) {
            return;
        }
        Long candidatoId = candidatura.getCandidato().getId();
        String chave = chaveDaCandidatura(candidatura.getId());
        Optional<Notificacao> pendente = repository.findFirstByUsuarioIdAndChaveAndLidaFalseOrderByIdDesc(candidatoId, chave);

        if (novo == StatusCandidatura.EM_ANALISE && pendente.isPresent()) {
            repository.delete(pendente.get());
            return;
        }

        String empresa = candidatura.getVaga().getEmpresa().getNome();
        String cargo = candidatura.getVaga().getCargo();
        TipoNotificacao tipo;
        String titulo;
        String mensagem;
        switch (novo) {
            case APROVADA -> {
                tipo = TipoNotificacao.CANDIDATURA_APROVADA;
                titulo = "Candidatura aprovada";
                mensagem = "%s aprovou sua candidatura para %s. Fique de olho no telefone e no e-mail: a empresa vai entrar em contato."
                        .formatted(empresa, cargo);
            }
            case RECUSADA -> {
                tipo = TipoNotificacao.CANDIDATURA_RECUSADA;
                titulo = "Candidatura não selecionada";
                mensagem = "%s não seguiu com sua candidatura para %s. Há outras vagas abertas esperando por você."
                        .formatted(empresa, cargo);
            }
            default -> {
                tipo = TipoNotificacao.CANDIDATURA_EM_ANALISE;
                titulo = "Candidatura em análise";
                mensagem = "%s voltou a analisar sua candidatura para %s.".formatted(empresa, cargo);
            }
        }

        if (pendente.isPresent()) {
            pendente.get().atualizar(tipo, titulo, mensagem, 1);
        } else {
            repository.save(new Notificacao(candidatoId, tipo, chave, titulo, mensagem, "/minhas-candidaturas"));
        }
    }

    /**
     * Para os candidatos: a empresa excluiu a vaga (as candidaturas saem junto).
     * Quem ja tinha sido recusado nao e avisado de novo. Os avisos que apontavam para essa
     * vaga e para essas candidaturas deixam de fazer sentido e sao apagados.
     */
    @Transactional
    public void aoRemoverVaga(Vaga vaga, List<CandidaturaDaVaga> candidaturas) {
        List<String> chaves = new ArrayList<>();
        chaves.add(chaveDaVaga(vaga.getId()));
        candidaturas.forEach(c -> chaves.add(chaveDaCandidatura(c.id())));
        repository.excluirPorChaves(chaves);

        String mensagem = "%s removeu a vaga %s, e sua candidatura foi encerrada. Veja outras vagas abertas."
                .formatted(vaga.getEmpresa().getNome(), vaga.getCargo());
        List<Notificacao> avisos = candidaturas.stream()
                .filter(c -> c.status() != StatusCandidatura.RECUSADA)
                .map(c -> new Notificacao(c.candidatoId(), TipoNotificacao.VAGA_REMOVIDA,
                        "vaga:" + vaga.getId() + ":removida", "Vaga removida", mensagem, "/vagas"))
                .toList();
        repository.saveAll(avisos);
    }

    // ---------- limpeza ----------

    /** Todo dia de madrugada: lidas ha mais de 30 dias e qualquer uma com mais de 6 meses. */
    @Scheduled(cron = "0 30 3 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public void limpar() {
        LocalDateTime agora = LocalDateTime.now(Vaga.FUSO);
        int apagadas = repository.excluirAntigas(agora.minusDays(30), agora.minusMonths(6));
        if (apagadas > 0) {
            log.info("Limpeza de notificações: {} apagada(s).", apagadas);
        }
    }

    private static String chaveDaVaga(Long vagaId) {
        return "vaga:" + vagaId + ":candidaturas";
    }

    private static String chaveDaCandidatura(Long candidaturaId) {
        return "candidatura:" + candidaturaId + ":status";
    }
}
