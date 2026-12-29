// @vitest-environment jsdom
import { afterEach, describe, expect, it } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import { EstadoVazio, IconeCheck, Selo } from '../src/design-system/componentes';

afterEach(cleanup);

describe('componentes do Design System 2.0', () => {
  it('Estado Vazio anuncia "Sem registro" como status acessível', () => {
    render(<EstadoVazio descricao="Nenhuma tarefa criada ainda." />);

    const status = screen.getByRole('status');
    expect(status.textContent).toContain('Sem registro');
    expect(status.textContent).toContain('Nenhuma tarefa criada ainda.');
  });

  it('Selo identifica o estado por texto e ícone juntos', () => {
    render(<Selo icone={<IconeCheck />}>Concluída</Selo>);

    expect(screen.getByText('Concluída')).toBeTruthy();
    expect(document.querySelector('svg[aria-hidden="true"]')).not.toBeNull();
  });
});
