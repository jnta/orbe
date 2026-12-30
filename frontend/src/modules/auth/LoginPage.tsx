import { useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { entrar } from '../../api/cliente';
import { chaves } from '../../app/consultas';
import { mensagemDeErro } from '../../app/foco/duracao';
import { useTituloPagina } from '../../app/titulo';
import {
  Alerta,
  Botao,
  BotaoIcone,
  IconeOlhoAberto,
  IconeOlhoFechado,
  MarcaOrbe,
} from '../../design-system/componentes';

interface ErrosLogin {
  usuario: string | null;
  senha: string | null;
}

const SEM_ERROS: ErrosLogin = { usuario: null, senha: null };

export function LoginPage() {
  useTituloPagina('Entrar');
  const cliente = useQueryClient();
  const [usuario, setUsuario] = useState('');
  const [senha, setSenha] = useState('');
  const [mostrarSenha, setMostrarSenha] = useState(false);
  const [errosCampos, setErrosCampos] = useState<ErrosLogin>(SEM_ERROS);
  const usuarioRef = useRef<HTMLInputElement>(null);
  const senhaRef = useRef<HTMLInputElement>(null);

  const login = useMutation({
    mutationFn: ({ username, password }: { username: string; password: string }) =>
      entrar(username, password),
    onSuccess: (sessao) => {
      setSenha('');
      setErrosCampos(SEM_ERROS);
      cliente.setQueryData(chaves.sessao, sessao);
    },
  });

  function aoSubmeter(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    const nomeLimpo = usuario.trim();
    const erros: ErrosLogin = {
      usuario: nomeLimpo.length === 0 ? 'Informe o usuário.' : null,
      senha: senha.length === 0 ? 'Informe a senha.' : null,
    };
    if (erros.usuario !== null || erros.senha !== null) {
      setErrosCampos(erros);
      if (erros.usuario !== null) usuarioRef.current?.focus();
      else senhaRef.current?.focus();
      return;
    }
    setErrosCampos(SEM_ERROS);
    login.mutate({ username: nomeLimpo, password: senha });
  }

  const erroServidor = login.isError ? mensagemDeErro(login.error) : null;
  const mensagensValidacao = [errosCampos.usuario, errosCampos.senha].filter(
    (mensagem): mensagem is string => mensagem !== null,
  );
  const erroMensagem = mensagensValidacao.length > 0 ? mensagensValidacao.join(' ') : erroServidor;
  const usuarioDescritoPor =
    errosCampos.usuario !== null || erroServidor !== null ? 'erro-login' : undefined;
  const senhaDescritaPor =
    errosCampos.senha !== null || erroServidor !== null ? 'erro-login' : undefined;

  return (
    <div className="login-screen" data-orbe="global" data-density="contemplative">
      <main className="orbe-card login-card">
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
              ref={usuarioRef}
              id="login-usuario"
              name="username"
              type="text"
              autoComplete="username"
              value={usuario}
              onChange={(evento) => {
                setUsuario(evento.target.value);
                if (errosCampos.usuario !== null) {
                  setErrosCampos((atuais) => ({ ...atuais, usuario: null }));
                }
              }}
              aria-invalid={errosCampos.usuario !== null ? true : undefined}
              aria-describedby={usuarioDescritoPor}
              required
            />
          </div>
          <div className="orbe-field">
            <label htmlFor="login-senha">Senha</label>
            <div className="orbe-field__control">
              <input
                ref={senhaRef}
                id="login-senha"
                name="password"
                type={mostrarSenha ? 'text' : 'password'}
                autoComplete="current-password"
                value={senha}
                onChange={(evento) => {
                  setSenha(evento.target.value);
                  if (errosCampos.senha !== null) {
                    setErrosCampos((atuais) => ({ ...atuais, senha: null }));
                  }
                }}
                aria-invalid={errosCampos.senha !== null ? true : undefined}
                aria-describedby={senhaDescritaPor}
                required
              />
              <BotaoIcone
                rotulo={mostrarSenha ? 'Ocultar senha' : 'Mostrar senha'}
                className="orbe-field__toggle"
                onClick={() => setMostrarSenha((visivel) => !visivel)}
                aria-pressed={mostrarSenha}
                aria-controls="login-senha"
              >
                {mostrarSenha ? <IconeOlhoFechado /> : <IconeOlhoAberto />}
              </BotaoIcone>
            </div>
          </div>
          {erroMensagem !== null ? <Alerta id="erro-login">{erroMensagem}</Alerta> : null}
          <Botao type="submit" disabled={login.isPending}>
            {login.isPending ? 'Entrando…' : 'Entrar'}
          </Botao>
        </form>
      </main>
    </div>
  );
}
