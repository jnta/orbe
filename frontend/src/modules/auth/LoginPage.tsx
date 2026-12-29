import { useState } from 'react';
import type { FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { entrar } from '../../api/cliente';
import { chaves } from '../../app/consultas';
import { mensagemDeErro } from '../../app/foco/duracao';
import {
  Alerta,
  Botao,
  IconeOlhoAberto,
  IconeOlhoFechado,
  MarcaOrbe,
} from '../../design-system/componentes';

export function LoginPage() {
  const cliente = useQueryClient();
  const [usuario, setUsuario] = useState('');
  const [senha, setSenha] = useState('');
  const [mostrarSenha, setMostrarSenha] = useState(false);
  const [erroValidacao, setErroValidacao] = useState<string | null>(null);

  const login = useMutation({
    mutationFn: ({ username, password }: { username: string; password: string }) =>
      entrar(username, password),
    onSuccess: (sessao) => {
      setSenha('');
      setErroValidacao(null);
      cliente.setQueryData(chaves.sessao, sessao);
    },
  });

  function aoSubmeter(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    const nomeLimpo = usuario.trim();
    if (nomeLimpo.length === 0 || senha.length === 0) {
      setErroValidacao('Informe usuário e senha.');
      return;
    }
    setErroValidacao(null);
    login.mutate({ username: nomeLimpo, password: senha });
  }

  const erro = erroValidacao ?? (login.isError ? mensagemDeErro(login.error) : null);

  return (
    <div className="login-screen" data-orbe="global" data-density="contemplative">
      <main className="login-card">
        <div className="login-brand">
          <MarcaOrbe grande />
        </div>
        <p className="eyebrow">Acesso pessoal</p>
        <h1 className="page-title">Entrar no Orbe</h1>
        <p className="page__subtitle">Use o usuário provisionado localmente no servidor.</p>
        <form className="login-form" onSubmit={aoSubmeter} noValidate>
          <div className="orbe-field">
            <label htmlFor="login-usuario">Usuário</label>
            <input
              id="login-usuario"
              name="username"
              type="text"
              autoComplete="username"
              value={usuario}
              onChange={(evento) => setUsuario(evento.target.value)}
              aria-invalid={erro !== null ? true : undefined}
              aria-describedby={erro !== null ? 'erro-login' : undefined}
              required
            />
          </div>
          <div className="orbe-field">
            <label htmlFor="login-senha">Senha</label>
            <div className="orbe-field__control">
              <input
                id="login-senha"
                name="password"
                type={mostrarSenha ? 'text' : 'password'}
                autoComplete="current-password"
                value={senha}
                onChange={(evento) => setSenha(evento.target.value)}
                aria-invalid={erro !== null}
                aria-describedby={erro !== null ? 'erro-login' : undefined}
                required
              />
              <button
                type="button"
                className="orbe-icon-button orbe-field__toggle"
                onClick={() => setMostrarSenha((visivel) => !visivel)}
                aria-label={mostrarSenha ? 'Ocultar senha' : 'Mostrar senha'}
                aria-pressed={mostrarSenha}
                aria-controls="login-senha"
              >
                {mostrarSenha ? <IconeOlhoFechado /> : <IconeOlhoAberto />}
              </button>
            </div>
          </div>
          {erro !== null ? <Alerta id="erro-login">{erro}</Alerta> : null}
          <Botao type="submit" disabled={login.isPending}>
            {login.isPending ? 'Entrando…' : 'Entrar'}
          </Botao>
        </form>
      </main>
    </div>
  );
}
