package br.edu.ifsp.vagastemporada.repository;

import br.edu.ifsp.vagastemporada.model.Empresa;
import br.edu.ifsp.vagastemporada.model.Segmento;
import br.edu.ifsp.vagastemporada.model.Vaga;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface VagaRepository extends JpaRepository<Vaga, Long> {

    /**
     * Pesquisa publica: so vagas abertas, filtrando por parte do cargo e pelo segmento
     * da empresa (filtros nulos sao ignorados). O JOIN FETCH traz a empresa na mesma consulta.
     */
    @Query("""
            SELECT v FROM Vaga v JOIN FETCH v.empresa e JOIN FETCH e.usuario
            WHERE v.dataLimite >= :hoje
              AND (:cargo IS NULL OR LOWER(v.cargo) LIKE LOWER(CONCAT('%', :cargo, '%')))
              AND (:segmento IS NULL OR e.segmento = :segmento)
            ORDER BY v.criadaEm DESC, v.id DESC""")
    List<Vaga> pesquisarAbertas(@Param("hoje") LocalDate hoje,
                                @Param("cargo") String cargo,
                                @Param("segmento") Segmento segmento);

    @Query("SELECT v FROM Vaga v JOIN FETCH v.empresa e JOIN FETCH e.usuario WHERE v.id = :id")
    Optional<Vaga> buscarComEmpresa(@Param("id") Long id);

    List<Vaga> findByEmpresaOrderByCriadaEmDescIdDesc(Empresa empresa);

    long countByDataLimiteGreaterThanEqual(LocalDate hoje);

    @Query("SELECT COALESCE(SUM(v.quantidade), 0) FROM Vaga v WHERE v.dataLimite >= :hoje")
    long somarPostosAbertos(@Param("hoje") LocalDate hoje);

    @Query("SELECT COUNT(DISTINCT v.empresa) FROM Vaga v WHERE v.dataLimite >= :hoje")
    long contarEmpresasComVagaAberta(@Param("hoje") LocalDate hoje);
}
