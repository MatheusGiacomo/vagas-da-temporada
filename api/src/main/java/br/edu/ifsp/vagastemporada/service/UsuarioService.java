package br.edu.ifsp.vagastemporada.service;

import br.edu.ifsp.vagastemporada.dto.CadastroRequest;
import br.edu.ifsp.vagastemporada.dto.UsuarioResponse;
import br.edu.ifsp.vagastemporada.exception.EmailJaCadastradoException;
import br.edu.ifsp.vagastemporada.model.FinalidadeArquivo;
import br.edu.ifsp.vagastemporada.model.Perfil;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ArquivoService arquivoService;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                          ArquivoService arquivoService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.arquivoService = arquivoService;
    }

    /**
     * Troca a foto de perfil (candidato) ou o logotipo (empresa).
     * A foto antiga e apagada: cada usuario guarda uma so.
     */
    @Transactional
    public UsuarioResponse trocarFoto(Usuario logado, MultipartFile foto) {
        Usuario usuario = recarregar(logado);
        Long antiga = usuario.getFotoId();

        Long nova = arquivoService.salvar(usuario.getId(), FinalidadeArquivo.FOTO, foto).id();
        usuario.trocarFoto(nova);

        // a mesma imagem enviada de novo devolve o mesmo id (hash): ai nao ha o que apagar
        if (antiga != null && !antiga.equals(nova)) {
            usuarioRepository.flush();
            arquivoService.excluir(antiga);
        }
        return UsuarioResponse.de(usuario);
    }

    @Transactional
    public UsuarioResponse removerFoto(Usuario logado) {
        Usuario usuario = recarregar(logado);
        Long antiga = usuario.getFotoId();
        if (antiga != null) {
            usuario.trocarFoto(null);
            usuarioRepository.flush();
            arquivoService.excluir(antiga);
        }
        return UsuarioResponse.de(usuario);
    }

    /** O usuario do token vem de fora da transacao; para alterar, busca de novo. */
    private Usuario recarregar(Usuario logado) {
        return usuarioRepository.findById(logado.getId())
                .orElseThrow(() -> new IllegalStateException("Usuário do token não existe mais."));
    }

    /** Cadastro publico de candidato. */
    @Transactional
    public UsuarioResponse cadastrarCandidato(CadastroRequest dados) {
        return UsuarioResponse.de(criarConta(dados.nome(), dados.email(), dados.senha(), Perfil.CANDIDATO));
    }

    /**
     * Cria a conta de acesso (usada pelo cadastro de candidato e pelo de empresa).
     * Confere o e-mail repetido e guarda a senha com BCrypt.
     */
    @Transactional
    public Usuario criarConta(String nome, String email, String senha, Perfil perfil) {
        String emailNormalizado = email.trim().toLowerCase();

        if (usuarioRepository.existsByEmailIgnoreCase(emailNormalizado)) {
            throw new EmailJaCadastradoException();
        }

        return usuarioRepository.save(new Usuario(
                nome.trim(),
                emailNormalizado,
                passwordEncoder.encode(senha), // BCrypt
                perfil
        ));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.findAll().stream()
                .map(UsuarioResponse::de)
                .toList();
    }
}
