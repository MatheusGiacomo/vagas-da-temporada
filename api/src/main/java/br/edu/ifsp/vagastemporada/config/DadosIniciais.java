package br.edu.ifsp.vagastemporada.config;

import br.edu.ifsp.vagastemporada.model.*;
import br.edu.ifsp.vagastemporada.repository.CandidaturaRepository;
import br.edu.ifsp.vagastemporada.repository.EmpresaRepository;
import br.edu.ifsp.vagastemporada.repository.UsuarioRepository;
import br.edu.ifsp.vagastemporada.repository.VagaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Cria os dados de teste na primeira execucao: admin, um candidato e tres empresas
 * com vagas. Tudo e idempotente: o que ja existe nao e criado de novo.
 * As senhas sao criptografadas com o mesmo BCrypt do cadastro.
 */
@Component
public class DadosIniciais implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosIniciais.class);

    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final VagaRepository vagaRepository;
    private final CandidaturaRepository candidaturaRepository;
    private final PasswordEncoder passwordEncoder;

    public DadosIniciais(UsuarioRepository usuarioRepository,
                         EmpresaRepository empresaRepository,
                         VagaRepository vagaRepository,
                         CandidaturaRepository candidaturaRepository,
                         PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.empresaRepository = empresaRepository;
        this.vagaRepository = vagaRepository;
        this.candidaturaRepository = candidaturaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private record VagaExemplo(String cargo, String descricao, TipoContrato tipo, String salario,
                               int quantidade, int diasAteLimite) {
    }

    @Override
    @Transactional
    public void run(String... args) {
        conta("Administrador", "admin@vagas.com", "admin123", Perfil.ADMIN);
        Usuario candidata = conta("Ana Clara Souza", "candidato@vagas.com", "candidato123", Perfil.CANDIDATO);

        List<Vaga> vagasPousada = empresa(
                "Pousada Vale Verde", "pousada@vagas.com", "pousada123",
                "11222333000181", Segmento.HOTELARIA, "Capivari", "12999990001",
                List.of(
                        new VagaExemplo("Recepcionista",
                                "Atendimento no check-in e check-out, reservas por telefone e WhatsApp e apoio aos hóspedes. "
                                        + "Escala 6x1 com folga em dia de semana. Inglês básico é um diferencial.",
                                TipoContrato.TEMPORARIO, "2300.00", 2, 25),
                        new VagaExemplo("Camareira ou camareiro",
                                "Arrumação dos chalés, troca de enxoval e reposição de amenidades. "
                                        + "Não precisa de experiência: a pousada treina a equipe na primeira semana.",
                                TipoContrato.TEMPORARIO, "1950.00", 4, 18),
                        // ja encerrada: serve para testar a regra de negocio (PUT responde 422)
                        new VagaExemplo("Auxiliar de manutenção",
                                "Pequenos reparos, cuidado com a lareira dos chalés e com o jardim de hortênsias.",
                                TipoContrato.TEMPORARIO, "2100.00", 1, -3)));

        List<Vaga> vagasRestaurante = empresa(
                "Fondue da Serra", "restaurante@vagas.com", "restaurante123",
                "44555666000181", Segmento.GASTRONOMIA, "Vila Capivari", "12999990002",
                List.of(
                        new VagaExemplo("Garçom ou garçonete",
                                "Atendimento às mesas no jantar, com foco em fondue e vinhos. "
                                        + "Turno das 17h às 23h30, com gorjeta dividida pela equipe.",
                                TipoContrato.TEMPORARIO, "2000.00", 5, 30),
                        new VagaExemplo("Auxiliar de cozinha",
                                "Pré-preparo, organização da câmara fria e apoio ao chef nos fins de semana de maior movimento.",
                                TipoContrato.FREELANCER, "150.00", 3, 12)));

        empresa("Chocolates Araucária", "chocolataria@vagas.com", "chocolate123",
                "77888999000181", Segmento.COMERCIO, "Jaguaribe", "12999990003",
                List.of(
                        new VagaExemplo("Vendedor de loja",
                                "Atendimento no balcão, degustação de chocolates e organização da vitrine. "
                                        + "Boa oportunidade de primeiro emprego para quem tem mais de 16 anos.",
                                TipoContrato.JOVEM_APRENDIZ, "1100.00", 2, 40),
                        new VagaExemplo("Operador de caixa",
                                "Fechamento de vendas, cartões e Pix, e conferência do caixa no fim do turno.",
                                TipoContrato.CLT, "2050.00", 1, 22)));

        // uma candidatura de exemplo, para a empresa ja ter alguem na lista
        if (!vagasRestaurante.isEmpty()
                && !candidaturaRepository.existsByVagaIdAndCandidatoId(vagasRestaurante.get(0).getId(), candidata.getId())) {
            candidaturaRepository.save(new Candidatura(vagasRestaurante.get(0), candidata, "12988887777",
                    "Trabalhei na temporada passada como cumim e quero continuar no salão."));
        }
        if (!vagasPousada.isEmpty()) {
            log.info("Dados de exemplo criados: 3 empresas, 7 vagas e 1 candidatura.");
        }
    }

    private Usuario conta(String nome, String email, String senha, Perfil perfil) {
        return usuarioRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            log.info("Usuário de teste criado: {} / {} ({})", email, senha, perfil);
            return usuarioRepository.save(new Usuario(nome, email, passwordEncoder.encode(senha), perfil));
        });
    }

    /** Cria a conta, a empresa e as vagas. Se a empresa ja existe, nao mexe em nada. */
    private List<Vaga> empresa(String nome, String email, String senha, String cnpj, Segmento segmento,
                               String bairro, String telefone, List<VagaExemplo> vagas) {
        Usuario usuario = conta(nome, email, senha, Perfil.EMPRESA);
        if (usuario.getPerfil() != Perfil.EMPRESA
                || empresaRepository.findByUsuarioId(usuario.getId()).isPresent()
                || empresaRepository.existsByCnpj(cnpj)) {
            return List.of();
        }

        Empresa empresa = empresaRepository.save(new Empresa(usuario, nome, cnpj, segmento, bairro, telefone));
        LocalDate hoje = Vaga.hoje();
        return vagas.stream()
                .map(v -> vagaRepository.save(new Vaga(empresa, v.cargo(), v.descricao(), v.tipo(),
                        new BigDecimal(v.salario()), v.quantidade(), hoje.plusDays(v.diasAteLimite()))))
                .toList();
    }
}
