package dev.jnta.orbe.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.suporte.RelogioMutavel;
import dev.jnta.orbe.tasks.application.ServicoFoco;
import dev.jnta.orbe.tasks.application.ServicoTarefas;
import dev.jnta.orbe.tasks.application.SessaoHistorico;
import dev.jnta.orbe.tasks.application.port.out.SessaoFocoRepositorio;
import dev.jnta.orbe.tasks.domain.SessaoFoco;
import dev.jnta.orbe.tasks.domain.StatusSessao;
import dev.jnta.orbe.tasks.domain.StatusTarefa;
import dev.jnta.orbe.tasks.domain.Tarefa;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Tag("integration")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class WalkingSkeletonIntegrationTest {

  private static final Instant INICIO = Instant.parse("2026-12-29T12:00:00Z");
  private static final String USUARIO = "teste-integracao";
  private static final String SENHA = UUID.randomUUID().toString();
  private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

  @Container
  static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

  @DynamicPropertySource
  static void propriedades(DynamicPropertyRegistry registro) {
    registro.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registro.add("spring.datasource.username", POSTGRES::getUsername);
    registro.add("spring.datasource.password", POSTGRES::getPassword);
    registro.add("orbe.identity.seed.username", () -> USUARIO);
    registro.add("orbe.identity.seed.password", () -> SENHA);
    registro.add("server.servlet.session.cookie.secure", () -> "false");
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class ConfiguracaoDeTeste {

    @Bean
    @Primary
    RelogioMutavel relogioMutavel() {
      return new RelogioMutavel(INICIO);
    }
  }

  @Autowired MockMvc mockMvc;
  @Autowired ServicoTarefas servicoTarefas;
  @Autowired ServicoFoco servicoFoco;
  @Autowired SessaoFocoRepositorio sessoes;
  @Autowired JdbcTemplate jdbc;
  @Autowired RelogioMutavel relogio;

  @BeforeEach
  void limparEstado() {
    jdbc.execute(
        "TRUNCATE TABLE intervalos_sessao, sessoes_foco, study_sessoes, study_itens, tarefas,"
            + " today_compromissos, capture_itens_criados, capture_confirmacoes, capture_itens,"
            + " capture_capturas RESTART IDENTITY CASCADE");
    relogio.definir(INICIO);
  }

  @Test
  void flywayAplicaMigracoesDeIdentityTasksTodayCaptureEStudy() {
    Integer migracoes =
        jdbc.queryForObject(
            "SELECT count(*) FROM flyway_schema_history WHERE success = true AND version IN ('202612290001', '202612290002', '202612300001', '202612300002', '202612300003')",
            Integer.class);
    assertThat(migracoes).isEqualTo(5);
  }

  @Test
  void rotasDeDadosSemSessaoRetornam401EmProblemDetails() throws Exception {
    mockMvc
        .perform(get("/api/v1/tarefas"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.title").value("Não autenticado"))
        .andExpect(jsonPath("$.detail").value("Autenticação necessária."));
    mockMvc
        .perform(get("/api/v1/foco/ativa"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    mockMvc
        .perform(get("/api/v1/hoje"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    mockMvc
        .perform(get("/api/v1/capturas/rascunho"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    mockMvc
        .perform(get("/api/v1/estudos"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
  }

  @Test
  void loginPorCookieDeSessaoComCsrfProtegeMutacoes() throws Exception {
    MvcResult sessaoAnonima =
        mockMvc
            .perform(get("/api/v1/auth/session"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.autenticado").value(false))
            .andReturn();
    Cookie csrf = Objects.requireNonNull(sessaoAnonima.getResponse().getCookie("XSRF-TOKEN"));

    String credenciais = "{\"username\":\"" + USUARIO + "\",\"password\":\"" + SENHA + "\"}";
    mockMvc
        .perform(
            post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(credenciais))
        .andExpect(status().isForbidden());

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .cookie(csrf)
                .header("X-XSRF-TOKEN", csrf.getValue())
                .content("{\"username\":\"" + USUARIO + "\",\"password\":\"senha-errada\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401));

    MvcResult login =
        mockMvc
            .perform(
                post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .cookie(csrf)
                    .header("X-XSRF-TOKEN", csrf.getValue())
                    .content(credenciais))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.autenticado").value(true))
            .andExpect(jsonPath("$.usuario").value(USUARIO))
            .andReturn();
    MockHttpSession sessao =
        Objects.requireNonNull((MockHttpSession) login.getRequest().getSession(false));

    mockMvc
        .perform(get("/api/v1/tarefas").session(sessao))
        .andExpect(status().isOk())
        .andExpect(content().json("[]"));

    mockMvc
        .perform(
            post("/api/v1/auth/logout")
                .session(sessao)
                .cookie(csrf)
                .header("X-XSRF-TOKEN", csrf.getValue()))
        .andExpect(status().isNoContent());

    assertThat(sessao.isInvalid()).isTrue();
    mockMvc
        .perform(get("/api/v1/tarefas").session(sessao))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401));
  }

  @Test
  void loginBloqueiaCom429AposCincoFalhasNoAdapterHttp() throws Exception {
    MvcResult sessaoAnonima =
        mockMvc.perform(get("/api/v1/auth/session")).andExpect(status().isOk()).andReturn();
    Cookie csrf = Objects.requireNonNull(sessaoAnonima.getResponse().getCookie("XSRF-TOKEN"));
    String corpoInvalido =
        "{\"username\":\"ataque-" + UUID.randomUUID() + "\",\"password\":\"senha-errada\"}";

    for (int tentativa = 0; tentativa < 5; tentativa++) {
      mockMvc
          .perform(
              post("/api/v1/auth/login")
                  .contentType(MediaType.APPLICATION_JSON)
                  .cookie(csrf)
                  .header("X-XSRF-TOKEN", csrf.getValue())
                  .content(corpoInvalido))
          .andExpect(status().isUnauthorized())
          .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .cookie(csrf)
                .header("X-XSRF-TOKEN", csrf.getValue())
                .content(corpoInvalido))
        .andExpect(status().isTooManyRequests())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(429))
        .andExpect(jsonPath("$.title").value("Muitas tentativas"));
  }

  @Test
  void criaListaEPersisteTarefaNoPostgres() {
    Tarefa tarefa = servicoTarefas.criar("  Estudar arquitetura  ");

    assertThat(tarefa.titulo()).isEqualTo("Estudar arquitetura");
    assertThat(tarefa.status()).isEqualTo(StatusTarefa.ABERTA);
    Integer noBanco =
        jdbc.queryForObject(
            "SELECT count(*) FROM tarefas WHERE id = ?", Integer.class, tarefa.id());
    assertThat(noBanco).isEqualTo(1);
    assertThat(servicoTarefas.listar()).containsExactly(tarefa);
    assertThat(servicoTarefas.buscar(tarefa.id())).isEqualTo(tarefa);
  }

  @Test
  void duracaoPersistidaSomaTrabalhoEDescontaPausaConhecida() {
    Tarefa tarefa = servicoTarefas.criar("Preparar release");
    var inicio = servicoFoco.iniciar(tarefa.id());
    relogio.avancar(Duration.ofSeconds(10));
    servicoFoco.pausar(inicio.sessao().id());
    relogio.avancar(Duration.ofSeconds(30));
    servicoFoco.retomar(inicio.sessao().id());
    relogio.avancar(Duration.ofSeconds(20));
    var encerrada = servicoFoco.encerrar(inicio.sessao().id());

    assertThat(encerrada.duracaoTrabalhadaMs()).isEqualTo(30_000);
    assertThat(encerrada.sessao().status()).isEqualTo(StatusSessao.ENCERRADA);
    SessaoFoco persistida = sessoes.buscarPorId(inicio.sessao().id()).orElseThrow();
    assertThat(persistida.duracaoTrabalhada(relogio.instant())).isEqualTo(Duration.ofSeconds(30));
    assertThat(persistida.intervalos()).hasSize(3);
    assertThat(servicoFoco.ativa()).isEmpty();

    List<SessaoHistorico> historico = servicoFoco.historico();
    assertThat(historico).hasSize(1);
    assertThat(historico.getFirst().duracaoTrabalhadaMs()).isEqualTo(30_000);
    assertThat(historico.getFirst().tarefaTitulo()).isEqualTo("Preparar release");
    assertThat(servicoTarefas.buscar(tarefa.id()).status()).isEqualTo(StatusTarefa.ABERTA);
  }

  @Test
  void encerrarPausadaNaoContaPausaPersistida() {
    Tarefa tarefa = servicoTarefas.criar("Revisar código");
    var inicio = servicoFoco.iniciar(tarefa.id());
    relogio.avancar(Duration.ofSeconds(5));
    servicoFoco.pausar(inicio.sessao().id());
    relogio.avancar(Duration.ofSeconds(100));
    var encerrada = servicoFoco.encerrar(inicio.sessao().id());

    assertThat(encerrada.duracaoTrabalhadaMs()).isEqualTo(5_000);
    assertThat(encerrada.sessao().intervalos().getLast().fimEm()).isEqualTo(relogio.instant());
  }

  @Test
  void iniciarEEncerrarSaoIdempotentesEConcluirEPreservaSessao() {
    Tarefa tarefa = servicoTarefas.criar("Escrever testes");
    var primeira = servicoFoco.iniciar(tarefa.id());
    relogio.avancar(Duration.ofSeconds(7));
    var segunda = servicoFoco.iniciar(tarefa.id());

    assertThat(segunda.sessao().id()).isEqualTo(primeira.sessao().id());
    Integer sessoesNoBanco =
        jdbc.queryForObject("SELECT count(*) FROM sessoes_foco", Integer.class);
    assertThat(sessoesNoBanco).isEqualTo(1);

    Tarefa outra = servicoTarefas.criar("Outra tarefa");
    assertThatThrownBy(() -> servicoFoco.iniciar(outra.id()))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));

    assertThatThrownBy(() -> servicoTarefas.concluir(tarefa.id()))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));

    relogio.avancar(Duration.ofSeconds(3));
    var encerrada = servicoFoco.encerrar(primeira.sessao().id());
    var encerradaDeNovo = servicoFoco.encerrar(primeira.sessao().id());

    assertThat(encerrada.duracaoTrabalhadaMs()).isEqualTo(10_000);
    assertThat(encerradaDeNovo.duracaoTrabalhadaMs()).isEqualTo(10_000);
    assertThat(encerradaDeNovo.sessao().versao()).isEqualTo(encerrada.sessao().versao());
    assertThat(servicoTarefas.buscar(tarefa.id()).status()).isEqualTo(StatusTarefa.ABERTA);

    Tarefa concluida = servicoTarefas.concluir(tarefa.id());
    assertThat(concluida.status()).isEqualTo(StatusTarefa.CONCLUIDA);
    assertThat(concluida.versao()).isEqualTo(1);
    assertThat(servicoFoco.historico()).hasSize(1);
    assertThatThrownBy(() -> servicoFoco.iniciar(tarefa.id()))
        .isInstanceOfSatisfying(
            ErroDeDominio.class,
            erro -> assertThat(erro.motivo()).isEqualTo(ErroDeDominio.Motivo.CONFLITO));
  }

  @Test
  void hojeVazioRetornaZeroObservadoESemRegistro() throws Exception {
    SessaoAutenticada sessao = autenticar();

    mockMvc
        .perform(get("/api/v1/hoje").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.dia").value("2026-12-29"))
        .andExpect(jsonPath("$.compromissos").isEmpty())
        .andExpect(jsonPath("$.proximoCompromisso").value(org.hamcrest.Matchers.nullValue()))
        .andExpect(jsonPath("$.proximaTarefa").value(org.hamcrest.Matchers.nullValue()))
        .andExpect(jsonPath("$.descoberta").value(org.hamcrest.Matchers.nullValue()))
        .andExpect(jsonPath("$.indicadores.focoTrabalhadoMs").value(0))
        .andExpect(jsonPath("$.indicadores.tempoReservadoMs").value(0))
        .andExpect(jsonPath("$.indicadores.compromissosSemDuracao").value(0))
        .andExpect(jsonPath("$.indicadores.tarefasConcluidasHoje").value(0));
  }

  @Test
  void compromissosCrudValidacaoEProximoNoAdapterHttp() throws Exception {
    SessaoAutenticada sessao = autenticar();

    MvcResult criado =
        mockMvc
            .perform(
                post("/api/v1/hoje/compromissos")
                    .session(sessao.sessao())
                    .cookie(sessao.csrf())
                    .header("X-XSRF-TOKEN", sessao.csrf().getValue())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"titulo\":\"Consulta de rotina\",\"inicio\":\"14:00\",\"fim\":\"15:30\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.titulo").value("Consulta de rotina"))
            .andExpect(jsonPath("$.dia").value("2026-12-29"))
            .andExpect(jsonPath("$.inicio").value("14:00"))
            .andExpect(jsonPath("$.fim").value("15:30"))
            .andReturn();
    UUID idConsulta =
        UUID.fromString(
            com.jayway.jsonpath.JsonPath.read(criado.getResponse().getContentAsString(), "$.id"));

    mockMvc
        .perform(
            post("/api/v1/hoje/compromissos")
                .session(sessao.sessao())
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Em andamento\",\"inicio\":\"08:30\",\"fim\":\"10:00\"}"))
        .andExpect(status().isCreated());
    mockMvc
        .perform(
            post("/api/v1/hoje/compromissos")
                .session(sessao.sessao())
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Sem fim\",\"inicio\":\"16:00\"}"))
        .andExpect(status().isCreated());
    mockMvc
        .perform(
            post("/api/v1/hoje/compromissos")
                .session(sessao.sessao())
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Passado sem fim\",\"inicio\":\"08:00\"}"))
        .andExpect(status().isCreated());

    mockMvc
        .perform(
            post("/api/v1/hoje/compromissos")
                .session(sessao.sessao())
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"\",\"inicio\":\"25:00\",\"fim\":\"12:00\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    mockMvc
        .perform(
            post("/api/v1/hoje/compromissos")
                .session(sessao.sessao())
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Fim inválido\",\"inicio\":\"14:00\",\"fim\":\"13:00\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value("O fim deve ser posterior ao início."));

    mockMvc
        .perform(
            post("/api/v1/hoje/compromissos")
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Sem sessão\",\"inicio\":\"14:00\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

    mockMvc
        .perform(
            delete("/api/v1/hoje/compromissos/" + idConsulta)
                .session(sessao.sessao())
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue()))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(
            delete("/api/v1/hoje/compromissos/" + idConsulta)
                .session(sessao.sessao())
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue()))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    mockMvc
        .perform(
            delete("/api/v1/hoje/compromissos/nao-e-uuid")
                .session(sessao.sessao())
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue()))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    mockMvc
        .perform(delete("/api/v1/hoje/compromissos/" + idConsulta).session(sessao.sessao()))
        .andExpect(status().isForbidden());

    mockMvc
        .perform(get("/api/v1/hoje").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.compromissos.length()").value(3))
        .andExpect(jsonPath("$.proximoCompromisso.compromisso.titulo").value("Em andamento"))
        .andExpect(jsonPath("$.proximoCompromisso.emAndamento").value(true))
        .andExpect(jsonPath("$.indicadores.tempoReservadoMs").value(90 * 60_000))
        .andExpect(jsonPath("$.indicadores.compromissosSemDuracao").value(2));
  }

  @Test
  void hojeAgregaTarefasIndicadoresEDescobertaComEvidencia() throws Exception {
    relogio.definir(Instant.parse("2026-12-01T12:00:00Z"));
    Tarefa estudar = servicoTarefas.criar("Estudar arquitetura");
    relogio.avancar(Duration.ofSeconds(1));
    servicoTarefas.criar("Outra tarefa aberta");
    relogio.avancar(Duration.ofSeconds(1));
    Tarefa concluirHoje = servicoTarefas.criar("Enviar relatório");

    for (int i = 0; i < 4; i++) {
      focarEm(
          ZonedDateTime.of(2026, 12, 22 + i, 10, 0, 0, 0, FUSO).toInstant(),
          Duration.ofHours(1),
          estudar.id());
    }
    for (int i = 0; i < 4; i++) {
      focarEm(
          ZonedDateTime.of(2026, 12, 15 + i, 10, 0, 0, 0, FUSO).toInstant(),
          Duration.ofMinutes(30),
          estudar.id());
    }
    focarEm(
        ZonedDateTime.of(2026, 12, 29, 10, 0, 0, 0, FUSO).toInstant(),
        Duration.ofMinutes(20),
        estudar.id());
    relogio.definir(Instant.parse("2026-12-29T13:20:00Z"));
    servicoTarefas.concluir(concluirHoje.id());
    relogio.definir(Instant.parse("2026-12-29T13:40:00Z"));

    SessaoAutenticada sessao = autenticar();
    mockMvc
        .perform(
            post("/api/v1/hoje/compromissos")
                .session(sessao.sessao())
                .cookie(sessao.csrf())
                .header("X-XSRF-TOKEN", sessao.csrf().getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Consulta\",\"inicio\":\"14:00\",\"fim\":\"15:30\"}"))
        .andExpect(status().isCreated());

    mockMvc
        .perform(get("/api/v1/hoje").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.dia").value("2026-12-29"))
        .andExpect(jsonPath("$.proximaTarefa.titulo").value("Estudar arquitetura"))
        .andExpect(jsonPath("$.proximoCompromisso.compromisso.titulo").value("Consulta"))
        .andExpect(jsonPath("$.proximoCompromisso.emAndamento").value(false))
        .andExpect(jsonPath("$.indicadores.focoTrabalhadoMs").value(20 * 60_000))
        .andExpect(jsonPath("$.indicadores.tempoReservadoMs").value(90 * 60_000))
        .andExpect(jsonPath("$.indicadores.tarefasConcluidasHoje").value(1))
        .andExpect(jsonPath("$.descoberta.periodoInicio").value("2026-12-22"))
        .andExpect(jsonPath("$.descoberta.periodoFim").value("2026-12-28"))
        .andExpect(jsonPath("$.descoberta.comparacaoInicio").value("2026-12-15"))
        .andExpect(jsonPath("$.descoberta.comparacaoFim").value("2026-12-21"))
        .andExpect(jsonPath("$.descoberta.totalPeriodoMs").value(4 * 60 * 60_000))
        .andExpect(jsonPath("$.descoberta.totalComparacaoMs").value(2 * 60 * 60_000))
        .andExpect(jsonPath("$.descoberta.diasComRegistroPeriodo").value(4))
        .andExpect(jsonPath("$.descoberta.diasComRegistroComparacao").value(4))
        .andExpect(jsonPath("$.descoberta.registros.length()").value(8));
  }

  @Test
  void capturaParcialComEstudoEDuplicataNaoBloqueiaTarefaPronta() throws Exception {
    servicoTarefas.criar("Ligar para o dentista");
    SessaoAutenticada sessao = autenticar();

    MvcResult criada =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"Estudar 40 min de estatística; ligar para o dentista;"
                                + " enviar proposta\",\"chaveIdempotencia\":\"cap-parcial-1\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andExpect(
                jsonPath("$.textoOriginal")
                    .value("Estudar 40 min de estatística; ligar para o dentista; enviar proposta"))
            .andExpect(jsonPath("$.status").value("aberta"))
            .andExpect(jsonPath("$.itens.length()").value(3))
            .andExpect(jsonPath("$.itens[0].tipo").value("estudo"))
            .andExpect(jsonPath("$.itens[0].titulo").value("Estudar estatística"))
            .andExpect(jsonPath("$.itens[0].estimativaMinutos").value(40))
            .andExpect(jsonPath("$.itens[0].status").value("pronto"))
            .andExpect(jsonPath("$.itens[0].motivo").value(""))
            .andExpect(jsonPath("$.itens[1].titulo").value("Ligar para o dentista"))
            .andExpect(jsonPath("$.itens[1].status").value("pendente_duplicata"))
            .andExpect(jsonPath("$.itens[1].motivo").value(containsString("Ligar para o dentista")))
            .andExpect(jsonPath("$.itens[2].tipo").value("tarefa"))
            .andExpect(jsonPath("$.itens[2].titulo").value("Enviar proposta"))
            .andExpect(jsonPath("$.itens[2].status").value("pronto"))
            .andReturn();
    String corpo = criada.getResponse().getContentAsString();
    String capturaId = com.jayway.jsonpath.JsonPath.read(corpo, "$.id");
    String itemEstudoId = com.jayway.jsonpath.JsonPath.read(corpo, "$.itens[0].id");
    String itemProntoId = com.jayway.jsonpath.JsonPath.read(corpo, "$.itens[2].id");

    mockMvc
        .perform(
            autenticada(
                patch("/api/v1/capturas/{id}/itens/{itemId}", capturaId, itemEstudoId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"titulo\":\"Revisar estatística\",\"tipo\":\"estudo\","
                            + "\"estimativaMinutos\":30,"
                            + "\"referenciaUrl\":\"https://exemplo.org/estatistica\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].titulo").value("Revisar estatística"))
        .andExpect(jsonPath("$.itens[0].estimativaMinutos").value(30))
        .andExpect(jsonPath("$.itens[0].referenciaUrl").value("https://exemplo.org/estatistica"))
        .andExpect(jsonPath("$.itens[0].status").value("pronto"));

    mockMvc
        .perform(
            autenticada(
                patch("/api/v1/capturas/{id}/itens/{itemId}", capturaId, itemProntoId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"titulo\":\"\",\"tipo\":\"tarefa\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[2].status").value("invalido"))
        .andExpect(jsonPath("$.itens[2].erros[0].campo").value("titulo"))
        .andExpect(jsonPath("$.itens[2].erros[0].mensagem").value(containsString("título")));

    mockMvc
        .perform(
            autenticada(
                patch("/api/v1/capturas/{id}/itens/{itemId}", capturaId, itemProntoId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"titulo\":\"Enviar proposta\",\"tipo\":\"tarefa\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[2].status").value("pronto"));

    MvcResult confirmacao =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas/{id}/confirmar", capturaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chaveIdempotencia\":\"conf-parcial-1\"}"),
                    sessao))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.capturaId").value(capturaId))
            .andExpect(jsonPath("$.itensCriados.length()").value(2))
            .andExpect(jsonPath("$.itensCriados[0].tipo").value("estudo"))
            .andExpect(jsonPath("$.itensCriados[0].titulo").value("Revisar estatística"))
            .andExpect(jsonPath("$.itensCriados[1].tipo").value("tarefa"))
            .andExpect(jsonPath("$.itensCriados[1].titulo").value("Enviar proposta"))
            .andExpect(jsonPath("$.captura.status").value("aberta"))
            .andExpect(jsonPath("$.captura.itens.length()").value(1))
            .andExpect(jsonPath("$.captura.itens[0].titulo").value("Ligar para o dentista"))
            .andExpect(jsonPath("$.captura.itens[0].status").value("pendente_duplicata"))
            .andReturn();
    String referenciaEstudo =
        com.jayway.jsonpath.JsonPath.read(
            confirmacao.getResponse().getContentAsString(), "$.itensCriados[0].referenciaId");
    String referenciaTarefa =
        com.jayway.jsonpath.JsonPath.read(
            confirmacao.getResponse().getContentAsString(), "$.itensCriados[1].referenciaId");
    assertThat(servicoTarefas.buscar(UUID.fromString(referenciaTarefa)).titulo())
        .isEqualTo("Enviar proposta");
    assertThat(
            jdbc.queryForObject(
                "SELECT titulo FROM study_itens WHERE id = ?",
                String.class,
                UUID.fromString(referenciaEstudo)))
        .isEqualTo("Revisar estatística");
    assertThat(
            jdbc.queryForObject(
                "SELECT estimativa_minutos FROM study_itens WHERE id = ?",
                Integer.class,
                UUID.fromString(referenciaEstudo)))
        .isEqualTo(30);
    assertThat(
            jdbc.queryForObject(
                "SELECT referencia_url FROM study_itens WHERE id = ?",
                String.class,
                UUID.fromString(referenciaEstudo)))
        .isEqualTo("https://exemplo.org/estatistica");
    assertThat(jdbc.queryForObject("SELECT count(*) FROM study_itens", Integer.class)).isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(3);

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-parcial-1\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itensCriados.length()").value(2))
        .andExpect(jsonPath("$.itensCriados[0].referenciaId").value(referenciaEstudo))
        .andExpect(jsonPath("$.itensCriados[1].referenciaId").value(referenciaTarefa))
        .andExpect(jsonPath("$.captura.itens.length()").value(1));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(3);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM study_itens", Integer.class)).isEqualTo(1);

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-parcial-2\"}"),
                sessao))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value("Não há itens prontos para confirmar."));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(3);

    mockMvc
        .perform(get("/api/v1/capturas/rascunho").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.captura.id").value(capturaId))
        .andExpect(jsonPath("$.captura.itens.length()").value(1));
  }

  @Test
  void capturaConfirmaTudoIdempotentementeEMarcaConfirmada() throws Exception {
    SessaoAutenticada sessao = autenticar();
    String corpoCriacao =
        "{\"texto\":\"Ligar para o banco; enviar relatório\","
            + "\"chaveIdempotencia\":\"cap-total-1\"}";

    MvcResult criada =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoCriacao),
                    sessao))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.itens.length()").value(2))
            .andExpect(jsonPath("$.itens[0].status").value("pronto"))
            .andExpect(jsonPath("$.itens[1].status").value("pronto"))
            .andReturn();
    String capturaId =
        com.jayway.jsonpath.JsonPath.read(criada.getResponse().getContentAsString(), "$.id");

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpoCriacao),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(capturaId))
        .andExpect(jsonPath("$.itens.length()").value(2));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_capturas", Integer.class))
        .isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_itens", Integer.class))
        .isEqualTo(2);

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"texto\":\"Outro texto\",\"chaveIdempotencia\":\"cap-total-1\"}"),
                sessao))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"texto\":\"Enviar proposta\",\"chaveIdempotencia\":\"cap-total-2\"}"),
                sessao))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value(containsString("rascunho de captura aberto")));

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-total-1\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itensCriados.length()").value(2))
        .andExpect(jsonPath("$.itensCriados[0].titulo").value("Ligar para o banco"))
        .andExpect(jsonPath("$.itensCriados[1].titulo").value("Enviar relatório"))
        .andExpect(jsonPath("$.captura").value(nullValue()));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(2);
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM capture_capturas WHERE id = ?",
                String.class,
                UUID.fromString(capturaId)))
        .isEqualTo("confirmada");
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM capture_itens_criados WHERE chave_confirmacao = ?",
                Integer.class,
                "conf-total-1"))
        .isEqualTo(2);

    mockMvc
        .perform(get("/api/v1/capturas/rascunho").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.captura").value(nullValue()));

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-total-1\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itensCriados.length()").value(2))
        .andExpect(jsonPath("$.captura").value(nullValue()));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(2);

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-total-2\"}"),
                sessao))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value(containsString("já foi confirmada")));

    mockMvc
        .perform(autenticada(delete("/api/v1/capturas/{id}", capturaId), sessao))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value(containsString("rascunhos abertos")));

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpoCriacao),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(capturaId))
        .andExpect(jsonPath("$.status").value("confirmada"))
        .andExpect(jsonPath("$.itens.length()").value(0));
  }

  @Test
  void capturaUmRascunhoAbertoIdempotenciaEDescarteSemGravar() throws Exception {
    SessaoAutenticada sessao = autenticar();

    mockMvc
        .perform(get("/api/v1/capturas/rascunho").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.captura").value(nullValue()));

    MvcResult criada =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"Enviar proposta\"," + "\"chaveIdempotencia\":\"cap-a\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andReturn();
    String corpo = criada.getResponse().getContentAsString();
    String capturaId = com.jayway.jsonpath.JsonPath.read(corpo, "$.id");
    String itemId = com.jayway.jsonpath.JsonPath.read(corpo, "$.itens[0].id");

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"texto\":\"Enviar proposta\",\"chaveIdempotencia\":\"cap-a\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(capturaId));

    mockMvc
        .perform(
            autenticada(delete("/api/v1/capturas/{id}/itens/{itemId}", capturaId, itemId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens.length()").value(0));
    mockMvc
        .perform(get("/api/v1/capturas/rascunho").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.captura.textoOriginal").value("Enviar proposta"))
        .andExpect(jsonPath("$.captura.itens.length()").value(0));

    mockMvc
        .perform(autenticada(delete("/api/v1/capturas/{id}", capturaId), sessao))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/v1/capturas/rascunho").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.captura").value(nullValue()));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_capturas", Integer.class))
        .isZero();
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isZero();
    mockMvc
        .perform(autenticada(delete("/api/v1/capturas/{id}", capturaId), sessao))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"texto\":\"Enviar proposta\",\"chaveIdempotencia\":\"cap-b\"}"),
                sessao))
        .andExpect(status().isCreated());
  }

  @Test
  void capturaAmbiguidadeEDuplicataPodemSerResolvidasExplicitamente() throws Exception {
    servicoTarefas.criar("Enviar proposta");
    SessaoAutenticada sessao = autenticar();

    MvcResult criada =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"Talvez ligar para o contador; enviar proposta\","
                                + "\"chaveIdempotencia\":\"cap-resolver\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.itens[0].origemAmbigua").value(true))
            .andExpect(jsonPath("$.itens[0].status").value("pendente_revisao"))
            .andExpect(jsonPath("$.itens[1].status").value("pendente_duplicata"))
            .andReturn();
    String corpo = criada.getResponse().getContentAsString();
    String capturaId = com.jayway.jsonpath.JsonPath.read(corpo, "$.id");
    String itemAmbiguoId = com.jayway.jsonpath.JsonPath.read(corpo, "$.itens[0].id");
    String itemDuplicadoId = com.jayway.jsonpath.JsonPath.read(corpo, "$.itens[1].id");

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-resolver-0\"}"),
                sessao))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("Não há itens prontos para confirmar."));

    mockMvc
        .perform(
            autenticada(
                post(
                    "/api/v1/capturas/{id}/itens/{itemId}/confirmar-interpretacao",
                    capturaId,
                    itemAmbiguoId),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].ambiguidadeResolvida").value(true))
        .andExpect(jsonPath("$.itens[0].status").value("pronto"))
        .andExpect(jsonPath("$.itens[1].status").value("pendente_duplicata"));

    mockMvc
        .perform(
            autenticada(
                post(
                    "/api/v1/capturas/{id}/itens/{itemId}/manter-como-novo",
                    capturaId,
                    itemDuplicadoId),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[1].forcarNovo").value(true))
        .andExpect(jsonPath("$.itens[1].status").value("pronto"));

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-resolver-1\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itensCriados.length()").value(2))
        .andExpect(jsonPath("$.captura").value(nullValue()));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(3);
  }

  @Test
  void capturaEstudoValidaCamposConfirmaCriandoItemETarefaEDuplicataContraEstudo()
      throws Exception {
    SessaoAutenticada sessao = autenticar();
    MvcResult criada =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"Estudar 2 h de química\","
                                + "\"chaveIdempotencia\":\"cap-estudo\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.itens[0].tipo").value("estudo"))
            .andExpect(jsonPath("$.itens[0].titulo").value("Estudar química"))
            .andExpect(jsonPath("$.itens[0].estimativaMinutos").value(120))
            .andExpect(jsonPath("$.itens[0].status").value("pronto"))
            .andReturn();
    String corpo = criada.getResponse().getContentAsString();
    String capturaId = com.jayway.jsonpath.JsonPath.read(corpo, "$.id");
    String itemId = com.jayway.jsonpath.JsonPath.read(corpo, "$.itens[0].id");

    mockMvc
        .perform(
            autenticada(
                patch("/api/v1/capturas/{id}/itens/{itemId}", capturaId, itemId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"titulo\":\"Estudar química\",\"tipo\":\"estudo\","
                            + "\"estimativaMinutos\":0}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].status").value("invalido"))
        .andExpect(jsonPath("$.itens[0].erros[0].campo").value("estimativaMinutos"));

    mockMvc
        .perform(
            autenticada(
                patch("/api/v1/capturas/{id}/itens/{itemId}", capturaId, itemId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"titulo\":\"Estudar química\",\"tipo\":\"estudo\","
                            + "\"estimativaMinutos\":40,"
                            + "\"referenciaUrl\":\"ftp://exemplo.org\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].status").value("invalido"))
        .andExpect(jsonPath("$.itens[0].erros[0].campo").value("referenciaUrl"));

    mockMvc
        .perform(
            autenticada(
                patch("/api/v1/capturas/{id}/itens/{itemId}", capturaId, itemId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"titulo\":\"Estudar química\",\"tipo\":\"estudo\","
                            + "\"estimativaMinutos\":40,"
                            + "\"referenciaUrl\":\"https://exemplo.org/quimica\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].status").value("pronto"));

    MvcResult confirmacao =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas/{id}/confirmar", capturaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chaveIdempotencia\":\"conf-estudo\"}"),
                    sessao))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.itensCriados.length()").value(1))
            .andExpect(jsonPath("$.itensCriados[0].tipo").value("estudo"))
            .andExpect(jsonPath("$.itensCriados[0].titulo").value("Estudar química"))
            .andExpect(jsonPath("$.captura").value(nullValue()))
            .andReturn();
    String estudoId =
        com.jayway.jsonpath.JsonPath.read(
            confirmacao.getResponse().getContentAsString(), "$.itensCriados[0].referenciaId");
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM study_itens", Integer.class)).isEqualTo(1);
    assertThat(
            jdbc.queryForObject(
                "SELECT t.titulo FROM tarefas t"
                    + " JOIN study_itens s ON s.tarefa_id = t.id WHERE s.id = ?",
                String.class,
                UUID.fromString(estudoId)))
        .isEqualTo("Estudar química");
    assertThat(
            jdbc.queryForObject(
                "SELECT estimativa_minutos FROM study_itens WHERE id = ?",
                Integer.class,
                UUID.fromString(estudoId)))
        .isEqualTo(40);
    assertThat(
            jdbc.queryForObject(
                "SELECT referencia_url FROM study_itens WHERE id = ?",
                String.class,
                UUID.fromString(estudoId)))
        .isEqualTo("https://exemplo.org/quimica");

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-estudo\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itensCriados.length()").value(1))
        .andExpect(jsonPath("$.itensCriados[0].referenciaId").value(estudoId));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM study_itens", Integer.class)).isEqualTo(1);

    MvcResult duplicada =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"Estudar química; ligar para o dentista\","
                                + "\"chaveIdempotencia\":\"cap-estudo-dup\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.itens.length()").value(2))
            .andExpect(jsonPath("$.itens[0].tipo").value("estudo"))
            .andExpect(jsonPath("$.itens[0].status").value("pendente_duplicata"))
            .andExpect(
                jsonPath("$.itens[0].motivo")
                    .value(containsString("Já existe um estudo com este título")))
            .andExpect(jsonPath("$.itens[1].tipo").value("tarefa"))
            .andExpect(jsonPath("$.itens[1].status").value("pronto"))
            .andReturn();
    String capturaDuplicadaId =
        com.jayway.jsonpath.JsonPath.read(duplicada.getResponse().getContentAsString(), "$.id");
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaDuplicadaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-estudo-dup\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itensCriados.length()").value(1))
        .andExpect(jsonPath("$.itensCriados[0].tipo").value("tarefa"))
        .andExpect(jsonPath("$.captura.itens.length()").value(1))
        .andExpect(jsonPath("$.captura.itens[0].status").value("pendente_duplicata"));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM study_itens", Integer.class)).isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(2);
  }

  @Test
  void capturaSemItensECorpoInvalidoNaoCriamRascunhoECSRFProtegeMutacoes() throws Exception {
    SessaoAutenticada sessao = autenticar();

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"texto\":\"123 456\",\"chaveIdempotencia\":\"cap-vazio\"}"),
                sessao))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value(containsString("Não encontramos itens")));
    mockMvc
        .perform(get("/api/v1/capturas/rascunho").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.captura").value(nullValue()));

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"texto\":\"   \",\"chaveIdempotencia\":\"cap-invalida\"}"),
                sessao))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.erros").isArray());
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"texto\":\"Enviar proposta\"}"),
                sessao))
        .andExpect(status().isBadRequest());

    mockMvc
        .perform(
            post("/api/v1/capturas")
                .session(sessao.sessao())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"texto\":\"Enviar proposta\",\"chaveIdempotencia\":\"cap-sem-csrf\"}"))
        .andExpect(status().isForbidden());
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_capturas", Integer.class))
        .isZero();
  }

  @Test
  void capturaReconhecePalavrasChaveAcentuadasEmMaiuscula() throws Exception {
    SessaoAutenticada sessao = autenticar();

    MvcResult criada =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"ESTATÍSTICA básica; NÃO SEI se ligar para o banco\","
                                + "\"chaveIdempotencia\":\"cap-maiusculas\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.itens.length()").value(2))
            .andExpect(jsonPath("$.itens[0].tipo").value("estudo"))
            .andExpect(jsonPath("$.itens[0].titulo").value("ESTATÍSTICA básica"))
            .andExpect(jsonPath("$.itens[0].status").value("pronto"))
            .andExpect(jsonPath("$.itens[1].tipo").value("tarefa"))
            .andExpect(jsonPath("$.itens[1].origemAmbigua").value(true))
            .andExpect(jsonPath("$.itens[1].status").value("pendente_revisao"))
            .andReturn();
    String capturaId =
        com.jayway.jsonpath.JsonPath.read(criada.getResponse().getContentAsString(), "$.id");

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/capturas/{id}/confirmar", capturaId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chaveIdempotencia\":\"conf-maiusculas\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itensCriados.length()").value(1))
        .andExpect(jsonPath("$.itensCriados[0].tipo").value("estudo"))
        .andExpect(jsonPath("$.itensCriados[0].titulo").value("ESTATÍSTICA básica"))
        .andExpect(jsonPath("$.captura.status").value("aberta"))
        .andExpect(jsonPath("$.captura.itens.length()").value(1))
        .andExpect(jsonPath("$.captura.itens[0].status").value("pendente_revisao"));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM study_itens", Integer.class)).isEqualTo(1);
  }

  @Test
  void capturaCriacaoEConfirmacaoConcorrentesSaoIdempotentesESem500() throws Exception {
    List<SessaoAutenticada> sessoes =
        List.of(autenticar(), autenticar(), autenticar(), autenticar());

    List<MvcResult> criacoesMesmaChave =
        executarConcorrente(
            sessoes,
            (indice, sessao) ->
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"Enviar proposta\","
                                + "\"chaveIdempotencia\":\"cap-concorrente\"}"),
                    sessao));
    assertThat(
            criacoesMesmaChave.stream()
                .map(resultado -> resultado.getResponse().getStatus())
                .sorted()
                .toList())
        .containsExactly(200, 200, 200, 201);
    Set<String> idsCriados =
        criacoesMesmaChave.stream()
            .map(resultado -> (String) com.jayway.jsonpath.JsonPath.read(corpo(resultado), "$.id"))
            .collect(Collectors.toSet());
    assertThat(idsCriados).hasSize(1);
    String capturaId = idsCriados.iterator().next();
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_capturas", Integer.class))
        .isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_itens", Integer.class))
        .isEqualTo(1);

    List<MvcResult> confirmacoesMesmaChave =
        executarConcorrente(
            sessoes,
            (indice, sessao) ->
                autenticada(
                    post("/api/v1/capturas/{id}/confirmar", capturaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chaveIdempotencia\":\"conf-concorrente\"}"),
                    sessao));
    assertThat(
            confirmacoesMesmaChave.stream()
                .map(resultado -> resultado.getResponse().getStatus())
                .sorted()
                .toList())
        .containsExactly(200, 200, 200, 200);
    Set<String> referenciasCriadas =
        confirmacoesMesmaChave.stream()
            .map(resultado ->
                (String)
                    com.jayway.jsonpath.JsonPath.read(
                        corpo(resultado), "$.itensCriados[0].referenciaId"))
            .collect(Collectors.toSet());
    assertThat(referenciasCriadas).hasSize(1);
    for (MvcResult resultado : confirmacoesMesmaChave) {
      assertThat(
              (List<?>)
                  com.jayway.jsonpath.JsonPath.read(
                      resultado.getResponse().getContentAsString(), "$.itensCriados"))
          .hasSize(1);
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_confirmacoes", Integer.class))
        .isEqualTo(1);
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM capture_capturas WHERE id = ?",
                String.class,
                UUID.fromString(capturaId)))
        .isEqualTo("confirmada");

    MvcResult segundoRascunho =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"Ligar para o banco\","
                                + "\"chaveIdempotencia\":\"cap-concorrente-2\"}"),
                    sessoes.getFirst()))
            .andExpect(status().isCreated())
            .andReturn();
    String segundaCapturaId =
        com.jayway.jsonpath.JsonPath.read(
            segundoRascunho.getResponse().getContentAsString(), "$.id");

    List<MvcResult> confirmacoesChavesDistintas =
        executarConcorrente(
            sessoes,
            (indice, sessao) ->
                autenticada(
                    post("/api/v1/capturas/{id}/confirmar", segundaCapturaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chaveIdempotencia\":\"conf-distinta-" + indice + "\"}"),
                    sessao));
    assertThat(
            confirmacoesChavesDistintas.stream()
                .map(resultado -> resultado.getResponse().getStatus())
                .sorted()
                .toList())
        .containsExactly(200, 409, 409, 409);
    for (MvcResult resultado : confirmacoesChavesDistintas) {
      if (resultado.getResponse().getStatus() == 409) {
        assertThat(resultado.getResponse().getContentType())
            .startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(
                (Integer)
                    com.jayway.jsonpath.JsonPath.read(
                        resultado.getResponse().getContentAsString(), "$.status"))
            .isEqualTo(409);
      }
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(2);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_confirmacoes", Integer.class))
        .isEqualTo(2);

    List<MvcResult> criacoesChavesDistintas =
        executarConcorrente(
            sessoes,
            (indice, sessao) ->
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"Enviar relatório\","
                                + "\"chaveIdempotencia\":\"cap-rascunho-"
                                + indice
                                + "\"}"),
                    sessao));
    assertThat(
            criacoesChavesDistintas.stream()
                .map(resultado -> resultado.getResponse().getStatus())
                .sorted()
                .toList())
        .containsExactly(201, 409, 409, 409);
    for (MvcResult resultado : criacoesChavesDistintas) {
      if (resultado.getResponse().getStatus() == 409) {
        assertThat(resultado.getResponse().getContentType())
            .startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(
                (Integer)
                    com.jayway.jsonpath.JsonPath.read(
                        resultado.getResponse().getContentAsString(), "$.status"))
            .isEqualTo(409);
      }
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_capturas", Integer.class))
        .isEqualTo(3);
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM capture_capturas WHERE status = 'aberta'", Integer.class))
        .isEqualTo(1);
  }

  @Test
  void estudosCriamListamReordenamValidamRemovemERestauram() throws Exception {
    SessaoAutenticada sessao = autenticar();
    MvcResult criado1 =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/estudos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"titulo\":\"Estatística\",\"estimativaMinutos\":40,"
                                + "\"referenciaUrl\":\"https://exemplo.org/estatistica\","
                                + "\"proximaRevisao\":\"2027-01-05\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.titulo").value("Estatística"))
            .andExpect(jsonPath("$.estimativaMinutos").value(40))
            .andExpect(jsonPath("$.referenciaUrl").value("https://exemplo.org/estatistica"))
            .andExpect(jsonPath("$.posicao").value(0))
            .andExpect(jsonPath("$.status").value("na_fila"))
            .andExpect(jsonPath("$.proximaRevisao").value("2027-01-05"))
            .andExpect(jsonPath("$.totalSessoes").value(0))
            .andExpect(jsonPath("$.totalDuracaoMs").value(0))
            .andExpect(jsonPath("$.sessoes").isEmpty())
            .andReturn();
    MvcResult criado2 =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/estudos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Arquitetura\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.estimativaMinutos").value(nullValue()))
            .andExpect(jsonPath("$.referenciaUrl").value(nullValue()))
            .andExpect(jsonPath("$.proximaRevisao").value(nullValue()))
            .andExpect(jsonPath("$.posicao").value(1))
            .andReturn();
    MvcResult criado3 =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/estudos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Inglês\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.posicao").value(2))
            .andReturn();
    String corpo1 = criado1.getResponse().getContentAsString();
    String id1 = com.jayway.jsonpath.JsonPath.read(corpo1, "$.id");
    String tarefaId1 = com.jayway.jsonpath.JsonPath.read(corpo1, "$.tarefaId");
    String id2 =
        com.jayway.jsonpath.JsonPath.read(criado2.getResponse().getContentAsString(), "$.id");
    String id3 =
        com.jayway.jsonpath.JsonPath.read(criado3.getResponse().getContentAsString(), "$.id");

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"titulo\":\"Estudo inválido\",\"estimativaMinutos\":0}"),
                sessao))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(400));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"titulo\":\"Estudo inválido\","
                            + "\"referenciaUrl\":\"ftp://exemplo.org\"}"),
                sessao))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value(containsString("URL http(s)")));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"titulo\":\"   \"}"),
                sessao))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM study_itens", Integer.class)).isEqualTo(3);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(3);

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/mover", id3)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"direcao\":\"cima\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].titulo").value("Estatística"))
        .andExpect(jsonPath("$.itens[1].titulo").value("Inglês"))
        .andExpect(jsonPath("$.itens[1].posicao").value(1))
        .andExpect(jsonPath("$.itens[2].titulo").value("Arquitetura"))
        .andExpect(jsonPath("$.itens[2].posicao").value(2));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/mover", id1)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"direcao\":\"cima\"}"),
                sessao))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value("O item já está no início da fila."));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/mover", id2)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"direcao\":\"baixo\"}"),
                sessao))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("O item já está no fim da fila."));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/mover", id1)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"direcao\":\"lado\"}"),
                sessao))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

    mockMvc
        .perform(autenticada(delete("/api/v1/estudos/{id}", id3), sessao))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/v1/estudos/{id}", id3).session(sessao.sessao()))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    mockMvc
        .perform(get("/api/v1/estudos").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens.length()").value(2))
        .andExpect(jsonPath("$.resumo.totalSessoes").value(0))
        .andExpect(jsonPath("$.resumo.totalDuracaoMs").value(0));
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/restaurar", id3), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id3))
        .andExpect(jsonPath("$.titulo").value("Inglês"))
        .andExpect(jsonPath("$.posicao").value(1));
    mockMvc
        .perform(get("/api/v1/estudos/{id}", id1).session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id1))
        .andExpect(jsonPath("$.tarefaId").value(tarefaId1));
    mockMvc
        .perform(get("/api/v1/estudos/{id}", UUID.randomUUID()).session(sessao.sessao()))
        .andExpect(status().isNotFound());
    assertThat(jdbc.queryForObject("SELECT count(*) FROM study_itens", Integer.class)).isEqualTo(3);
  }

  @Test
  void estudoSessoesPausamRetomamEncerramIdempotenteESomamVinteMaisVinte() throws Exception {
    SessaoAutenticada sessao = autenticar();
    MvcResult criado =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/estudos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Estatística\",\"estimativaMinutos\":40}"),
                    sessao))
            .andExpect(status().isCreated())
            .andReturn();
    String corpoCriado = criado.getResponse().getContentAsString();
    String itemId = com.jayway.jsonpath.JsonPath.read(corpoCriado, "$.id");
    String tarefaId = com.jayway.jsonpath.JsonPath.read(corpoCriado, "$.tarefaId");

    MvcResult inicio =
        mockMvc
            .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemId), sessao))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.itemId").value(itemId))
            .andExpect(jsonPath("$.itemTitulo").value("Estatística"))
            .andExpect(jsonPath("$.statusSessao").value("ativa"))
            .andExpect(jsonPath("$.duracaoTrabalhadaMs").value(0))
            .andReturn();
    String focoId =
        com.jayway.jsonpath.JsonPath.read(
            inicio.getResponse().getContentAsString(), "$.sessaoFocoId");
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sessaoFocoId").value(focoId));
    assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes_foco", Integer.class))
        .isEqualTo(1);
    mockMvc
        .perform(get("/api/v1/estudos").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].status").value("em_foco"));

    relogio.avancar(Duration.ofMinutes(5));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/pausar", itemId, focoId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusSessao").value("pausada"))
        .andExpect(jsonPath("$.duracaoTrabalhadaMs").value(5 * 60_000));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/pausar", itemId, focoId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusSessao").value("pausada"))
        .andExpect(jsonPath("$.duracaoTrabalhadaMs").value(5 * 60_000));
    relogio.avancar(Duration.ofMinutes(5));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/retomar", itemId, focoId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusSessao").value("ativa"))
        .andExpect(jsonPath("$.duracaoTrabalhadaMs").value(5 * 60_000));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/retomar", itemId, focoId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusSessao").value("ativa"))
        .andExpect(jsonPath("$.duracaoTrabalhadaMs").value(5 * 60_000));
    relogio.avancar(Duration.ofMinutes(15));

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/encerrar", itemId, focoId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"decisaoConclusao\":\"nao_informar\","
                            + "\"dificuldade\":\"tranquila\","
                            + "\"proximaRevisao\":\"2027-01-05\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.item.status").value("na_fila"))
        .andExpect(jsonPath("$.item.totalSessoes").value(1))
        .andExpect(jsonPath("$.item.totalDuracaoMs").value(20 * 60_000))
        .andExpect(jsonPath("$.item.proximaRevisao").value("2027-01-05"))
        .andExpect(jsonPath("$.item.sessoes[0].sessaoFocoId").value(focoId))
        .andExpect(jsonPath("$.item.sessoes[0].duracaoTrabalhadaMs").value(20 * 60_000))
        .andExpect(jsonPath("$.item.sessoes[0].decisaoConclusao").value("nao_informar"))
        .andExpect(jsonPath("$.item.sessoes[0].dificuldade").value("tranquila"))
        .andExpect(jsonPath("$.sessao.sessaoFocoId").value(focoId))
        .andExpect(jsonPath("$.sessao.duracaoTrabalhadaMs").value(20 * 60_000));
    mockMvc
        .perform(get("/api/v1/foco/ativa").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ativa").value(false));
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM tarefas WHERE id = ?", String.class, UUID.fromString(tarefaId)))
        .isEqualTo("aberta");

    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/encerrar", itemId, focoId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.item.totalSessoes").value(1))
        .andExpect(jsonPath("$.item.totalDuracaoMs").value(20 * 60_000))
        .andExpect(jsonPath("$.sessao.duracaoTrabalhadaMs").value(20 * 60_000));

    MvcResult segundoInicio =
        mockMvc
            .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemId), sessao))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.statusSessao").value("ativa"))
            .andReturn();
    String foco2 =
        com.jayway.jsonpath.JsonPath.read(
            segundoInicio.getResponse().getContentAsString(), "$.sessaoFocoId");
    assertThat(foco2).isNotEqualTo(focoId);
    relogio.avancar(Duration.ofMinutes(20));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/encerrar", itemId, foco2)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.item.status").value("na_fila"))
        .andExpect(jsonPath("$.item.totalSessoes").value(2))
        .andExpect(jsonPath("$.item.totalDuracaoMs").value(40 * 60_000))
        .andExpect(jsonPath("$.item.proximaRevisao").value("2027-01-05"))
        .andExpect(jsonPath("$.sessao.decisaoConclusao").value("nao_informar"))
        .andExpect(jsonPath("$.sessao.dificuldade").value(nullValue()));

    mockMvc
        .perform(get("/api/v1/estudos").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.resumo.totalSessoes").value(2))
        .andExpect(jsonPath("$.resumo.totalDuracaoMs").value(40 * 60_000))
        .andExpect(jsonPath("$.itens[0].totalSessoes").value(2))
        .andExpect(jsonPath("$.itens[0].totalDuracaoMs").value(40 * 60_000))
        .andExpect(jsonPath("$.itens[0].sessoes.length()").value(2))
        .andExpect(jsonPath("$.itens[0].sessoes[0].duracaoTrabalhadaMs").value(20 * 60_000))
        .andExpect(jsonPath("$.itens[0].sessoes[1].duracaoTrabalhadaMs").value(20 * 60_000));

    MvcResult terceiroInicio =
        mockMvc
            .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemId), sessao))
            .andExpect(status().isOk())
            .andReturn();
    String foco3 =
        com.jayway.jsonpath.JsonPath.read(
            terceiroInicio.getResponse().getContentAsString(), "$.sessaoFocoId");
    relogio.avancar(Duration.ofSeconds(30));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/encerrar", itemId, foco3)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"),
                sessao))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value(containsString("pelo menos 1 minuto")));
    mockMvc
        .perform(get("/api/v1/foco/ativa").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ativa").value(true));
    mockMvc
        .perform(get("/api/v1/estudos").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].totalSessoes").value(2));
    servicoFoco.encerrar(UUID.fromString(foco3));
  }

  @Test
  void estudoConflitoFocoConclusaoReaberturaERemocaoComSessao() throws Exception {
    SessaoAutenticada sessao = autenticar();
    String itemA =
        com.jayway.jsonpath.JsonPath.read(
            mockMvc
                .perform(
                    autenticada(
                        post("/api/v1/estudos")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"Item A\"}"),
                        sessao))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            "$.id");
    String itemB =
        com.jayway.jsonpath.JsonPath.read(
            mockMvc
                .perform(
                    autenticada(
                        post("/api/v1/estudos")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\":\"Item B\"}"),
                        sessao))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            "$.id");
    Tarefa comum = servicoTarefas.criar("Tarefa comum");
    MvcResult focoComum =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/foco/iniciar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tarefaId\":\"" + comum.id() + "\"}"),
                    sessao))
            .andExpect(status().isOk())
            .andReturn();
    String focoComumId =
        com.jayway.jsonpath.JsonPath.read(focoComum.getResponse().getContentAsString(), "$.id");

    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemA), sessao))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value(containsString("Já existe um foco em andamento")));
    assertThat(servicoFoco.ativa().orElseThrow().sessao().id())
        .isEqualTo(UUID.fromString(focoComumId));
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM tarefas WHERE id = ?", String.class, comum.id()))
        .isEqualTo("aberta");

    mockMvc
        .perform(autenticada(post("/api/v1/foco/{id}/encerrar", focoComumId), sessao))
        .andExpect(status().isOk());
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM tarefas WHERE id = ?", String.class, comum.id()))
        .isEqualTo("aberta");
    MvcResult inicioA =
        mockMvc
            .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemA), sessao))
            .andExpect(status().isOk())
            .andReturn();
    String focoA =
        com.jayway.jsonpath.JsonPath.read(
            inicioA.getResponse().getContentAsString(), "$.sessaoFocoId");
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemB), sessao))
        .andExpect(status().isConflict())
        .andExpect(
            jsonPath("$.detail")
                .value(containsString("sessão de estudo em andamento para “Item A”")));
    mockMvc
        .perform(autenticada(delete("/api/v1/estudos/{id}", itemA), sessao))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value(containsString("Encerre a sessão de estudo")));

    relogio.avancar(Duration.ofMinutes(20));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/encerrar", itemA, focoA)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"decisaoConclusao\":\"concluir\",\"dificuldade\":\"dificil\"}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.item.status").value("concluido"))
        .andExpect(jsonPath("$.item.totalSessoes").value(1))
        .andExpect(jsonPath("$.sessao.dificuldade").value("dificil"));
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemA), sessao))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value(containsString("item concluído")));
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM tarefas WHERE id ="
                    + " (SELECT tarefa_id FROM study_itens WHERE id = ?)",
                String.class,
                UUID.fromString(itemA)))
        .isEqualTo("concluida");

    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/reabrir", itemA), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("na_fila"));
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM tarefas WHERE id ="
                    + " (SELECT tarefa_id FROM study_itens WHERE id = ?)",
                String.class,
                UUID.fromString(itemA)))
        .isEqualTo("aberta");
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/concluir", itemA), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("concluido"));
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/reabrir", itemA), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("na_fila"));

    MvcResult inicioB =
        mockMvc
            .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemB), sessao))
            .andExpect(status().isOk())
            .andReturn();
    String focoB =
        com.jayway.jsonpath.JsonPath.read(
            inicioB.getResponse().getContentAsString(), "$.sessaoFocoId");
    relogio.avancar(Duration.ofMinutes(20));
    mockMvc
        .perform(
            autenticada(
                post("/api/v1/estudos/{id}/sessao/{focoId}/encerrar", itemB, focoB)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"),
                sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.item.status").value("na_fila"));
    mockMvc
        .perform(autenticada(delete("/api/v1/estudos/{id}", itemB), sessao))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/v1/estudos").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens.length()").value(1))
        .andExpect(jsonPath("$.resumo.totalSessoes").value(1))
        .andExpect(jsonPath("$.resumo.totalDuracaoMs").value(20 * 60_000));
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM study_sessoes WHERE item_id = ?",
                Integer.class,
                UUID.fromString(itemB)))
        .isZero();
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/restaurar", itemB), sessao))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value(containsString("não podem ser restaurados")));
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM tarefas WHERE titulo = 'Item B'", Integer.class))
        .isEqualTo(1);
  }

  @Test
  void estudoReconciliaTarefaConcluidaEmTasksEReabreParaNovaSessao() throws Exception {
    SessaoAutenticada sessao = autenticar();
    MvcResult criado =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/estudos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Tarefa compartilhada\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andReturn();
    String corpo = criado.getResponse().getContentAsString();
    String itemId = com.jayway.jsonpath.JsonPath.read(corpo, "$.id");
    String tarefaId = com.jayway.jsonpath.JsonPath.read(corpo, "$.tarefaId");

    mockMvc
        .perform(autenticada(post("/api/v1/tarefas/{id}/concluir", tarefaId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("concluida"));
    mockMvc
        .perform(get("/api/v1/estudos/{id}", itemId).session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("concluido"));
    mockMvc
        .perform(get("/api/v1/estudos").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].status").value("concluido"));
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemId), sessao))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value(containsString("concluída")));

    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM study_itens WHERE id = ?",
                String.class,
                UUID.fromString(itemId)))
        .isEqualTo("na_fila");
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/reabrir", itemId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("na_fila"));
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM tarefas WHERE id = ?", String.class, UUID.fromString(tarefaId)))
        .isEqualTo("aberta");
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/sessao/iniciar", itemId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statusSessao").value("ativa"));
  }

  @Test
  void estudoIgnoraSessaoCurtaEncerradaPorTasksEContaSessaoValida() throws Exception {
    SessaoAutenticada sessao = autenticar();
    MvcResult criado =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/estudos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Sessões por Tasks\"}"),
                    sessao))
            .andExpect(status().isCreated())
            .andReturn();
    String corpo = criado.getResponse().getContentAsString();
    String itemId = com.jayway.jsonpath.JsonPath.read(corpo, "$.id");
    String tarefaId = com.jayway.jsonpath.JsonPath.read(corpo, "$.tarefaId");

    MvcResult focoCurto =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/foco/iniciar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tarefaId\":\"" + tarefaId + "\"}"),
                    sessao))
            .andExpect(status().isOk())
            .andReturn();
    String focoCurtoId =
        com.jayway.jsonpath.JsonPath.read(focoCurto.getResponse().getContentAsString(), "$.id");
    relogio.avancar(Duration.ofMillis(412));
    mockMvc
        .perform(autenticada(post("/api/v1/foco/{id}/encerrar", focoCurtoId), sessao))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/v1/estudos/{id}", itemId).session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalSessoes").value(0))
        .andExpect(jsonPath("$.totalDuracaoMs").value(0))
        .andExpect(jsonPath("$.sessoes").isEmpty());
    mockMvc
        .perform(get("/api/v1/estudos").session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.resumo.totalSessoes").value(0))
        .andExpect(jsonPath("$.resumo.totalDuracaoMs").value(0));

    mockMvc
        .perform(autenticada(delete("/api/v1/estudos/{id}", itemId), sessao))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/restaurar", itemId), sessao))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalSessoes").value(0));

    MvcResult focoLongo =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/foco/iniciar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tarefaId\":\"" + tarefaId + "\"}"),
                    sessao))
            .andExpect(status().isOk())
            .andReturn();
    String focoLongoId =
        com.jayway.jsonpath.JsonPath.read(focoLongo.getResponse().getContentAsString(), "$.id");
    relogio.avancar(Duration.ofMinutes(20));
    mockMvc
        .perform(autenticada(post("/api/v1/foco/{id}/encerrar", focoLongoId), sessao))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/v1/estudos/{id}", itemId).session(sessao.sessao()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("na_fila"))
        .andExpect(jsonPath("$.totalSessoes").value(1))
        .andExpect(jsonPath("$.totalDuracaoMs").value(20 * 60_000))
        .andExpect(jsonPath("$.sessoes.length()").value(1))
        .andExpect(jsonPath("$.sessoes[0].duracaoTrabalhadaMs").value(20 * 60_000))
        .andExpect(jsonPath("$.sessoes[0].decisaoConclusao").value("nao_informar"))
        .andExpect(jsonPath("$.sessoes[0].dificuldade").value(nullValue()));

    mockMvc
        .perform(autenticada(delete("/api/v1/estudos/{id}", itemId), sessao))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(autenticada(post("/api/v1/estudos/{id}/restaurar", itemId), sessao))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value(containsString("não podem ser restaurados")));
  }

  @Test
  void capturaEstudoETarefaConfirmadasConcorrentementeSaoIdempotentes() throws Exception {
    List<SessaoAutenticada> sessoes =
        List.of(autenticar(), autenticar(), autenticar(), autenticar());
    MvcResult criada =
        mockMvc
            .perform(
                autenticada(
                    post("/api/v1/capturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"texto\":\"Estudar 40 min de estatística; enviar proposta\","
                                + "\"chaveIdempotencia\":\"cap-conc-mix\"}"),
                    sessoes.getFirst()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.itens.length()").value(2))
            .andExpect(jsonPath("$.itens[0].tipo").value("estudo"))
            .andExpect(jsonPath("$.itens[0].status").value("pronto"))
            .andExpect(jsonPath("$.itens[1].tipo").value("tarefa"))
            .andExpect(jsonPath("$.itens[1].status").value("pronto"))
            .andReturn();
    String capturaId =
        com.jayway.jsonpath.JsonPath.read(criada.getResponse().getContentAsString(), "$.id");

    List<MvcResult> confirmacoes =
        executarConcorrente(
            sessoes,
            (indice, sessao) ->
                autenticada(
                    post("/api/v1/capturas/{id}/confirmar", capturaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chaveIdempotencia\":\"conf-conc-mix\"}"),
                    sessao));
    assertThat(
            confirmacoes.stream()
                .map(resultado -> resultado.getResponse().getStatus())
                .sorted()
                .toList())
        .containsExactly(200, 200, 200, 200);
    Set<String> estudosCriados =
        confirmacoes.stream()
            .map(resultado ->
                (String)
                    com.jayway.jsonpath.JsonPath.read(
                        corpo(resultado), "$.itensCriados[0].referenciaId"))
            .collect(Collectors.toSet());
    Set<String> tarefasCriadas =
        confirmacoes.stream()
            .map(resultado ->
                (String)
                    com.jayway.jsonpath.JsonPath.read(
                        corpo(resultado), "$.itensCriados[1].referenciaId"))
            .collect(Collectors.toSet());
    assertThat(estudosCriados).hasSize(1);
    assertThat(tarefasCriadas).hasSize(1);
    for (MvcResult resultado : confirmacoes) {
      assertThat((List<?>) com.jayway.jsonpath.JsonPath.read(corpo(resultado), "$.itensCriados"))
          .hasSize(2);
    }
    assertThat(jdbc.queryForObject("SELECT count(*) FROM study_itens", Integer.class)).isEqualTo(1);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM tarefas", Integer.class)).isEqualTo(2);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM capture_confirmacoes", Integer.class))
        .isEqualTo(1);
  }

  @Test
  void openApiPublicadoContemRotasDeTasksEFoco() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/v1/tarefas']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/foco/ativa']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/foco/historico']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/hoje']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/hoje/compromissos']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/hoje/compromissos/{id}'].delete").exists())
        .andExpect(jsonPath("$.paths['/api/v1/capturas'].post").exists())
        .andExpect(jsonPath("$.paths['/api/v1/capturas/rascunho'].get").exists())
        .andExpect(jsonPath("$.paths['/api/v1/capturas/{id}'].delete").exists())
        .andExpect(jsonPath("$.paths['/api/v1/capturas/{id}/confirmar'].post").exists())
        .andExpect(jsonPath("$.paths['/api/v1/capturas/{id}/itens/{itemId}'].patch").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/capturas/{id}/itens/{itemId}/manter-como-novo'].post")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/capturas/{id}/itens/{itemId}/confirmar-interpretacao']"
                        + ".post")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/capturas'].post.responses['409'].content['application/problem+json'].schema.$ref")
                .value("#/components/schemas/ProblemDetails"))
        .andExpect(
            jsonPath("$.components.schemas.RascunhoResposta.properties.captura.oneOf[0].$ref")
                .value("#/components/schemas/CapturaResposta"))
        .andExpect(
            jsonPath("$.components.schemas.RascunhoResposta.properties.captura.oneOf[1].type")
                .value("null"))
        .andExpect(
            jsonPath("$.components.schemas.ConfirmacaoResposta.properties.captura.oneOf[0].$ref")
                .value("#/components/schemas/CapturaResposta"))
        .andExpect(
            jsonPath(
                "$.components.schemas.ItemCapturaResposta.properties.estimativaMinutos.type",
                org.hamcrest.Matchers.containsInAnyOrder("integer", "null")))
        .andExpect(
            jsonPath(
                "$.components.schemas.ItemCapturaResposta.properties.referenciaUrl.type",
                org.hamcrest.Matchers.containsInAnyOrder("string", "null")))
        .andExpect(
            jsonPath("$.components.schemas.ItemCapturaResposta.required")
                .value(
                    org.hamcrest.Matchers.hasItems(
                        "id",
                        "ordem",
                        "trecho",
                        "tipo",
                        "titulo",
                        "estimativaMinutos",
                        "referenciaUrl",
                        "origemAmbigua",
                        "ambiguidadeResolvida",
                        "forcarNovo",
                        "status",
                        "motivo",
                        "erros")))
        .andExpect(
            jsonPath("$.components.schemas.CapturaResposta.required")
                .value(
                    org.hamcrest.Matchers.hasItems(
                        "id", "textoOriginal", "status", "criadaEm", "atualizadaEm", "itens")))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/hoje/compromissos'].post.responses['400'].content['application/problem+json'].schema.$ref")
                .value("#/components/schemas/ProblemDetails"))
        .andExpect(
            jsonPath(
                    "$.components.schemas.HojeResposta.properties.proximoCompromisso.oneOf[0].$ref")
                .value("#/components/schemas/ProximoCompromissoResposta"))
        .andExpect(
            jsonPath("$.components.schemas.HojeResposta.properties.proximaTarefa.oneOf[0].$ref")
                .value("#/components/schemas/ProximaTarefaResposta"))
        .andExpect(
            jsonPath("$.components.schemas.HojeResposta.properties.descoberta.oneOf[0].$ref")
                .value("#/components/schemas/DescobertaResposta"))
        .andExpect(
            jsonPath("$.components.schemas.HojeResposta.required")
                .value(
                    org.hamcrest.Matchers.hasItems(
                        "dia",
                        "geradoEm",
                        "compromissos",
                        "proximoCompromisso",
                        "proximaTarefa",
                        "indicadores",
                        "descoberta")))
        .andExpect(
            jsonPath(
                "$.components.schemas.IndicadoresResposta.properties.focoTrabalhadoMs.type",
                org.hamcrest.Matchers.containsInAnyOrder("integer", "null")))
        .andExpect(
            jsonPath("$.components.schemas.CriarCompromissoRequisicao.required")
                .value(org.hamcrest.Matchers.hasItems("titulo", "inicio")))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/tarefas'].post.responses['400'].content['application/problem+json'].schema.$ref")
                .value("#/components/schemas/ProblemDetails"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/auth/login'].post.responses['429'].content['application/problem+json'].schema.$ref")
                .value("#/components/schemas/ProblemDetails"))
        .andExpect(
            jsonPath("$.components.schemas.ProblemDetails.required")
                .value(
                    org.hamcrest.Matchers.hasItems(
                        "type", "title", "status", "detail", "instance")))
        .andExpect(
            jsonPath("$.components.schemas.RespostaSessao.required")
                .value(org.hamcrest.Matchers.hasItems("autenticado", "usuario")))
        .andExpect(
            jsonPath(
                "$.components.schemas.RespostaSessao.properties.usuario.type",
                org.hamcrest.Matchers.containsInAnyOrder("string", "null")))
        .andExpect(
            jsonPath("$.components.schemas.SessaoAtivaResposta.properties.sessao.oneOf[0].$ref")
                .value("#/components/schemas/SessaoFocoResposta"))
        .andExpect(
            jsonPath("$.components.schemas.SessaoAtivaResposta.properties.sessao.oneOf[1].type")
                .value("null"))
        .andExpect(
            jsonPath(
                "$.components.schemas.SessaoFocoResposta.properties.encerradaEm.type",
                org.hamcrest.Matchers.containsInAnyOrder("string", "null")))
        .andExpect(
            jsonPath(
                "$.components.schemas.IntervaloResposta.properties.fimEm.type",
                org.hamcrest.Matchers.containsInAnyOrder("string", "null")))
        .andExpect(jsonPath("$.paths['/api/v1/estudos'].get").exists())
        .andExpect(jsonPath("$.paths['/api/v1/estudos'].post").exists())
        .andExpect(jsonPath("$.paths['/api/v1/estudos/{id}'].get").exists())
        .andExpect(jsonPath("$.paths['/api/v1/estudos/{id}'].delete").exists())
        .andExpect(jsonPath("$.paths['/api/v1/estudos/{id}/mover'].post").exists())
        .andExpect(jsonPath("$.paths['/api/v1/estudos/{id}/restaurar'].post").exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/estudos/{id}/restaurar'].post.responses['409'].content['application/problem+json'].schema.$ref")
                .value("#/components/schemas/ProblemDetails"))
        .andExpect(jsonPath("$.paths['/api/v1/estudos/{id}/concluir'].post").exists())
        .andExpect(jsonPath("$.paths['/api/v1/estudos/{id}/reabrir'].post").exists())
        .andExpect(jsonPath("$.paths['/api/v1/estudos/{id}/sessao/iniciar'].post").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/estudos/{id}/sessao/{sessaoFocoId}/pausar'].post").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/estudos/{id}/sessao/{sessaoFocoId}/retomar'].post").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/estudos/{id}/sessao/{sessaoFocoId}/encerrar'].post")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/estudos'].post.responses['400'].content['application/problem+json'].schema.$ref")
                .value("#/components/schemas/ProblemDetails"))
        .andExpect(
            jsonPath("$.components.schemas.ItemEstudoResposta.required")
                .value(
                    org.hamcrest.Matchers.hasItems(
                        "id",
                        "tarefaId",
                        "titulo",
                        "estimativaMinutos",
                        "referenciaUrl",
                        "posicao",
                        "status",
                        "proximaRevisao",
                        "criadoEm",
                        "atualizadoEm",
                        "versao",
                        "totalSessoes",
                        "totalDuracaoMs",
                        "sessoes")))
        .andExpect(
            jsonPath("$.components.schemas.SessaoEstudoResposta.required")
                .value(
                    org.hamcrest.Matchers.hasItems(
                        "sessaoFocoId",
                        "iniciadaEm",
                        "encerradaEm",
                        "duracaoTrabalhadaMs",
                        "decisaoConclusao",
                        "dificuldade")))
        .andExpect(
            jsonPath("$.components.schemas.EstudosResposta.required")
                .value(org.hamcrest.Matchers.hasItems("itens", "resumo")))
        .andExpect(
            jsonPath("$.components.schemas.SessaoEstudoEncerradaResposta.required")
                .value(org.hamcrest.Matchers.hasItems("item", "sessao")));
  }

  private static MockHttpServletRequestBuilder autenticada(
      MockHttpServletRequestBuilder construtor, SessaoAutenticada sessao) {
    return construtor
        .session(sessao.sessao())
        .cookie(sessao.csrf())
        .header("X-XSRF-TOKEN", sessao.csrf().getValue());
  }

  private static String corpo(MvcResult resultado) {
    try {
      return resultado.getResponse().getContentAsString();
    } catch (java.io.UnsupportedEncodingException erro) {
      throw new IllegalStateException(erro);
    }
  }

  private List<MvcResult> executarConcorrente(
      List<SessaoAutenticada> sessoes,
      BiFunction<Integer, SessaoAutenticada, MockHttpServletRequestBuilder> construtor)
      throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(sessoes.size());
    CountDownLatch prontos = new CountDownLatch(sessoes.size());
    CountDownLatch liberar = new CountDownLatch(1);
    try {
      List<Future<MvcResult>> futuros = new ArrayList<>();
      for (int indice = 0; indice < sessoes.size(); indice++) {
        final int posicao = indice;
        final SessaoAutenticada sessao = sessoes.get(indice);
        futuros.add(
            executor.submit(() -> {
              prontos.countDown();
              if (!liberar.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Tempo esgotado aguardando início concorrente.");
              }
              return mockMvc.perform(construtor.apply(posicao, sessao)).andReturn();
            }));
      }
      assertThat(prontos.await(10, TimeUnit.SECONDS)).isTrue();
      liberar.countDown();
      List<MvcResult> resultados = new ArrayList<>();
      for (Future<MvcResult> futuro : futuros) {
        resultados.add(futuro.get(20, TimeUnit.SECONDS));
      }
      return resultados;
    } finally {
      executor.shutdownNow();
    }
  }

  private SessaoAutenticada autenticar() throws Exception {
    MvcResult sessaoAnonima =
        mockMvc.perform(get("/api/v1/auth/session")).andExpect(status().isOk()).andReturn();
    Cookie csrf = Objects.requireNonNull(sessaoAnonima.getResponse().getCookie("XSRF-TOKEN"));
    String credenciais = "{\"username\":\"" + USUARIO + "\",\"password\":\"" + SENHA + "\"}";
    MvcResult login =
        mockMvc
            .perform(
                post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .cookie(csrf)
                    .header("X-XSRF-TOKEN", csrf.getValue())
                    .content(credenciais))
            .andExpect(status().isOk())
            .andReturn();
    MockHttpSession sessao =
        Objects.requireNonNull((MockHttpSession) login.getRequest().getSession(false));
    return new SessaoAutenticada(sessao, csrf);
  }

  private void focarEm(Instant inicio, Duration duracao, UUID tarefaId) {
    relogio.definir(inicio);
    var sessao = servicoFoco.iniciar(tarefaId);
    relogio.avancar(duracao);
    servicoFoco.encerrar(sessao.sessao().id());
  }

  private record SessaoAutenticada(MockHttpSession sessao, Cookie csrf) {}
}
