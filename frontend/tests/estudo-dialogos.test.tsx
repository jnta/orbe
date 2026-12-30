// @vitest-environment jsdom
import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { ItemEstudo } from '../src/api/modelos';
import {
  DialogoConflitoFoco,
  DialogoEncerrarSessao,
  DialogoEstudoOcupado,
} from '../src/modules/study/dialogos';

beforeAll(() => {
  if (typeof HTMLDialogElement.prototype.showModal !== 'function') {
    HTMLDialogElement.prototype.showModal = function showModal(this: HTMLDialogElement) {
      this.setAttribute('open', '');
    };
  }
  if (typeof HTMLDialogElement.prototype.close !== 'function') {
    HTMLDialogElement.prototype.close = function close(this: HTMLDialogElement) {
      this.removeAttribute('open');
    };
  }
});

afterEach(cleanup);

const ITEM: ItemEstudo = {
  id: 'estudo-1',
  tarefaId: 'tarefa-1',
  titulo: 'Estatística — distribuições',
  estimativaMinutos: 40,
  referenciaUrl: 'https://exemplo.org/estatistica',
  posicao: 0,
  status: 'na_fila',
  proximaRevisao: null,
  criadoEm: '2026-12-29T12:00:00.000Z',
  atualizadoEm: '2026-12-29T12:00:00.000Z',
  versao: 0,
  totalSessoes: 0,
  totalDuracaoMs: 0,
  sessoes: [],
};

describe('diálogos de Estudos', () => {
  it('conflito de foco informa o foco atual e oferece continuar ou encerrar e iniciar estudo', async () => {
    const user = userEvent.setup();
    const continuar = vi.fn();
    const trocar = vi.fn();
    render(
      <DialogoConflitoFoco
        aberto
        focoTitulo="Preparar apresentação"
        itemTitulo={ITEM.titulo}
        aoContinuar={continuar}
        aoEncerrarEIniciar={trocar}
        pendente={false}
        erro={null}
      />,
    );

    expect(
      screen.getByRole('heading', { name: 'Já existe um foco em andamento', level: 2 }),
    ).toBeTruthy();
    expect(screen.getByText(/“Preparar apresentação” está em foco agora/)).toBeTruthy();
    expect(screen.getByText(/a tarefa continua aberta/)).toBeTruthy();
    await user.click(screen.getByRole('button', { name: 'Continuar foco atual' }));
    expect(continuar).toHaveBeenCalledOnce();
    await user.click(screen.getByRole('button', { name: 'Encerrar e iniciar estudo' }));
    expect(trocar).toHaveBeenCalledOnce();
  });

  it('sessão de estudo ocupada orienta encerrar/ir para a sessão atual', async () => {
    const user = userEvent.setup();
    const continuar = vi.fn();
    const ir = vi.fn();
    render(
      <DialogoEstudoOcupado
        aberto
        tituloAtual="Outro estudo"
        aoContinuar={continuar}
        aoIrParaSessao={ir}
      />,
    );

    expect(
      screen.getByRole('heading', {
        name: 'Já existe uma sessão de estudo em andamento',
        level: 2,
      }),
    ).toBeTruthy();
    expect(screen.getByText(/“Outro estudo” está em foco/)).toBeTruthy();
    await user.click(screen.getByRole('button', { name: 'Ir para a sessão' }));
    expect(ir).toHaveBeenCalledOnce();
    await user.click(screen.getByRole('button', { name: 'Continuar na atual' }));
    expect(continuar).toHaveBeenCalledOnce();
  });

  it('revisão congela a leitura, não conclui por padrão e só envia revisão se informada', async () => {
    const user = userEvent.setup();
    const confirmar = vi.fn();
    render(
      <DialogoEncerrarSessao
        aberto
        item={ITEM}
        tempoCongeladoMs={20 * 60_000}
        aoCancelar={vi.fn()}
        aoConfirmar={confirmar}
        pendente={false}
        erro={null}
      />,
    );

    expect(screen.getByRole('heading', { name: 'Revisar sessão de estudo' })).toBeTruthy();
    expect(screen.getByText('00:20:00')).toBeTruthy();
    expect(screen.getByText(/Tempo trabalhado, pausas descontadas/)).toBeTruthy();
    expect(screen.getByText('20 min')).toBeTruthy();
    const revisao = screen.getByLabelText('Próxima revisão (opcional)');
    expect(revisao).toHaveProperty('value', '');
    expect(screen.getByText(/Sugestão: .*\+7 dias/)).toBeTruthy();
    expect(screen.getByLabelText('A tarefa terminou? (opcional)')).toHaveProperty(
      'value',
      'nao_informar',
    );
    expect(screen.getByLabelText('Dificuldade (opcional)')).toHaveProperty('value', '');
    expect(screen.getByText(/Próxima revisão atual: Sem registro/)).toBeTruthy();

    await user.click(screen.getByRole('button', { name: 'Salvar e encerrar' }));
    expect(confirmar).toHaveBeenLastCalledWith({
      decisaoConclusao: 'nao_informar',
      dificuldade: null,
      proximaRevisao: null,
    });

    await user.selectOptions(screen.getByLabelText('A tarefa terminou? (opcional)'), 'concluir');
    await user.selectOptions(screen.getByLabelText('Dificuldade (opcional)'), 'dificil');
    await user.type(revisao, '2027-01-06');
    await user.click(screen.getByRole('button', { name: 'Salvar e encerrar' }));
    expect(confirmar).toHaveBeenLastCalledWith({
      decisaoConclusao: 'concluir',
      dificuldade: 'dificil',
      proximaRevisao: '2027-01-06',
    });
  });

  it('alerta e bloqueia encerramento quando a sessão ainda não completou 1 minuto', async () => {
    const confirmar = vi.fn();
    render(
      <DialogoEncerrarSessao
        aberto
        item={ITEM}
        tempoCongeladoMs={59_999}
        aoCancelar={vi.fn()}
        aoConfirmar={confirmar}
        pendente={false}
        erro={null}
      />,
    );

    expect(screen.getByRole('alert').textContent).toContain(
      'A sessão ainda não completou 1 minuto',
    );
    const botao = screen.getByRole('button', { name: 'Salvar e encerrar' });
    expect(botao).toHaveProperty('disabled', true);
  });

  it('exibe erro da API e mantém os controles disponíveis para nova tentativa', async () => {
    const user = userEvent.setup();
    const cancelar = vi.fn();
    render(
      <DialogoEncerrarSessao
        aberto
        item={ITEM}
        tempoCongeladoMs={20 * 60_000}
        aoCancelar={cancelar}
        aoConfirmar={vi.fn()}
        pendente={false}
        erro="Não foi possível registrar a sessão agora."
      />,
    );

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain(
        'Não foi possível registrar a sessão agora.',
      );
    });
    await user.click(screen.getByRole('button', { name: 'Cancelar' }));
    expect(cancelar).toHaveBeenCalledOnce();
  });
});
