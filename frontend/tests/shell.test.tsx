// @vitest-environment jsdom
import type { ReactNode } from 'react';
import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AppShell } from '../src/app/AppShell';

vi.mock('@tanstack/react-router', () => ({
  Link: ({
    to,
    children,
    ...resto
  }: {
    to: string;
    children: ReactNode;
    [chave: string]: unknown;
  }) => (
    <a href={to} {...resto}>
      {children}
    </a>
  ),
  useNavigate: () => vi.fn(),
  useRouterState: ({
    select,
  }: {
    select: (estado: { location: { pathname: string } }) => unknown;
  }) => select({ location: { pathname: '/' } }),
}));

vi.mock('../src/api/cliente', () => ({
  sair: vi.fn().mockResolvedValue(undefined),
  obterSessaoUsuario: vi.fn(),
  entrar: vi.fn(),
  listarTarefas: vi.fn(),
  criarTarefa: vi.fn(),
  concluirTarefa: vi.fn(),
  listarHistorico: vi.fn(),
  iniciarFoco: vi.fn(),
  pausarFoco: vi.fn(),
  retomarFoco: vi.fn(),
  encerrarFoco: vi.fn(),
  obterHoje: vi.fn(),
  criarCompromisso: vi.fn(),
  removerCompromisso: vi.fn(),
  obterSessaoAtiva: vi.fn().mockResolvedValue({ ativa: false, sessao: null }),
  obterRascunhoCaptura: vi.fn().mockResolvedValue(null),
  criarCaptura: vi.fn(),
  editarItemCaptura: vi.fn(),
  manterItemCapturaComoNovo: vi.fn(),
  confirmarInterpretacaoItemCaptura: vi.fn(),
  descartarItemCaptura: vi.fn(),
  confirmarCaptura: vi.fn(),
  descartarCaptura: vi.fn(),
  listarEstudos: vi
    .fn()
    .mockResolvedValue({ itens: [], resumo: { totalSessoes: 0, totalDuracaoMs: 0 } }),
  ErroDaApi: class ErroDaApi extends Error {
    constructor(
      public readonly status: number,
      detalhe: string,
    ) {
      super(detalhe);
    }
  },
}));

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
  window.localStorage.clear();
  document.body.innerHTML = '';
});

function renderizarShell() {
  const cliente = new QueryClient({
    defaultOptions: { queries: { retry: false, staleTime: Number.POSITIVE_INFINITY } },
  });
  return render(
    <QueryClientProvider client={cliente}>
      <AppShell usuario="jnta">
        <h1 className="page-title" tabIndex={-1}>
          Hoje
        </h1>
      </AppShell>
    </QueryClientProvider>,
  );
}

describe('Shell e navegação', () => {
  it('recolhe e expande a navegação mantendo o rótulo/aria-expanded e persistindo a preferência', async () => {
    const user = userEvent.setup();
    renderizarShell();

    const recolher = screen.getByRole('button', { name: 'Recolher navegação' });
    expect(recolher.getAttribute('aria-expanded')).toBe('true');
    expect(recolher.getAttribute('aria-controls')).toBe('navegacao-lateral');
    expect(document.querySelector('.shell')?.classList.contains('shell--recolhida')).toBe(false);

    await user.click(recolher);
    const expandir = screen.getByRole('button', { name: 'Expandir navegação' });
    expect(expandir.getAttribute('aria-expanded')).toBe('false');
    expect(document.querySelector('.shell')?.classList.contains('shell--recolhida')).toBe(true);
    expect(window.localStorage.getItem('orbe.nav.recolhida')).toBe('1');

    await user.click(expandir);
    expect(
      screen.getByRole('button', { name: 'Recolher navegação' }).getAttribute('aria-expanded'),
    ).toBe('true');
    expect(document.querySelector('.shell')?.classList.contains('shell--recolhida')).toBe(false);
    expect(window.localStorage.getItem('orbe.nav.recolhida')).toBe('0');
  });

  it('atalho C abre a captura fora de campo e é ignorado dentro de input', async () => {
    const user = userEvent.setup();
    renderizarShell();

    const input = document.createElement('input');
    document.body.appendChild(input);
    input.focus();
    await user.keyboard('c');
    expect(document.querySelector('dialog')?.hasAttribute('open')).toBe(false);
    input.remove();

    await user.keyboard('c');
    await waitFor(() => {
      expect(document.querySelector('dialog')?.hasAttribute('open')).toBe(true);
    });
  });
});
