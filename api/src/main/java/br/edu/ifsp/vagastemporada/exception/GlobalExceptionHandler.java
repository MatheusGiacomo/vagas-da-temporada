package br.edu.ifsp.vagastemporada.exception;

import br.edu.ifsp.vagastemporada.dto.ErroResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Transforma as excecoes da aplicacao em respostas JSON com mensagens em portugues.
 * Todas seguem o formato de ErroResponse.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Erros do Bean Validation (@Valid): 400 com a mensagem de cada campo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException ex) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(erro -> campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));

        return ResponseEntity.badRequest()
                .body(ErroResponse.of(400, "Confira os campos destacados.", campos));
    }

    /** JSON malformado ou ausente. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> corpoInvalido(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(ErroResponse.of(400, "O corpo da requisição está vazio ou com formato inválido."));
    }

    /** E-mail repetido no cadastro: 409, apontando o campo para o formulario. */
    @ExceptionHandler(EmailJaCadastradoException.class)
    public ResponseEntity<ErroResponse> emailDuplicado(EmailJaCadastradoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErroResponse.of(409, ex.getMessage(), Map.of("email", ex.getMessage())));
    }

    /** CNPJ repetido no cadastro de empresa: 409, apontando o campo. */
    @ExceptionHandler(CnpjJaCadastradoException.class)
    public ResponseEntity<ErroResponse> cnpjDuplicado(CnpjJaCadastradoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErroResponse.of(409, ex.getMessage(), Map.of("cnpj", ex.getMessage())));
    }

    @ExceptionHandler(CandidaturaDuplicadaException.class)
    public ResponseEntity<ErroResponse> candidaturaDuplicada(CandidaturaDuplicadaException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErroResponse.of(409, ex.getMessage()));
    }

    /**
     * Restricao UNIQUE do banco (ex.: dois cliques seguidos em "Enviar candidatura"
     * passam pela checagem do servico ao mesmo tempo). O banco garante e a API responde 409.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponse> violacaoIntegridade(DataIntegrityViolationException ex) {
        log.warn("Violação de integridade: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErroResponse.of(409, "Este registro já existe ou está em uso."));
    }

    /** Regra de negocio: vaga encerrada nao pode ser editada nem receber candidatura. */
    @ExceptionHandler(VagaEncerradaException.class)
    public ResponseEntity<ErroResponse> vagaEncerrada(VagaEncerradaException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ErroResponse.of(422, ex.getMessage()));
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> naoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErroResponse.of(404, ex.getMessage()));
    }

    /** Login pela opcao errada (conta de empresa na aba de candidato, ou o contrario). */
    @ExceptionHandler(PerfilIncorretoException.class)
    public ResponseEntity<ErroResponse> perfilIncorreto(PerfilIncorretoException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErroResponse.of(403, ex.getMessage()));
    }

    /** Arquivo recusado (tipo, tamanho, dimensoes): 400 com a mensagem no campo certo. */
    @ExceptionHandler(ArquivoInvalidoException.class)
    public ResponseEntity<ErroResponse> arquivoInvalido(ArquivoInvalidoException ex) {
        return ResponseEntity.badRequest()
                .body(ErroResponse.of(400, ex.getMessage(), Map.of(ex.getCampo(), ex.getMessage())));
    }

    /** Passou do limite do servidor (spring.servlet.multipart): 413. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErroResponse> uploadGrandeDemais(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ErroResponse.of(413, "O arquivo é grande demais. O currículo pode ter até 2 MB e a foto até 512 KB."));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErroResponse> parteAusente(MissingServletRequestPartException ex) {
        String campo = ex.getRequestPartName();
        return ResponseEntity.badRequest()
                .body(ErroResponse.of(400, "Envie o campo \"" + campo + "\".", Map.of(campo, "Escolha um arquivo.")));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErroResponse> tipoNaoSuportado(HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ErroResponse.of(415, "Formato da requisição não aceito nesta rota."));
    }

    /** Parametro com tipo errado, ex.: /api/vagas/abc ou ?segmento=PADARIA. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> parametroInvalido(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest()
                .body(ErroResponse.of(400, "Valor inválido para o parâmetro \"" + ex.getName() + "\"."));
    }

    /** E-mail ou senha errados no login. A mensagem nao diz qual dos dois, de proposito. */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErroResponse> credenciaisInvalidas(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErroResponse.of(401, "E-mail ou senha incorretos."));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErroResponse> autenticacao(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErroResponse.of(401, "Não foi possível entrar. Confira seus dados."));
    }

    /** Negado pelo @PreAuthorize (ex.: usuario comum acessando rota de ADMIN). */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroResponse> acessoNegado(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErroResponse.of(403, "Você não tem permissão para acessar este recurso."));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErroResponse> rotaInexistente(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErroResponse.of(404, "Recurso não encontrado."));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroResponse> metodoNaoSuportado(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ErroResponse.of(405, "Método " + ex.getMethod() + " não é aceito nesta rota."));
    }

    /** Qualquer outro erro: 500 sem expor detalhes internos. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> erroInesperado(Exception ex) {
        log.error("Erro inesperado", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErroResponse.of(500, "Erro interno no servidor. Tente novamente em instantes."));
    }
}
