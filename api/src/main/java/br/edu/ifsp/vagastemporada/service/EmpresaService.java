package br.edu.ifsp.vagastemporada.service;

import br.edu.ifsp.vagastemporada.dto.CadastroEmpresaRequest;
import br.edu.ifsp.vagastemporada.dto.EmpresaResponse;
import br.edu.ifsp.vagastemporada.dto.UsuarioResponse;
import br.edu.ifsp.vagastemporada.exception.CnpjJaCadastradoException;
import br.edu.ifsp.vagastemporada.exception.RecursoNaoEncontradoException;
import br.edu.ifsp.vagastemporada.model.Empresa;
import br.edu.ifsp.vagastemporada.model.Perfil;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.repository.EmpresaRepository;
import br.edu.ifsp.vagastemporada.util.Documentos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmpresaService {

    private final EmpresaRepository empresaRepository;
    private final UsuarioService usuarioService;

    public EmpresaService(EmpresaRepository empresaRepository, UsuarioService usuarioService) {
        this.empresaRepository = empresaRepository;
        this.usuarioService = usuarioService;
    }

    /**
     * Cria a conta (perfil EMPRESA) e a empresa na mesma transacao:
     * se uma das duas falhar, nenhuma fica salva.
     */
    @Transactional
    public UsuarioResponse cadastrar(CadastroEmpresaRequest dados) {
        String cnpj = Documentos.apenasDigitos(dados.cnpj());
        if (empresaRepository.existsByCnpj(cnpj)) {
            throw new CnpjJaCadastradoException();
        }

        Usuario conta = usuarioService.criarConta(dados.nome(), dados.email(), dados.senha(), Perfil.EMPRESA);

        empresaRepository.save(new Empresa(
                conta,
                dados.nome().trim(),
                cnpj,
                dados.segmento(),
                dados.bairro().trim(),
                Documentos.apenasDigitos(dados.telefone())
        ));

        return UsuarioResponse.de(conta);
    }

    @Transactional(readOnly = true)
    public EmpresaResponse minha(Usuario usuario) {
        return empresaRepository.buscarComUsuario(usuario.getId())
                .map(EmpresaResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Os dados da empresa não foram encontrados."));
    }

    /** A empresa de quem esta logado. Usado pelos outros servicos para saber o dono dos dados. */
    @Transactional(readOnly = true)
    public Empresa daConta(Usuario usuario) {
        return empresaRepository.buscarComUsuario(usuario.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Os dados da empresa não foram encontrados."));
    }
}
