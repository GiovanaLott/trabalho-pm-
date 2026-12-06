package com.hospital.excecoes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tratamento global de erros da API. Toda exceção vira uma resposta JSON padronizada
 * ({@link RespostaErro}) com o código HTTP, o título e o código de erro definidos em
 * {@link TipoErro}, sem expor detalhes internos.
 *
 * <p>As exceções personalizadas do sistema estendem {@link HospitalException} e informam o
 * próprio {@link TipoErro}; por isso um único tratador atende todas elas, e uma exceção nova
 * passa a ser tratada sem alterar esta classe.
 *
 * <pre>
 *  400  RegraNegocioException, validação de campos, JSON inválido, parâmetro inválido
 *  404  RecursoNaoEncontradoException, rota inexistente
 *  405  método HTTP não permitido
 *  409  ChoqueHorarioException, AtendimentoIndisponivelException, QuartoIndisponivelException,
 *       QuartoSemVagasException, violação de integridade, conflito de concorrência
 *  415  tipo de mídia não suportado
 *  422  ProfissionalIncompativelException
 *  500  qualquer erro inesperado (detalhes apenas no log do servidor)
 * </pre>
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ------------------------------------------------------------------
    // Exceções personalizadas do sistema
    // ------------------------------------------------------------------

    @ExceptionHandler(HospitalException.class)
    public ResponseEntity<RespostaErro> handleExcecaoDoSistema(HospitalException ex, HttpServletRequest request) {
        log.debug("{} em {}: {}", ex.getTipoErro(), request.getRequestURI(), ex.getMessage());
        return resposta(ex.getTipoErro(), ex.getMessage(), request.getRequestURI(), null);
    }

    // ------------------------------------------------------------------
    // Persistência e concorrência
    // ------------------------------------------------------------------

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<RespostaErro> handleIntegridade(DataIntegrityViolationException ex,
                                                          HttpServletRequest request) {
        log.warn("Violação de integridade em {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return resposta(TipoErro.VIOLACAO_INTEGRIDADE,
                "A operação viola uma restrição do banco de dados (por exemplo, valor único já cadastrado ou registro em uso).",
                request.getRequestURI(), null);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<RespostaErro> handleConcorrencia(OptimisticLockingFailureException ex,
                                                           HttpServletRequest request) {
        return resposta(TipoErro.CONFLITO_CONCORRENCIA,
                "O registro foi alterado por outra operação ao mesmo tempo. Tente novamente.",
                request.getRequestURI(), null);
    }

    // ------------------------------------------------------------------
    // Validação
    // ------------------------------------------------------------------

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<RespostaErro> handleConstraintViolation(ConstraintViolationException ex,
                                                                  HttpServletRequest request) {
        Map<String, String> erros = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> erros.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return resposta(TipoErro.DADOS_INVALIDOS, "Um ou mais parâmetros são inválidos.",
                request.getRequestURI(), erros);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> erros = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> erros.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ex.getBindingResult().getGlobalErrors()
                .forEach(e -> erros.putIfAbsent(e.getObjectName(), e.getDefaultMessage()));
        return corpo(headers, RespostaErro.de(TipoErro.DADOS_INVALIDOS,
                "Um ou mais campos são inválidos.", caminho(request), erros));
    }

    // ------------------------------------------------------------------
    // Erros de requisição tratados pelo Spring MVC
    // ------------------------------------------------------------------

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        return corpo(headers, RespostaErro.de(TipoErro.REQUISICAO_INVALIDA,
                "O corpo da requisição está ausente, malformado ou contém valor em formato inválido "
                        + "(ex.: datas devem seguir o padrão yyyy-MM-dd ou yyyy-MM-ddTHH:mm:ss).",
                caminho(request), null));
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex,
                                                        HttpHeaders headers,
                                                        HttpStatusCode status,
                                                        WebRequest request) {
        String parametro = ex.getPropertyName() != null ? ex.getPropertyName() : "informado";
        return corpo(headers, RespostaErro.de(TipoErro.PARAMETRO_INVALIDO,
                "O valor '" + ex.getValue() + "' não é válido para o parâmetro " + parametro + ".",
                caminho(request), null));
    }

    /**
     * Ponto único por onde passam as demais exceções do Spring MVC (rota inexistente, método HTTP
     * não permitido, tipo de mídia não suportado, parâmetro obrigatório ausente etc.).
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex,
                                                             Object body,
                                                             HttpHeaders headers,
                                                             HttpStatusCode statusCode,
                                                             WebRequest request) {
        HttpStatus status = HttpStatus.resolve(statusCode.value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        if (status.is5xxServerError()) {
            log.error("Erro do servidor em {}", caminho(request), ex);
        }

        RespostaErro resposta = switch (status) {
            case NOT_FOUND -> RespostaErro.de(TipoErro.ROTA_NAO_ENCONTRADA,
                    "Nenhum recurso encontrado para esta rota.", caminho(request), null);
            case METHOD_NOT_ALLOWED -> RespostaErro.de(TipoErro.METODO_NAO_PERMITIDO,
                    "O método HTTP utilizado não é permitido para este recurso.", caminho(request), null);
            case UNSUPPORTED_MEDIA_TYPE -> RespostaErro.de(TipoErro.MIDIA_NAO_SUPORTADA,
                    "Envie o corpo da requisição como application/json.", caminho(request), null);
            case BAD_REQUEST -> RespostaErro.de(TipoErro.REQUISICAO_INVALIDA,
                    "A requisição possui parâmetros ausentes ou inválidos.", caminho(request), null);
            default -> new RespostaErro(LocalDateTime.now(), status.value(), status.getReasonPhrase(),
                    status.is5xxServerError() ? TipoErro.ERRO_INTERNO.getCodigo() : TipoErro.REQUISICAO_INVALIDA.getCodigo(),
                    status.is5xxServerError()
                            ? "Ocorreu um erro inesperado. Tente novamente mais tarde."
                            : "Não foi possível processar a requisição.",
                    caminho(request), null);
        };
        return ResponseEntity.status(statusCode).headers(headers).body(resposta);
    }

    // ------------------------------------------------------------------
    // Qualquer outro erro (rede de segurança)
    // ------------------------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RespostaErro> handleErroInesperado(Exception ex, HttpServletRequest request) {
        log.error("Erro inesperado em {}", request.getRequestURI(), ex);
        return resposta(TipoErro.ERRO_INTERNO, "Ocorreu um erro inesperado. Tente novamente mais tarde.",
                request.getRequestURI(), null);
    }

    // ------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------

    private ResponseEntity<RespostaErro> resposta(TipoErro tipo, String mensagem, String caminho,
                                                  Map<String, String> erros) {
        return ResponseEntity.status(tipo.getStatus()).body(RespostaErro.de(tipo, mensagem, caminho, erros));
    }

    private ResponseEntity<Object> corpo(HttpHeaders headers, RespostaErro resposta) {
        return ResponseEntity.status(resposta.status()).headers(headers).body(resposta);
    }

    private String caminho(WebRequest request) {
        if (request instanceof ServletWebRequest servletRequest) {
            return servletRequest.getRequest().getRequestURI();
        }
        return null;
    }
}
