// @vitest-environment jsdom
import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {
  Alerta,
  BlocoErro,
  EstadoCarregando,
  EstadoVazio,
  IconeCheck,
  Selo,
} from '../src/design-system/componentes';

afterEach(cleanup);

describe('componentes do Design System 2.0', () => {
  it('Estado Vazio anuncia "Sem registro" como status acessível sem envolver a ação na região viva', () => {
    render(
      <EstadoVazio
        descricao="Nenhuma tarefa criada ainda."
        acao={<button type="button">Adicionar tarefa</button>}
      />,
    );

    const status = screen.getByRole('status');
    expect(status.textContent).toContain('Sem registro');
    expect(status.textContent).toContain('Nenhuma tarefa criada ainda.');
    expect(status.textContent).not.toContain('Adicionar tarefa');
    expect(screen.getByRole('button', { name: 'Adicionar tarefa' })).toBeTruthy();
  });

  it('Selo identifica o estado por texto e ícone juntos', () => {
    render(<Selo icone={<IconeCheck tamanho="sm" />}>Concluída</Selo>);

    expect(screen.getByText('Concluída')).toBeTruthy();
    expect(document.querySelector('svg[aria-hidden="true"]')).not.toBeNull();
  });

  it('Alerta centraliza o ícone de 16 px e mantém o texto', () => {
    render(<Alerta>Não foi possível salvar.</Alerta>);

    const alerta = screen.getByRole('alert');
    expect(alerta.textContent).toContain('Não foi possível salvar.');
    const icone = alerta.querySelector('svg');
    expect(icone?.getAttribute('aria-hidden')).toBe('true');
    expect(icone?.getAttribute('width')).toBe('16');
    expect(icone?.getAttribute('height')).toBe('16');
  });

  it('EstadoCarregando anuncia status e mantém esqueleto oculto de tecnologia assistiva', () => {
    render(<EstadoCarregando texto="Carregando tarefas…" />);

    expect(screen.getByRole('status').textContent).toContain('Carregando tarefas…');
    expect(document.querySelector('[aria-hidden="true"] .esqueleto')).not.toBeNull();
  });

  it('BlocoErro separa mensagem com role alert e botão de retry acessível', async () => {
    const user = userEvent.setup();
    const tentar = vi.fn();
    render(
      <BlocoErro
        titulo="Não foi possível atualizar Hoje."
        descricao="Verifique a conexão e tente novamente."
        aoTentarNovamente={tentar}
      />,
    );

    const alerta = screen.getByRole('alert');
    expect(alerta.textContent).toContain('Não foi possível atualizar Hoje.');
    expect(alerta.textContent).toContain('Verifique a conexão e tente novamente.');
    expect(alerta.textContent).not.toContain('Tentar novamente');
    expect(alerta.querySelector('svg')?.getAttribute('width')).toBe('20');
    await user.click(screen.getByRole('button', { name: 'Tentar novamente' }));
    expect(tentar).toHaveBeenCalledOnce();
  });
});
