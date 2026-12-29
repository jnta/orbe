package dev.jnta.orbe.identity.adapter.in;

import dev.jnta.orbe.identity.application.LimitadorDeTentativas;
import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.shared.adapter.in.dto.ProblemaResposta;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.time.Clock;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticação")
@SecurityRequirements
public class AuthController {

  private final AuthenticationManager gerenciadorDeAutenticacao;
  private final LimitadorDeTentativas limitador;
  private final Clock relogio;
  private final SecurityContextRepository repositorioDeContexto =
      new HttpSessionSecurityContextRepository();

  public AuthController(
      AuthenticationManager gerenciadorDeAutenticacao,
      LimitadorDeTentativas limitador,
      Clock relogio) {
    this.gerenciadorDeAutenticacao = gerenciadorDeAutenticacao;
    this.limitador = limitador;
    this.relogio = relogio;
  }

  /**
   * Estado da sessão. Forçar {@code csrfToken.getToken()} também emite o cookie XSRF-TOKEN que o
   * cliente envia em X-XSRF-TOKEN nas mutações.
   */
  @GetMapping("/session")
  @Operation(summary = "Consulta a sessão atual e emite o token CSRF")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Estado da sessão; usuario=null quando não autenticado",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = RespostaSessao.class)))
  })
  public RespostaSessao sessao(
      @Parameter(hidden = true) @Nullable @AuthenticationPrincipal UserDetails usuario,
      @Parameter(hidden = true) CsrfToken csrfToken) {
    csrfToken.getToken();
    if (usuario == null) {
      return new RespostaSessao(false, null);
    }
    return new RespostaSessao(true, usuario.getUsername());
  }

  @PostMapping("/login")
  @Operation(summary = "Autentica o usuário provisionado e abre a sessão em cookie")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Usuário autenticado; cookie de sessão emitido",
        content =
            @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = RespostaSessao.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Usuário ou senha ausentes no corpo",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "401",
        description = "Usuário ou senha inválidos",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "403",
        description = "CSRF inválido ou ausente",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class))),
    @ApiResponse(
        responseCode = "429",
        description = "Muitas tentativas de login (5 falhas em 5 min bloqueiam por 1 min)",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public RespostaSessao login(
      @Valid @RequestBody LoginRequisicao requisicao,
      HttpServletRequest requisicaoHttp,
      HttpServletResponse respostaHttp) {
    String username = requisicao.username().trim();
    if (limitador.estaBloqueado(username, relogio.instant())) {
      throw ErroDeDominio.muitasTentativas(
          "Muitas tentativas de login. Aguarde antes de tentar novamente.");
    }
    try {
      Authentication autenticacao =
          gerenciadorDeAutenticacao.authenticate(
              new UsernamePasswordAuthenticationToken(username, requisicao.password()));
      limitador.limpar(username);
      requisicaoHttp.getSession(true);
      requisicaoHttp.changeSessionId();
      SecurityContext contexto = SecurityContextHolder.createEmptyContext();
      contexto.setAuthentication(autenticacao);
      SecurityContextHolder.setContext(contexto);
      repositorioDeContexto.saveContext(contexto, requisicaoHttp, respostaHttp);
      return new RespostaSessao(true, autenticacao.getName());
    } catch (AuthenticationException excecao) {
      limitador.registrarFalha(username, relogio.instant());
      throw ErroDeDominio.naoAutenticado("Usuário ou senha inválidos.");
    }
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "Encerra a sessão atual e invalida o cookie")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Sessão encerrada e cookie invalidado"),
    @ApiResponse(
        responseCode = "403",
        description = "CSRF inválido ou ausente",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemaResposta.class)))
  })
  public void logout(HttpServletRequest requisicaoHttp, HttpServletResponse respostaHttp) {
    SecurityContextHolder.clearContext();
    HttpSession sessao = requisicaoHttp.getSession(false);
    if (sessao != null) {
      sessao.invalidate();
    }
    Cookie cookie = new Cookie("JSESSIONID", "");
    cookie.setPath("/");
    cookie.setMaxAge(0);
    cookie.setHttpOnly(true);
    respostaHttp.addCookie(cookie);
  }
}
