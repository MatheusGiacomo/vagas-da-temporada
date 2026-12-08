package br.edu.ifsp.vagastemporada.repository;

import br.edu.ifsp.vagastemporada.model.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    Optional<Empresa> findByUsuarioId(Long usuarioId);

    /** Com o usuario junto (para o e-mail e o logotipo), numa consulta so. */
    @org.springframework.data.jpa.repository.Query(
            "SELECT e FROM Empresa e JOIN FETCH e.usuario WHERE e.usuario.id = :usuarioId")
    Optional<Empresa> buscarComUsuario(@org.springframework.data.repository.query.Param("usuarioId") Long usuarioId);

    boolean existsByCnpj(String cnpj);
}
