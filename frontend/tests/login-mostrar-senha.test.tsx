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

describe('Login — mostrar/ocultar senha', () => {
  it('alterna password ⇄ text pelo botão, preservando valor e foco, com nome/estado acessíveis', async () => {
    const user = userEvent.setup();
    renderizarLogin();

    const senha = screen.getByLabelText('Senha');
    const botaoMostrar = screen.getByRole('button', { name: 'Mostrar senha' });

    expect(senha.getAttribute('type')).toBe('password');
    expect(botaoMostrar.getAttribute('type')).toBe('button');
    expect(botaoMostrar.getAttribute('aria-pressed')).toBe('false');
    expect(botaoMostrar.getAttribute('aria-controls')).toBe('login-senha');
    expect(botaoMostrar.querySelector('svg')?.getAttribute('aria-hidden')).toBe('true');

    await user.type(senha, 'segredo-forte');
    await user.click(botaoMostrar);

    expect(senha.getAttribute('type')).toBe('text');
    expect((senha as HTMLInputElement).value).toBe('segredo-forte');
    expect(document.activeElement).toBe(botaoMostrar);

    const botaoOcultar = screen.getByRole('button', { name: 'Ocultar senha' });
    expect(botaoOcultar).toBe(botaoMostrar);
    expect(botaoOcultar.getAttribute('aria-pressed')).toBe('true');
    expect(botaoOcultar.querySelector('svg')?.getAttribute('aria-hidden')).toBe('true');

    await user.click(botaoOcultar);

    expect(senha.getAttribute('type')).toBe('password');
    expect((senha as HTMLInputElement).value).toBe('segredo-forte');
    expect(document.activeElement).toBe(botaoOcultar);
    expect(screen.getByRole('button', { name: 'Mostrar senha' }).getAttribute('aria-pressed')).toBe(
      'false',
    );
  });

  it('funciona por teclado: Tab alcança o botão, Enter e Espaço alternam sem submeter o formulário', async () => {
    const user = userEvent.setup();
    renderizarLogin();

    const usuario = screen.getByLabelText('Usuário');
    const senha = screen.getByLabelText('Senha');
    await user.type(usuario, 'jnta');
    await user.type(senha, 'segredo-teclado');

    usuario.focus();
    await user.tab();
    expect(document.activeElement).toBe(senha);
    await user.tab();

    const botaoMostrar = screen.getByRole('button', { name: 'Mostrar senha' });
    expect(document.activeElement).toBe(botaoMostrar);

    await user.keyboard('{Enter}');
    const botaoOcultar = screen.getByRole('button', { name: 'Ocultar senha' });
    expect(document.activeElement).toBe(botaoOcultar);
    expect(senha.getAttribute('type')).toBe('text');
    expect((senha as HTMLInputElement).value).toBe('segredo-teclado');
    expect(botaoOcultar.getAttribute('aria-pressed')).toBe('true');
    expect(screen.queryByRole('alert')).toBeNull();

    await user.keyboard(' ');
    const botaoMostrarDeNovo = screen.getByRole('button', { name: 'Mostrar senha' });
    expect(document.activeElement).toBe(botaoMostrarDeNovo);
    expect(senha.getAttribute('type')).toBe('password');
    expect((senha as HTMLInputElement).value).toBe('segredo-teclado');
    expect(botaoMostrarDeNovo.getAttribute('aria-pressed')).toBe('false');
    expect(screen.queryByRole('alert')).toBeNull();
  });
});
