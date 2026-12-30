// @vitest-environment jsdom
import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { Compromisso, Descoberta } from '../src/api/modelos';
import {
  CartaoDescoberta,
  FormularioCompromisso,
  IndicadoresHoje,
  ListaCompromissos,
} from '../src/modules/today/componentes';

afterEach(cleanup);

const DESCOBERTA: Descoberta = {
  periodoInicio: '2026-12-22',
  periodoFim: '2026-12-28',
  comparacaoInicio: '2026-12-15',
  comparacaoFim: '2026-12-21',
  totalPeriodoMs: 4 * 60 * 60_000,
  totalComparacaoMs: 2 * 60 * 60_000,
  diasComRegistroPeriodo: 4,
  diasComRegistroComparacao: 4,
  registros: [
    { dia: '2026-12-15', semana: 'anterior', duracaoMs: 30 * 60_000 },
    { dia: '2026-12-22', semana: 'atual', duracaoMs: 60 * 60_000 },
    { dia: '2026-12-23', semana: 'atual', duracaoMs: 60 * 60_000 },
    { dia: '2026-12-24', semana: 'atual', duracaoMs: 60 * 60_000 },
    { dia: '2026-12-25', semana: 'atual', duracaoMs: 60 * 60_000 },
    { dia: '2026-12-16', semana: 'anterior', duracaoMs: 30 * 60_000 },
    { dia: '2026-12-17', semana: 'anterior', duracaoMs: 30 * 60_000 },
    { dia: '2026-12-18', semana: 'anterior', duracaoMs: 30 * 60_000 },
  ],
};

function compromisso(id: string, titulo: string, inicio: string, fim: string | null): Compromisso {
  return {
    id,
    titulo,
    dia: '2026-12-29',
    inicio,
    fim,
    criadoEm: '2026-12-29T12:00:00.000Z',
  };
}

describe('componentes de Hoje', () => {
  it('CartaoDescoberta expande e recolhe registros por clique e teclado com aria-expanded', async () => {
    const user = userEvent.setup();
    render(<CartaoDescoberta descoberta={DESCOBERTA} />);

    const abrir = screen.getByRole('button', { name: 'Abrir registros' });
    expect(abrir.getAttribute('aria-expanded')).toBe('false');
    expect(screen.queryByRole('table')).toBeNull();

    abrir.focus();
    await user.keyboard('{Enter}');

    const fechar = screen.getByRole('button', { name: 'Fechar registros' });
    expect(fechar.getAttribute('aria-expanded')).toBe('true');
    expect(document.activeElement).toBe(fechar);
    expect(screen.getByRole('table')).toBeTruthy();
    expect(screen.getByText(/Registros de origem · 22–28 dez/)).toBeTruthy();
    expect(screen.getAllByText(/não indicam causa/).length).toBeGreaterThanOrEqual(1);
    expect(screen.getAllByRole('row')).toHaveLength(1 + 8 + 2);

    await user.keyboard(' ');
    expect(screen.getByRole('button', { name: 'Abrir registros' })).toBeTruthy();
    expect(screen.queryByRole('table')).toBeNull();
  });

  it('IndicadoresHoje mostra zero observado distinto de Sem registro e avisa sem duração', () => {
    const { rerender } = render(
      <IndicadoresHoje
        indicadores={{
          focoTrabalhadoMs: 0,
          tempoReservadoMs: 0,
          compromissosSemDuracao: 0,
          tarefasConcluidasHoje: 0,
        }}
        compromissos={[]}
      />,
    );

    expect(screen.getAllByText('0 min', { selector: '.indicador__valor' })).toHaveLength(2);
    expect(screen.getAllByText('0')).toHaveLength(1);
    expect(screen.getByText('Nenhuma sessão registrada hoje.')).toBeTruthy();
    expect(screen.getByText('Nenhum compromisso com duração hoje.')).toBeTruthy();
    expect(screen.getByText('Nenhuma tarefa concluída hoje.')).toBeTruthy();
    expect(screen.queryByText('Sem registro')).toBeNull();

    rerender(
      <IndicadoresHoje
        indicadores={{
          focoTrabalhadoMs: null,
          tempoReservadoMs: null,
          compromissosSemDuracao: 0,
          tarefasConcluidasHoje: null,
        }}
        compromissos={[]}
      />,
    );

    expect(screen.getAllByText('Sem registro')).toHaveLength(3);
    expect(screen.getByText('Dado indisponível nas sessões de foco.')).toBeTruthy();
    expect(screen.getByText('Agenda indisponível para o cálculo do tempo reservado.')).toBeTruthy();
    expect(screen.getByText('Dado indisponível nas tarefas.')).toBeTruthy();

    rerender(
      <IndicadoresHoje
        indicadores={{
          focoTrabalhadoMs: 20 * 60_000,
          tempoReservadoMs: 90 * 60_000,
          compromissosSemDuracao: 2,
          tarefasConcluidasHoje: 1,
        }}
        compromissos={[
          compromisso('1', 'Consulta', '14:00', '15:30'),
          compromisso('2', 'Sem fim A', '16:00', null),
          compromisso('3', 'Sem fim B', '17:00', null),
        ]}
      />,
    );

    expect(screen.getByText('20 min')).toBeTruthy();
    expect(screen.getByText(/1 h 30 min/)).toBeTruthy();
    expect(
      screen.getByText(/1 compromisso no dia\. 2 compromissos sem duração não entram no total\./),
    ).toBeTruthy();
    expect(screen.getByText(/1 tarefa concluída hoje\./)).toBeTruthy();
  });

  it('FormularioCompromisso valida campos com aria-invalid/aria-describedby e foca o primeiro inválido', async () => {
    const user = userEvent.setup();
    const aoCriar = vi.fn().mockResolvedValue(undefined);
    const aoAnunciar = vi.fn();
    render(<FormularioCompromisso aoCriar={aoCriar} aoAnunciar={aoAnunciar} />);

    await user.click(screen.getByRole('button', { name: 'Adicionar' }));

    expect(screen.getByRole('alert').textContent).toContain('Informe o título do compromisso.');
    const titulo = screen.getByLabelText('Título');
    const inicio = screen.getByLabelText('Início');
    expect(titulo.getAttribute('aria-invalid')).toBe('true');
    expect(titulo.getAttribute('aria-describedby')).toBe('erro-compromisso');
    expect(inicio.getAttribute('aria-invalid')).toBe('true');
    expect(document.activeElement).toBe(titulo);
    expect(aoCriar).not.toHaveBeenCalled();

    await user.type(titulo, '  Consulta de rotina  ');
    await user.type(inicio, '14:00');
    const fim = screen.getByLabelText('Fim (opcional)');
    await user.type(fim, '13:00');
    await user.click(screen.getByRole('button', { name: 'Adicionar' }));

    expect(screen.getByRole('alert').textContent).toBe('O fim deve ser posterior ao início.');
    expect(fim.getAttribute('aria-invalid')).toBe('true');
    expect(document.activeElement).toBe(fim);

    await user.clear(fim);
    await user.type(fim, '15:30');
    await user.click(screen.getByRole('button', { name: 'Adicionar' }));

    expect(aoCriar).toHaveBeenCalledWith({
      titulo: 'Consulta de rotina',
      inicio: '14:00',
      fim: '15:30',
    });
    expect(aoAnunciar).toHaveBeenCalledWith('Compromisso “Consulta de rotina” adicionado.');
    expect((titulo as HTMLInputElement).value).toBe('');
    expect(document.activeElement).toBe(titulo);
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('FormularioCompromisso mostra erro do servidor e preserva os campos', async () => {
    const user = userEvent.setup();
    const aoCriar = vi.fn().mockRejectedValue(new Error('Falha ao salvar'));
    render(<FormularioCompromisso aoCriar={aoCriar} aoAnunciar={vi.fn()} />);

    await user.type(screen.getByLabelText('Título'), 'Consulta');
    await user.type(screen.getByLabelText('Início'), '14:00');
    await user.click(screen.getByRole('button', { name: 'Adicionar' }));

    expect((await screen.findByRole('alert')).textContent).toContain('Falha ao salvar');
    expect((screen.getByLabelText('Título') as HTMLInputElement).value).toBe('Consulta');
  });

  it('ListaCompromissos mostra Sem registro quando vazia e remove com rótulo acessível', async () => {
    const user = userEvent.setup();
    const aoRemover = vi.fn();
    const { rerender } = render(
      <ListaCompromissos compromissos={[]} aoRemover={aoRemover} remocaoPendente={false} />,
    );
    expect(screen.getByText('Sem registro')).toBeTruthy();
    expect(screen.getByText('Nenhum compromisso cadastrado para hoje.')).toBeTruthy();

    const consulta = compromisso('1', 'Consulta de rotina', '14:00', '15:30');
    rerender(
      <ListaCompromissos compromissos={[consulta]} aoRemover={aoRemover} remocaoPendente={false} />,
    );
    await user.click(
      screen.getByRole('button', { name: 'Remover compromisso: Consulta de rotina' }),
    );
    expect(aoRemover).toHaveBeenCalledWith(consulta);
    expect(screen.getByText('14:00–15:30')).toBeTruthy();
  });
});
