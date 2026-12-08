package br.edu.ifsp.vagastemporada.repository;

import br.edu.ifsp.vagastemporada.model.Candidatura;
import br.edu.ifsp.vagastemporada.model.Empresa;
import br.edu.ifsp.vagastemporada.model.Vaga;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CandidaturaRepository extends JpaRepository<Candidatura, Long> {

    boolean existsByVagaIdAndCandidatoId(Long vagaId, Long candidatoId);

    /** Candidaturas de um candidato, com a vaga e a empresa (para a tela "Minhas candidaturas"). */
    @Query("""
            SELECT c FROM Candidatura c JOIN FETCH c.vaga v JOIN FETCH v.empresa e JOIN FETCH e.usuario
            WHERE c.candidato.id = :candidatoId
            ORDER BY c.criadaEm DESC, c.id DESC""")
    List<Candidatura> listarDoCandidato(@Param("candidatoId") Long candidatoId);

    /** Quem se candidatou a uma vaga (para a empresa). */
    @Query("""
            SELECT c FROM Candidatura c JOIN FETCH c.candidato
            WHERE c.vaga = :vaga
            ORDER BY c.criadaEm, c.id""")
    List<Candidatura> listarDaVaga(@Param("vaga") Vaga vaga);

    @Query("""
            SELECT c FROM Candidatura c JOIN FETCH c.vaga v JOIN FETCH v.empresa e JOIN FETCH e.usuario
            JOIN FETCH c.candidato
            WHERE c.id = :id""")
    Optional<Candidatura> buscarCompleta(@Param("id") Long id);

    /** Quem se candidatou, so com id, candidato e situacao (para os avisos de vaga removida). */
    @Query("""
            SELECT new br.edu.ifsp.vagastemporada.repository.CandidaturaDaVaga(c.id, c.candidato.id, c.status)
            FROM Candidatura c WHERE c.vaga.id = :vagaId""")
    List<CandidaturaDaVaga> resumirDaVaga(@Param("vagaId") Long vagaId);

    /** Total de candidaturas por vaga da empresa: cada linha e [vagaId, total]. */
    @Query("""
            SELECT c.vaga.id, COUNT(c) FROM Candidatura c
            WHERE c.vaga.empresa = :empresa
            GROUP BY c.vaga.id""")
    List<Object[]> contarPorVaga(@Param("empresa") Empresa empresa);
}
