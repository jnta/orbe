package dev.jnta.orbe.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import java.util.List;
import java.util.Objects;
import java.util.UUID;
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
        "TRUNCATE TABLE intervalos_sessao, sessoes_foco, tarefas, today_compromissos"
            + " RESTART IDENTITY CASCADE");
    relogio.definir(INICIO);
  }

  @Test
  void flywayAplicaMigracoesDeTasksEIdentity() {
    Integer migracoes =
        jdbc.queryForObject(
            "SELECT count(*) FROM flyway_schema_history WHERE success = true AND version IN ('202612290001', '202612290002', '202612300001')",
            Integer.class);
    assertThat(migracoes).isEqualTo(3);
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
                org.hamcrest.Matchers.containsInAnyOrder("string", "null")));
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
