// @vitest-environment jsdom
import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import type { Captura, ItemCaptura } from '../src/api/modelos';
import { chaves } from '../src/app/consultas';
import { DialogoCaptura } from '../src/modules/capture/DialogoCaptura';

const api = vi.hoisted(() => ({
  obterRascunhoCaptura: vi.fn<() => Promise<Captura | null>>(),
  criarCaptura: vi.fn<(texto: string, chave: string) => Promise<Captura>>(),
  editarItemCaptura:
    vi.fn<(capturaId: string, itemId: string, entrada: unknown) => Promise<Captura>>(),
  manterItemCapturaComoNovo: vi.fn<(capturaId: string, itemId: string) => Promise<Captura>>(),
  confirmarInterpretacaoItemCaptura:
    vi.fn<(capturaId: string, itemId: string) => Promise<Captura>>(),
  descartarItemCaptura: vi.fn<(capturaId: string, itemId: string) => Promise<Captura>>(),
  confirmarCaptura: vi.fn<
    (
      capturaId: string,
      chave: string,
    ) => Promise<{
      capturaId: string;
      chaveIdempotencia: string;
      itensCriados: Array<{ tipo: 'tarefa' | 'estudo'; titulo: string; referenciaId: string }>;
      captura: Captura | null;
    }>
  >(),
  descartarCaptura: vi.fn<(capturaId: string) => Promise<void>>(),
}));

vi.mock('../src/api/cliente', async (importOriginal) => {
  const real = await importOriginal<typeof import('../src/api/cliente')>();
  return {
    ...real,
    obterRascunhoCaptura: api.obterRascunhoCaptura,
    criarCaptura: api.criarCaptura,
    editarItemCaptura: api.editarItemCaptura,
    manterItemCapturaComoNovo: api.manterItemCapturaComoNovo,
    confirmarInterpretacaoItemCaptura: api.confirmarInterpretacaoItemCaptura,
    descartarItemCaptura: api.descartarItemCaptura,
    confirmarCaptura: api.confirmarCaptura,
    descartarCaptura: api.descartarCaptura,
  };
});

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

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
});

function item(
  sobrescritas: Partial<ItemCaptura> &
    Pick<ItemCaptura, 'id' | 'ordem' | 'tipo' | 'titulo' | 'status' | 'trecho'>,
): ItemCaptura {
  return {
    estimativaMinutos: null,
    referenciaUrl: null,
    origemAmbigua: false,
    ambiguidadeResolvida: false,
    forcarNovo: false,
    motivo: '',
    erros: [],
    ...sobrescritas,
  };
}

function captura(itens: ItemCaptura[], textoOriginal = 'texto original da captura'): Captura {
  return {
    id: 'cap-1',
    textoOriginal,
    status: 'aberta',
    criadaEm: '2026-12-29T12:00:00.000Z',
    atualizadaEm: '2026-12-29T12:00:00.000Z',
    itens,
  };
}

function montar(rascunhoInicial: Captura | null) {
  const cliente = new QueryClient({
    defaultOptions: { queries: { retry: false, staleTime: Number.POSITIVE_INFINITY } },
  });
  if (rascunhoInicial !== null) {
    cliente.setQueryData(chaves.capturaRascunho, rascunhoInicial);
  }
  api.obterRascunhoCaptura.mockResolvedValue(rascunhoInicial);
  const aoFechar = vi.fn();
  const aoAnunciar = vi.fn();
  const utilidades = render(
    <QueryClientProvider client={cliente}>
      <DialogoCaptura aberto aoFechar={aoFechar} aoAnunciar={aoAnunciar} />
    </QueryClientProvider>,
  );
  return { cliente, aoFechar, aoAnunciar, ...utilidades };
}

function capturaDeTresItens() {
  return captura([
    item({
      id: 'item-estudo',
      ordem: 0,
      tipo: 'estudo',
      titulo: 'Estudar estatística',
      trecho: 'Estudar 40 min de estatística',
      estimativaMinutos: 40,
      status: 'pendente_estudo',
      motivo:
        'Estudos entram no próximo recorte. Edite ou descarte este item; tarefas prontas podem ser confirmadas.',
    }),
    item({
      id: 'item-dup',
      ordem: 1,
      tipo: 'tarefa',
      titulo: 'Ligar para o dentista',
      trecho: 'ligar para o dentista',
      status: 'pendente_duplicata',
      motivo: 'Já existe uma tarefa com este título: “Ligar para o dentista”.',
    }),
    item({
      id: 'item-pronto',
      ordem: 2,
      tipo: 'tarefa',
      titulo: 'Enviar proposta',
      trecho: 'enviar proposta',
      status: 'pronto',
    }),
  ]);
}

describe('Diálogo de captura', () => {
  it('retoma rascunho com status por texto, mantém texto original e valida edição inválida', async () => {
    const user = userEvent.setup();
    const inicial = capturaDeTresItens();
    const invalida = captura([
      ...inicial.itens.slice(0, 2),
      item({
        id: 'item-pronto',
        ordem: 2,
        tipo: 'tarefa',
        titulo: '',
        trecho: 'enviar proposta',
        status: 'invalido',
        motivo: 'Corrija os campos marcados para confirmar este item.',
        erros: [{ campo: 'titulo', mensagem: 'Informe um título para o item.' }],
      }),
    ]);
    api.editarItemCaptura.mockResolvedValue(invalida);
    const { cliente } = montar(inicial);

    const dialogo = screen.getByRole('dialog');
    expect(await within(dialogo).findByRole('heading', { name: 'Revisar itens' })).toBeTruthy();
    expect(within(dialogo).getByText('texto original da captura')).toBeTruthy();
    expect(within(dialogo).getByText('Rascunho recuperado.')).toBeTruthy();
    expect(within(dialogo).getAllByText('Pendente · estudos no próximo recorte').length).toBe(1);
    expect(within(dialogo).getByText('Pendente · possível duplicata')).toBeTruthy();
    expect(within(dialogo).getByText('Pronto para confirmar')).toBeTruthy();
    expect(within(dialogo).getByText(/Estudos entram no próximo recorte/)).toBeTruthy();
    expect(within(dialogo).getByRole('button', { name: /Manter como novo/ })).toBeTruthy();
    expect(within(dialogo).getByText(/2 itens pendentes não bloqueiam os prontos/)).toBeTruthy();
    expect(within(dialogo).getByRole('button', { name: 'Confirmar 1 item pronto' })).toHaveProperty(
      'disabled',
      false,
    );

    const inputTitulo = within(dialogo).getByLabelText('Título do item 3');
    await user.clear(inputTitulo);
    await user.tab();

    await waitFor(() => {
      expect(api.editarItemCaptura).toHaveBeenCalledWith(
        'cap-1',
        'item-pronto',
        expect.objectContaining({ titulo: '', tipo: 'tarefa' }),
      );
    });

    await waitFor(() => {
      expect(within(dialogo).getByText('Inválido')).toBeTruthy();
    });
    expect(within(dialogo).getByText('Informe um título para o item.')).toBeTruthy();
    expect(inputTitulo.getAttribute('aria-invalid')).toBe('true');
    expect(inputTitulo.getAttribute('aria-describedby')).toBe(
      'captura-item-item-pronto-erro-titulo',
    );
    const botao = within(dialogo).getByRole('button', { name: 'Nenhum item pronto' });
    expect(botao).toHaveProperty('disabled', true);
    expect(within(dialogo).getByText(/Nenhum item pronto para confirmar/)).toBeTruthy();
    expect(cliente.getQueryData(chaves.capturaRascunho)).toBeTruthy();
  });

  it('confirma apenas prontos, anuncia resultado e permite revisar pendentes', async () => {
    const user = userEvent.setup();
    const inicial = capturaDeTresItens();
    const restante = captura(inicial.itens.slice(0, 2));
    api.confirmarCaptura.mockResolvedValue({
      capturaId: 'cap-1',
      chaveIdempotencia: 'conf-1',
      itensCriados: [{ tipo: 'tarefa', titulo: 'Enviar proposta', referenciaId: 'tarefa-1' }],
      captura: restante,
    });
    const { cliente } = montar(inicial);
    await screen.findByRole('heading', { name: 'Revisar itens' });

    await user.click(screen.getByRole('button', { name: 'Confirmar 1 item pronto' }));

    await waitFor(() => {
      expect(api.confirmarCaptura).toHaveBeenCalledWith('cap-1', expect.any(String));
    });
    const dialogo = screen.getByRole('dialog');
    expect(await within(dialogo).findByRole('heading', { name: 'Itens confirmados' })).toBeTruthy();
    expect(
      within(dialogo).getByText('1 item criado.', { selector: '.resultado-captura__linha' }),
    ).toBeTruthy();
    expect(within(dialogo).getByText('Enviar proposta')).toBeTruthy();
    expect(within(dialogo).getByText(/2 itens pendentes continuam no rascunho/)).toBeTruthy();
    expect(within(dialogo).getByText('texto original da captura')).toBeTruthy();
    expect(cliente.getQueryData(chaves.capturaRascunho)).toEqual(restante);

    const chave = api.confirmarCaptura.mock.calls[0]?.[1] ?? '';
    expect(chave.length).toBeGreaterThan(8);

    await user.click(within(dialogo).getByRole('button', { name: 'Revisar pendentes' }));
    expect(within(dialogo).getByRole('heading', { name: 'Revisar itens' })).toBeTruthy();
    expect(within(dialogo).getAllByRole('listitem')).toHaveLength(2);
    expect(within(dialogo).getByText('texto original da captura')).toBeTruthy();
  });

  it('valida texto vazio, mantém o texto em erro e reutiliza a chave no retry', async () => {
    const user = userEvent.setup();
    montar(null);

    const dialogo = await screen.findByRole('dialog');
    const textarea = await within(dialogo).findByLabelText('O que você quer registrar?');
    await waitFor(() => expect(document.activeElement).toBe(textarea));

    await user.click(within(dialogo).getByRole('button', { name: 'Interpretar' }));
    expect(within(dialogo).getByRole('alert').textContent).toContain(
      'Escreva uma frase para capturar.',
    );
    expect(textarea.getAttribute('aria-invalid')).toBe('true');
    expect(textarea.getAttribute('aria-describedby')).toContain('erro-captura-texto');
    expect(document.activeElement).toBe(textarea);

    await user.type(textarea, 'Enviar proposta; estudar química');
    api.criarCaptura.mockRejectedValueOnce(new Error('Não foi possível interpretar agora.'));
    await user.click(within(dialogo).getByRole('button', { name: 'Interpretar' }));

    await waitFor(() => {
      expect(within(dialogo).getByRole('alert').textContent).toContain(
        'Não foi possível interpretar agora.',
      );
    });
    expect(within(dialogo).getByRole('button', { name: 'Tentar novamente' })).toBeTruthy();
    expect(textarea).toHaveProperty('value', 'Enviar proposta; estudar química');

    const criada = captura(
      [
        item({
          id: 'item-tarefa',
          ordem: 0,
          tipo: 'tarefa',
          titulo: 'Enviar proposta',
          trecho: 'Enviar proposta',
          status: 'pronto',
        }),
      ],
      'Enviar proposta; estudar química',
    );
    api.criarCaptura.mockResolvedValueOnce(criada);
    await user.click(within(dialogo).getByRole('button', { name: 'Tentar novamente' }));

    await waitFor(() => {
      expect(within(dialogo).getByRole('heading', { name: 'Revisar itens' })).toBeTruthy();
    });
    expect(api.criarCaptura).toHaveBeenCalledTimes(2);
    expect(api.criarCaptura.mock.calls[0]?.[0]).toBe('Enviar proposta; estudar química');
    expect(api.criarCaptura.mock.calls[1]?.[0]).toBe('Enviar proposta; estudar química');
    expect(api.criarCaptura.mock.calls[0]?.[1]).toBe(api.criarCaptura.mock.calls[1]?.[1]);
    expect(within(dialogo).getByRole('heading', { name: 'Revisar itens' })).toBeTruthy();
    expect(within(dialogo).getByLabelText('Título do item 1')).toHaveProperty(
      'value',
      'Enviar proposta',
    );
    expect(within(dialogo).getByRole('button', { name: 'Confirmar 1 item pronto' })).toBeTruthy();
  });

  it('descarta captura com confirmação inline e anuncia sem gravar', async () => {
    const user = userEvent.setup();
    const inicial = captura([
      item({
        id: 'item-pronto',
        ordem: 0,
        tipo: 'tarefa',
        titulo: 'Enviar proposta',
        trecho: 'enviar proposta',
        status: 'pronto',
      }),
    ]);
    api.descartarCaptura.mockResolvedValue(undefined);
    const { aoFechar, aoAnunciar, cliente } = montar(inicial);

    const dialogo = screen.getByRole('dialog');
    await within(dialogo).findByRole('heading', { name: 'Revisar itens' });
    await user.click(within(dialogo).getByRole('button', { name: /Descartar captura/ }));
    const grupo = within(dialogo).getByRole('group', {
      name: 'Confirmar descarte da captura',
    });
    expect(grupo.textContent).toContain(
      'Descartar esta captura e todos os itens? Nada será gravado.',
    );
    expect(within(grupo).getByRole('button', { name: 'Cancelar' })).toBeTruthy();
    await user.click(within(dialogo).getByRole('button', { name: 'Cancelar' }));
    expect(screen.queryByRole('group', { name: 'Confirmar descarte da captura' })).toBeNull();

    await user.click(within(dialogo).getByRole('button', { name: /Descartar captura/ }));
    await user.click(within(dialogo).getByRole('button', { name: 'Descartar tudo' }));

    await waitFor(() => {
      expect(api.descartarCaptura).toHaveBeenCalledWith('cap-1');
    });
    expect(aoAnunciar).toHaveBeenCalledWith('Captura descartada. Nada foi gravado.');
    expect(aoFechar).toHaveBeenCalled();
    expect(cliente.getQueryData(chaves.capturaRascunho)).toBeNull();
  });

  it('permite manter como novo item duplicado e confirmar interpretação por teclado', async () => {
    const user = userEvent.setup();
    const inicial = captura([
      item({
        id: 'item-dup',
        ordem: 0,
        tipo: 'tarefa',
        titulo: 'Enviar proposta',
        trecho: 'enviar proposta',
        status: 'pendente_duplicata',
        motivo: 'Já existe uma tarefa com este título: “Enviar proposta”.',
      }),
      item({
        id: 'item-amb',
        ordem: 1,
        tipo: 'tarefa',
        titulo: 'Talvez ligar para o banco',
        trecho: 'Talvez ligar para o banco',
        origemAmbigua: true,
        status: 'pendente_revisao',
        motivo: 'A frase tem mais de uma leitura possível.',
      }),
    ]);
    const resolvidaDup = captura([
      item({
        id: 'item-dup',
        ordem: 0,
        tipo: 'tarefa',
        titulo: 'Enviar proposta',
        trecho: 'enviar proposta',
        forcarNovo: true,
        status: 'pronto',
      }),
      inicial.itens[1]!,
    ]);
    const resolvidaAmb = captura([
      resolvidaDup.itens[0]!,
      item({
        id: 'item-amb',
        ordem: 1,
        tipo: 'tarefa',
        titulo: 'Talvez ligar para o banco',
        trecho: 'Talvez ligar para o banco',
        origemAmbigua: true,
        ambiguidadeResolvida: true,
        status: 'pronto',
      }),
    ]);
    api.manterItemCapturaComoNovo.mockResolvedValue(resolvidaDup);
    api.confirmarInterpretacaoItemCaptura.mockResolvedValue(resolvidaAmb);
    montar(inicial);

    const dialogo = screen.getByRole('dialog');
    await within(dialogo).findByRole('heading', { name: 'Revisar itens' });
    await user.click(within(dialogo).getByRole('button', { name: /Manter como novo/ }));
    await waitFor(() => {
      expect(api.manterItemCapturaComoNovo).toHaveBeenCalledWith('cap-1', 'item-dup');
    });
    await waitFor(() => {
      expect(
        within(dialogo).getByRole('button', { name: /Confirmar interpretação/ }),
      ).toHaveProperty('disabled', false);
    });
    await user.click(within(dialogo).getByRole('button', { name: /Confirmar interpretação/ }));
    await waitFor(() => {
      expect(api.confirmarInterpretacaoItemCaptura).toHaveBeenCalledWith('cap-1', 'item-amb');
    });
    await waitFor(() => {
      expect(within(dialogo).getAllByText('Pronto para confirmar')).toHaveLength(2);
    });
    expect(within(dialogo).getByRole('button', { name: 'Confirmar 2 itens prontos' })).toBeTruthy();
  });
});
