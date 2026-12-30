package dev.jnta.orbe.today.application;

import dev.jnta.orbe.shared.ErroDeDominio;
import dev.jnta.orbe.tasks.ConsultasDeTasks;
import dev.jnta.orbe.tasks.FocoDiario;
import dev.jnta.orbe.today.application.port.out.CompromissoRepositorio;
import dev.jnta.orbe.today.domain.AgendaDoDia;
import dev.jnta.orbe.today.domain.AgendaDoDia.ProximoCompromisso;
import dev.jnta.orbe.today.domain.Compromisso;
import dev.jnta.orbe.today.domain.RegistroFocoDiario;
import dev.jnta.orbe.today.domain.RegraDeDescoberta;
import dev.jnta.orbe.today.domain.ResultadoDeDescoberta;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicoHoje {

  private final CompromissoRepositorio compromissos;
  private final ConsultasDeTasks consultasDeTasks;
  private final Clock relogio;
  private final ZoneId fuso;

  public ServicoHoje(
      CompromissoRepositorio compromissos,
      ConsultasDeTasks consultasDeTasks,
      Clock relogio,
      ZoneId fuso) {
    this.compromissos = compromissos;
    this.consultasDeTasks = consultasDeTasks;
    this.relogio = relogio;
    this.fuso = fuso;
  }

  @Transactional
  public Compromisso criarCompromisso(String titulo, LocalTime inicio, @Nullable LocalTime fim) {
    Instant agora = relogio.instant();
    LocalDate hoje = LocalDate.ofInstant(agora, fuso);
    Compromisso compromisso =
        Compromisso.criar(UUID.randomUUID(), titulo, hoje, inicio, fim, agora);
    compromissos.inserir(compromisso);
    return compromisso;
  }

  @Transactional
  public void removerCompromisso(UUID id) {
    if (!compromissos.remover(id)) {
      throw ErroDeDominio.naoEncontrado("Compromisso não encontrado.");
    }
  }

  @Transactional(readOnly = true)
  public LeituraDeHoje lerHoje() {
    Instant agora = relogio.instant();
    ZonedDateTime local = ZonedDateTime.ofInstant(agora, fuso);
    LocalDate hoje = local.toLocalDate();
    LocalTime horaLocal = local.toLocalTime();

    List<Compromisso> doDia = compromissos.listarPorDia(hoje);
    AgendaDoDia agenda = new AgendaDoDia(hoje, doDia);
    @Nullable ProximoCompromisso proximo = agenda.proximo(horaLocal).orElse(null);
    AgendaDoDia.ResumoReservado reservado = agenda.resumoReservado();

    long focoHojeMs =
        consultasDeTasks.focosPorDia(hoje, hoje, fuso).stream()
            .filter(foco -> foco.dia().equals(hoje))
            .mapToLong(FocoDiario::duracaoMs)
            .findFirst()
            .orElse(0L);
    int concluidasHoje = consultasDeTasks.tarefasConcluidasNoDia(hoje, fuso);

    LocalDate inicioColeta = RegraDeDescoberta.inicioDaColeta(hoje);
    List<RegistroFocoDiario> historico =
        consultasDeTasks.focosPorDia(inicioColeta, hoje.minusDays(1), fuso).stream()
            .map(foco -> new RegistroFocoDiario(foco.dia(), foco.duracaoMs()))
            .toList();
    @Nullable ResultadoDeDescoberta descoberta =
        RegraDeDescoberta.avaliar(hoje, historico).orElse(null);

    IndicadoresDoDia indicadores =
        new IndicadoresDoDia(
            focoHojeMs, reservado.tempoReservadoMs(), reservado.semDuracao(), concluidasHoje);
    return new LeituraDeHoje(
        hoje,
        agora,
        agenda.ordenados(),
        proximo,
        consultasDeTasks.proximaTarefaAberta().orElse(null),
        indicadores,
        descoberta);
  }
}
