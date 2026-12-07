package br.edu.ifsp.vagastemporada.repository;

import br.edu.ifsp.vagastemporada.model.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    Optional<Empresa> findByUsuarioId(Long usuarioId);

    boolean existsByCnpj(String cnpj);
}
