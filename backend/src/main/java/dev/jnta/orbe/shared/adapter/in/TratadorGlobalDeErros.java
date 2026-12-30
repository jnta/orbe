package dev.jnta.orbe.shared.adapter.in;

import dev.jnta.orbe.shared.ErroDeDominio;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Converte erros de domínio, validação e rotas inexistentes em Problem Details (RFC 9457). */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TratadorGlobalDeErros {

  @ExceptionHandler(ErroDeDominio.class)
  public ResponseEntity<ProblemDetail> tratarErroDeDominio(
      ErroDeDominio erro, jakarta.servlet.http.HttpServletRequest requisicao) {
    HttpStatus status =
        switch (erro.motivo()) {
          case VALIDACAO -> HttpStatus.BAD_REQUEST;
          case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
          case CONFLITO -> HttpStatus.CONFLICT;
          case NAO_AUTENTICADO -> HttpStatus.UNAUTHORIZED;
          case MUITAS_TENTATIVAS -> HttpStatus.TOO_MANY_REQUESTS;
        };
    return problema(status, titulo(status), Objects.requireNonNull(erro.getMessage()), requisicao);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetail> tratarValidacao(
      MethodArgumentNotValidException erro, jakarta.servlet.http.HttpServletRequest requisicao) {
    List<Map<String, String>> erros =
        erro.getBindingResult().getFieldErrors().stream()
            .map(campo ->
                Map.of(
                    "campo",
                    campo.getField(),
                    "mensagem",
                    Objects.requireNonNullElse(campo.getDefaultMessage(), "Valor inválido.")))
            .toList();
    ProblemDetail problema =
        criarProblema(
            HttpStatus.BAD_REQUEST,
            "Requisição inválida",
            "Um ou mais campos são inválidos.",
            requisicao);
    problema.setProperty("erros", erros);
    return response(HttpStatus.BAD_REQUEST, problema);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ProblemDetail> tratarCorpoIlegivel(
      HttpMessageNotReadableException erro, jakarta.servlet.http.HttpServletRequest requisicao) {
    return problema(
        HttpStatus.BAD_REQUEST,
        "Requisição inválida",
        "O corpo da requisição não pôde ser lido.",
        requisicao);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ProblemDetail> tratarParametroInvalido(
      MethodArgumentTypeMismatchException erro,
      jakarta.servlet.http.HttpServletRequest requisicao) {
    return problema(
        HttpStatus.BAD_REQUEST,
        "Requisição inválida",
        "Parâmetro com formato inválido: " + erro.getName() + ".",
        requisicao);
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ProblemDetail> tratarRotaInexistente(
      NoResourceFoundException erro, jakarta.servlet.http.HttpServletRequest requisicao) {
    return problema(
        HttpStatus.NOT_FOUND, "Recurso não encontrado", "Rota não encontrada.", requisicao);
  }

  private static ResponseEntity<ProblemDetail> problema(
      HttpStatus status,
      String titulo,
      String detalhe,
      jakarta.servlet.http.HttpServletRequest requisicao) {
    return response(status, criarProblema(status, titulo, detalhe, requisicao));
  }

  private static ProblemDetail criarProblema(
      HttpStatus status,
      String titulo,
      String detalhe,
      jakarta.servlet.http.HttpServletRequest requisicao) {
    ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
    problema.setTitle(titulo);
    problema.setInstance(URI.create(requisicao.getRequestURI()));
    return problema;
  }

  private static ResponseEntity<ProblemDetail> response(HttpStatus status, ProblemDetail problema) {
    return ResponseEntity.status(status)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problema);
  }

  private static String titulo(HttpStatus status) {
    return switch (status) {
      case BAD_REQUEST -> "Requisição inválida";
      case NOT_FOUND -> "Recurso não encontrado";
      case CONFLICT -> "Conflito de estado";
      case UNAUTHORIZED -> "Não autenticado";
      case TOO_MANY_REQUESTS -> "Muitas tentativas";
      default -> status.getReasonPhrase();
    };
  }
}
