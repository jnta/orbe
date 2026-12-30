// @vitest-environment jsdom
import { afterEach, describe, expect, it } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { LoginPage } from '../src/modules/auth/LoginPage';

afterEach(cleanup);

function renderizarLogin() {
  const cliente = new QueryClient();
  return render(
    <QueryClientProvider client={cliente}>
      <LoginPage />
    </QueryClientProvider>,
  );
}

describe('Login — validação por campo', () => {
  it('formulário vazio marca os dois campos, anuncia resumo e foca o primeiro inválido', async () => {
    const user = userEvent.setup();
    renderizarLogin();

    await user.click(screen.getByRole('button', { name: 'Entrar' }));

    const alerta = screen.getByRole('alert');
    expect(alerta.textContent).toContain('Informe o usuário. Informe a senha.');
    const usuario = screen.getByLabelText('Usuário');
    const senha = screen.getByLabelText('Senha');
    expect(usuario.getAttribute('aria-invalid')).toBe('true');
    expect(senha.getAttribute('aria-invalid')).toBe('true');
    expect(usuario.getAttribute('aria-describedby')).toBe('erro-login');
    expect(senha.getAttribute('aria-describedby')).toBe('erro-login');
    expect(document.activeElement).toBe(usuario);
  });

  it('só o campo vazio fica inválido e recebe foco; editar limpa o erro', async () => {
    const user = userEvent.setup();
    renderizarLogin();

    const usuario = screen.getByLabelText('Usuário');
    const senha = screen.getByLabelText('Senha');
    await user.type(usuario, 'jnta');
    await user.click(screen.getByRole('button', { name: 'Entrar' }));

    expect(screen.getByRole('alert').textContent).toContain('Informe a senha.');
    expect(usuario.getAttribute('aria-invalid')).toBeNull();
    expect(usuario.getAttribute('aria-describedby')).toBeNull();
    expect(senha.getAttribute('aria-invalid')).toBe('true');
    expect(senha.getAttribute('aria-describedby')).toBe('erro-login');
    expect(document.activeElement).toBe(senha);

    await user.type(senha, 's');
    expect(screen.queryByRole('alert')).toBeNull();
    expect(senha.getAttribute('aria-invalid')).toBeNull();

    await user.clear(usuario);
    await user.click(screen.getByRole('button', { name: 'Entrar' }));

    expect(screen.getByRole('alert').textContent).toContain('Informe o usuário.');
    expect(screen.getByRole('alert').textContent).not.toContain('Informe a senha.');
    expect(usuario.getAttribute('aria-invalid')).toBe('true');
    expect(senha.getAttribute('aria-invalid')).toBeNull();
    expect(document.activeElement).toBe(usuario);
  });
});
