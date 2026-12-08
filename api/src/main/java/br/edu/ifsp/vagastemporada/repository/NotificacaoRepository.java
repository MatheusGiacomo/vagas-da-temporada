package br.edu.ifsp.vagastemporada.repository;

import br.edu.ifsp.vagastemporada.model.Notificacao;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    /** As mais recentes primeiro. */
    List<Notificacao> findByUsuarioIdOrderByCriadaEmDescIdDesc(Long usuarioId, Limit limite);

    long countByUsuarioIdAndLidaFalse(Long usuarioId);

    /** O aviso ainda nao lido sobre o mesmo assunto, se houver (para agrupar). */
    Optional<Notificacao> findFirstByUsuarioIdAndChaveAndLidaFalseOrderByIdDesc(Long usuarioId, String chave);

    @Modifying
    @Query("UPDATE Notificacao n SET n.lida = true WHERE n.id = :id AND n.usuarioId = :usuarioId")
    int marcarLida(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    @Modifying
    @Query("UPDATE Notificacao n SET n.lida = true WHERE n.usuarioId = :usuarioId AND n.lida = false")
    int marcarTodasLidas(@Param("usuarioId") Long usuarioId);

    /** Marca como lidos os avisos que levam para a pagina que a pessoa acabou de abrir. */
    @Modifying
    @Query("UPDATE Notificacao n SET n.lida = true WHERE n.usuarioId = :usuarioId AND n.lida = false AND n.link = :link")
    int marcarLidasDoLink(@Param("usuarioId") Long usuarioId, @Param("link") String link);

    @Modifying
    @Query("DELETE FROM Notificacao n WHERE n.chave IN :chaves")
    int excluirPorChaves(@Param("chaves") Collection<String> chaves);

    /** Limpeza: lidas antigas e qualquer uma muito antiga. */
    @Modifying
    @Query("DELETE FROM Notificacao n WHERE (n.lida = true AND n.criadaEm < :lidasAntes) OR n.criadaEm < :todasAntes")
    int excluirAntigas(@Param("lidasAntes") LocalDateTime lidasAntes, @Param("todasAntes") LocalDateTime todasAntes);
}
