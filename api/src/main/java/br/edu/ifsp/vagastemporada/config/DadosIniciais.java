package br.edu.ifsp.vagastemporada.config;

import br.edu.ifsp.vagastemporada.model.Perfil;
import br.edu.ifsp.vagastemporada.model.Usuario;
import br.edu.ifsp.vagastemporada.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria os usuarios de teste na primeira execucao (se ainda nao existirem).
 * A senha e criptografada com o mesmo BCrypt do cadastro.
 */
@Component
public class DadosIniciais implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosIniciais.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public DadosIniciais(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        criarSeNaoExistir("Administrador", "admin@vagas.com", "admin123", Perfil.ADMIN);
        criarSeNaoExistir("Pousada Vale Verde", "pousada@vagas.com", "pousada123", Perfil.USUARIO);
    }

    private void criarSeNaoExistir(String nome, String email, String senha, Perfil perfil) {
        if (!usuarioRepository.existsByEmailIgnoreCase(email)) {
            usuarioRepository.save(new Usuario(nome, email, passwordEncoder.encode(senha), perfil));
            log.info("Usuário de teste criado: {} / {}", email, senha);
        }
    }
}
