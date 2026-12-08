package br.edu.ifsp.vagastemporada.service;

import br.edu.ifsp.vagastemporada.dto.ArquivoInfo;
import br.edu.ifsp.vagastemporada.dto.ArquivoResumo;
import br.edu.ifsp.vagastemporada.exception.ArquivoInvalidoException;
import br.edu.ifsp.vagastemporada.model.Arquivo;
import br.edu.ifsp.vagastemporada.model.FinalidadeArquivo;
import br.edu.ifsp.vagastemporada.repository.ArquivoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Recebe, valida e guarda os arquivos enviados.
 *
 * O navegador ja manda as imagens reduzidas (WebP ou JPEG), mas a API nao confia nisso:
 * - o tipo e descoberto pelos primeiros bytes ("assinatura"), nao pela extensao nem pelo Content-Type;
 * - de imagens, so o cabecalho e lido para saber largura e altura (sem decodificar os pixels),
 *   o que barra arquivos com dimensoes absurdas sem gastar memoria;
 * - SVG nao e aceito (pode conter script);
 * - o mesmo arquivo enviado de novo pelo mesmo dono e reaproveitado (hash SHA-256).
 */
@Service
public class ArquivoService {

    private static final Logger log = LoggerFactory.getLogger(ArquivoService.class);

    public static final String JPEG = "image/jpeg";
    public static final String PNG = "image/png";
    public static final String WEBP = "image/webp";
    public static final String PDF = "application/pdf";

    /** Regras de cada finalidade: tipos aceitos, tamanho maximo e maior lado da imagem. */
    private record Regra(String campo, Set<String> tipos, int maxBytes, int maxLado, String descricaoTipos) {
    }

    private static final Map<FinalidadeArquivo, Regra> REGRAS = Map.of(
            // o navegador manda 400x400 em WebP (uns 30 KB); o limite e folgado para quem usa a API direto
            FinalidadeArquivo.FOTO, new Regra("foto", Set.of(JPEG, PNG, WEBP), 512 * 1024, 1024,
                    "JPG, PNG ou WebP"),
            FinalidadeArquivo.CURRICULO, new Regra("curriculo", Set.of(PDF, JPEG, PNG, WEBP), 2 * 1024 * 1024, 4096,
                    "PDF, JPG, PNG ou WebP"));

    static {
        // le as imagens so em memoria, sem criar arquivos temporarios em disco
        ImageIO.setUseCache(false);
    }

    private final ArquivoRepository arquivoRepository;

    public ArquivoService(ArquivoRepository arquivoRepository) {
        this.arquivoRepository = arquivoRepository;
    }

    /**
     * Valida e guarda o arquivo. Se o mesmo dono ja enviou exatamente o mesmo conteudo
     * para a mesma finalidade, devolve o que ja existe em vez de gravar de novo.
     */
    @Transactional
    public ArquivoInfo salvar(Long donoId, FinalidadeArquivo finalidade, MultipartFile enviado) {
        Regra regra = REGRAS.get(finalidade);

        if (enviado == null || enviado.isEmpty()) {
            throw new ArquivoInvalidoException(regra.campo(), "Escolha um arquivo.");
        }
        if (enviado.getSize() > regra.maxBytes()) {
            throw new ArquivoInvalidoException(regra.campo(),
                    "O arquivo tem " + tamanhoLegivel(enviado.getSize()) + ". O máximo é "
                            + tamanhoLegivel(regra.maxBytes()) + ".");
        }

        byte[] dados = lerBytes(enviado, regra);
        String tipo = detectarTipo(dados);
        if (tipo == null || !regra.tipos().contains(tipo)) {
            throw new ArquivoInvalidoException(regra.campo(),
                    "Formato não aceito. Envie um arquivo " + regra.descricaoTipos() + ".");
        }

        int[] dimensoes = null;
        if (PDF.equals(tipo)) {
            conferirPdf(dados, regra);
        } else {
            dimensoes = lerDimensoes(dados, tipo, regra);
        }
        Integer largura = dimensoes == null ? null : dimensoes[0];
        Integer altura = dimensoes == null ? null : dimensoes[1];

        String hash = sha256(dados);
        return arquivoRepository.buscarPorHash(donoId, finalidade, hash).orElseGet(() -> {
            Arquivo novo = arquivoRepository.save(new Arquivo(donoId, finalidade, tipo,
                    nomeSeguro(enviado.getOriginalFilename()), largura, altura, hash, dados));
            return new ArquivoInfo(novo.getId(), donoId, finalidade, tipo, novo.getNomeOriginal(),
                    novo.getTamanho(), hash);
        });
    }

    @Transactional(readOnly = true)
    public java.util.Optional<ArquivoInfo> info(Long id) {
        return arquivoRepository.buscarInfo(id);
    }

    @Transactional(readOnly = true)
    public java.util.Optional<byte[]> dados(Long id) {
        return arquivoRepository.buscarDados(id);
    }

    /**
     * Resumos de varios arquivos numa consulta so (para listas de candidaturas).
     * Devolve um HashMap: get(null) responde null (candidatura sem curriculo) em vez de lancar excecao.
     */
    @Transactional(readOnly = true)
    public Map<Long, ArquivoResumo> resumos(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return arquivoRepository.buscarInfos(ids).stream()
                .map(ArquivoResumo::de)
                .collect(Collectors.toMap(ArquivoResumo::id, Function.identity(), (x, y) -> x, HashMap::new));
    }

    @Transactional
    public void excluir(Long id) {
        arquivoRepository.excluir(id);
    }

    /** Apaga os curriculos que ficaram sem candidatura. Chamado apos desistencia e exclusao de vaga. */
    @Transactional
    public void limparCurriculosSemUso() {
        int apagados = arquivoRepository.excluirCurriculosSemUso();
        if (apagados > 0) {
            log.info("{} currículo(s) sem candidatura apagado(s).", apagados);
        }
    }

    /**
     * Rede de seguranca: a cada hora, caso algum curriculo tenha ficado para tras.
     * Tem o proprio @Transactional porque chamada interna (this.metodo()) nao passa pelo proxy do Spring.
     */
    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT5M")
    @Transactional
    public void limpezaPeriodica() {
        int apagados = arquivoRepository.excluirCurriculosSemUso();
        if (apagados > 0) {
            log.info("Limpeza periódica: {} currículo(s) sem candidatura apagado(s).", apagados);
        }
    }

    // ---------- validacao ----------

    private static byte[] lerBytes(MultipartFile enviado, Regra regra) {
        try {
            return enviado.getBytes();
        } catch (IOException e) {
            throw new ArquivoInvalidoException(regra.campo(), "Não foi possível ler o arquivo. Tente de novo.");
        }
    }

    /** Descobre o tipo pela assinatura nos primeiros bytes. */
    static String detectarTipo(byte[] b) {
        if (comeca(b, 0xFF, 0xD8, 0xFF)) {
            return JPEG;
        }
        if (comeca(b, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return PNG;
        }
        if (b.length >= 12 && comeca(b, 'R', 'I', 'F', 'F')
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return WEBP;
        }
        if (comeca(b, '%', 'P', 'D', 'F', '-')) {
            return PDF;
        }
        return null;
    }

    private static boolean comeca(byte[] b, int... assinatura) {
        if (b.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if ((b[i] & 0xFF) != assinatura[i]) {
                return false;
            }
        }
        return true;
    }

    /** Le largura e altura so do cabecalho e confere se o leitor concorda com o tipo detectado. */
    private static int[] lerDimensoes(byte[] dados, String tipo, Regra regra) {
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(dados))) {
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
            if (!leitores.hasNext()) {
                throw imagemCorrompida(regra);
            }
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(entrada, true, true);
                String formato = leitor.getFormatName().toLowerCase();
                boolean confere = switch (tipo) {
                    case JPEG -> formato.contains("jpeg") || formato.contains("jpg");
                    case PNG -> formato.contains("png");
                    case WEBP -> formato.contains("webp");
                    default -> false;
                };
                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);
                if (!confere || largura <= 0 || altura <= 0) {
                    throw imagemCorrompida(regra);
                }
                if (largura > regra.maxLado() || altura > regra.maxLado()) {
                    throw new ArquivoInvalidoException(regra.campo(),
                            "A imagem tem " + largura + " x " + altura + " pixels. O máximo é "
                                    + regra.maxLado() + " pixels em cada lado.");
                }
                return new int[]{largura, altura};
            } finally {
                leitor.dispose();
            }
        } catch (IOException e) {
            throw imagemCorrompida(regra);
        }
    }

    /** Um PDF de verdade termina com "%%EOF" (perto do fim, as vezes seguido de espacos). */
    private static void conferirPdf(byte[] dados, Regra regra) {
        int inicio = Math.max(0, dados.length - 1024);
        String fim = new String(dados, inicio, dados.length - inicio, StandardCharsets.ISO_8859_1);
        if (!fim.contains("%%EOF")) {
            throw new ArquivoInvalidoException(regra.campo(),
                    "O PDF parece incompleto ou corrompido. Gere o arquivo de novo e envie outra vez.");
        }
    }

    private static ArquivoInvalidoException imagemCorrompida(Regra regra) {
        return new ArquivoInvalidoException(regra.campo(), "A imagem parece corrompida. Tente outra.");
    }

    private static String sha256(byte[] dados) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Tira caminho, caracteres de controle e aspas do nome, e limita o tamanho. */
    private static String nomeSeguro(String original) {
        if (original == null || original.isBlank()) {
            return null;
        }
        String nome = original.replace('\\', '/');
        nome = nome.substring(nome.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}\"<>]", "")
                .trim();
        if (nome.isEmpty()) {
            return null;
        }
        return nome.length() > 120 ? nome.substring(nome.length() - 120) : nome;
    }

    public static String tamanhoLegivel(long bytes) {
        if (bytes < 1024 * 1024) {
            return Math.max(1, Math.round(bytes / 1024.0)) + " KB";
        }
        return String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f MB", bytes / (1024.0 * 1024));
    }
}
