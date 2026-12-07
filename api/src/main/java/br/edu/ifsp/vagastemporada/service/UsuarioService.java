package br.edu.ifsp.vagastemporada.service;

import br.edu.ifsp.vagastemporada.dto.CadastroRequest;
import br.edu.ifsp.vagastemporada.dto.UsuarioResponse;
import br.edu.ifsp.vagastemporada.exception.EmailJaCadastradoException;
import br.edu.ifsp.vagastemporada.model.Perfil;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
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
