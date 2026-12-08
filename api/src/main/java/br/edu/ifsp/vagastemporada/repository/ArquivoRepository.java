package br.edu.ifsp.vagastemporada.repository;

import br.edu.ifsp.vagastemporada.dto.ArquivoInfo;
import br.edu.ifsp.vagastemporada.model.Arquivo;
import br.edu.ifsp.vagastemporada.model.FinalidadeArquivo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Todas as consultas de leitura usam projecao (ArquivoInfo) ou pedem so os bytes:
 * assim os BLOBs nunca sao carregados sem necessidade.
 */
public interface ArquivoRepository extends JpaRepository<Arquivo, Long> {

    String INFO = "new br.edu.ifsp.vagastemporada.dto.ArquivoInfo("
            + "a.id, a.donoId, a.finalidade, a.tipoConteudo, a.nomeOriginal, a.tamanho, a.sha256)";

    @Query("SELECT " + INFO + " FROM Arquivo a WHERE a.id = :id")
    Optional<ArquivoInfo> buscarInfo(@Param("id") Long id);

    @Query("SELECT " + INFO + " FROM Arquivo a WHERE a.id IN :ids")
    List<ArquivoInfo> buscarInfos(@Param("ids") Collection<Long> ids);

    /** O mesmo dono ja enviou exatamente este arquivo? (deduplicacao pelo hash) */
    @Query("SELECT " + INFO + " FROM Arquivo a "
            + "WHERE a.donoId = :donoId AND a.finalidade = :finalidade AND a.sha256 = :sha256")
    Optional<ArquivoInfo> buscarPorHash(@Param("donoId") Long donoId,
                                        @Param("finalidade") FinalidadeArquivo finalidade,
                                        @Param("sha256") String sha256);

    @Query("SELECT a.dados FROM Arquivo a WHERE a.id = :id")
    Optional<byte[]> buscarDados(@Param("id") Long id);

    /** Exclusao direta, sem carregar a entidade (e os bytes) antes. */
    @Modifying
    @Query("DELETE FROM Arquivo a WHERE a.id = :id")
    int excluir(@Param("id") Long id);

    /** Curriculos que nenhuma candidatura usa mais (desistencia ou vaga excluida). */
    @Modifying
    @Query(value = """
            DELETE FROM arquivo
            WHERE finalidade = 'CURRICULO'
              AND NOT EXISTS (SELECT 1 FROM candidatura c WHERE c.curriculo_id = arquivo.id)""",
            nativeQuery = true)
    int excluirCurriculosSemUso();
}
