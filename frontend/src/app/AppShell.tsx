import { useCallback, useEffect, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link, useNavigate, useRouterState } from '@tanstack/react-router';
import { sair } from '../api/cliente';
import type { SessaoUsuario } from '../api/modelos';
import {
  Alerta,
  Botao,
  IconeHoje,
  IconeMais,
  IconePainel,
  IconeSair,
  IconeTarefas,
  MarcaOrbe,
} from '../design-system/componentes';
import { DialogoCaptura } from '../modules/capture/DialogoCaptura';
import { badgeDoRascunho } from '../modules/capture/logica';
import { chaves, opcoesRascunhoCaptura } from './consultas';
import { IndicadorDeFoco } from './IndicadorDeFoco';
import { mensagemDeErro } from './foco/duracao';

interface Props {
  usuario: string | null;
  children: ReactNode;
}

const CHAVE_PREFERENCIA = 'orbe.nav.recolhida';

function lerPreferencia(): boolean {
  try {
    return window.localStorage.getItem(CHAVE_PREFERENCIA) === '1';
  } catch {
    return false;
  }
}

export function AppShell({ usuario, children }: Props) {
  const cliente = useQueryClient();
  const navegar = useNavigate();
  const caminho = useRouterState({ select: (estado) => estado.location.pathname });
  const [recolhida, setRecolhida] = useState<boolean>(lerPreferencia);
  const [capturaAberta, setCapturaAberta] = useState(false);
  const [anuncioCaptura, setAnuncioCaptura] = useState('');
  const rascunhoCaptura = useQuery(opcoesRascunhoCaptura);
  const botaoCapturaRef = useRef<HTMLButtonElement>(null);
  const origemCapturaRef = useRef<HTMLElement | null>(null);
  const estavaComCapturaAbertaRef = useRef(false);

  const abrirCaptura = useCallback(() => {
    const ativo = document.activeElement;
    origemCapturaRef.current =
      ativo instanceof HTMLElement && ativo !== document.body && ativo !== document.documentElement
        ? ativo
        : null;
    setCapturaAberta(true);
  }, []);

  const fecharCaptura = useCallback(() => {
    setCapturaAberta(false);
  }, []);

  const anunciarCaptura = useCallback((mensagem: string) => {
    setAnuncioCaptura(mensagem);
  }, []);

  useEffect(() => {
    function aoTeclarForaDeCampo(evento: KeyboardEvent) {
      if (evento.defaultPrevented || evento.repeat) return;
      if (evento.key.toLowerCase() !== 'c' || evento.ctrlKey || evento.metaKey || evento.altKey) {
        return;
      }
      if (document.querySelector('dialog[open]') !== null) return;
      const alvo = evento.target;
      if (alvo instanceof HTMLElement) {
        if (alvo.isContentEditable) return;
        const tag = alvo.tagName;
        if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return;
        if (alvo.closest('[contenteditable="true"], dialog') !== null) return;
      }
      evento.preventDefault();
      abrirCaptura();
    }
    document.addEventListener('keydown', aoTeclarForaDeCampo);
    return () => document.removeEventListener('keydown', aoTeclarForaDeCampo);
  }, [abrirCaptura]);

  useEffect(() => {
    if (capturaAberta) {
      estavaComCapturaAbertaRef.current = true;
      return undefined;
    }
    if (!estavaComCapturaAbertaRef.current) return undefined;
    estavaComCapturaAbertaRef.current = false;
    const id = window.setTimeout(() => {
      const origem = origemCapturaRef.current;
      if (
        origem !== null &&
        document.contains(origem) &&
        !(origem instanceof HTMLButtonElement && origem.disabled) &&
        origem.offsetParent !== null
      ) {
        origem.focus();
      } else {
        botaoCapturaRef.current?.focus();
      }
      origemCapturaRef.current = null;
    }, 0);
    return () => window.clearTimeout(id);
  }, [capturaAberta]);

  const logout = useMutation({
    mutationFn: sair,
    onSuccess: () => {
      cliente.clear();
      cliente.setQueryData<SessaoUsuario>(chaves.sessao, {
        autenticado: false,
        usuario: null,
      });
      void navegar({ to: '/login', replace: true });
    },
  });

  function alternarNavegacao() {
    const proxima = !recolhida;
    setRecolhida(proxima);
    try {
      window.localStorage.setItem(CHAVE_PREFERENCIA, proxima ? '1' : '0');
    } catch {
      // Armazenamento local indisponível: mantém a preferência só na sessão atual.
    }
  }

  const caminhoAtivoHoje = caminho === '/';
  const caminhoAtivoTasks = caminho === '/tasks';
  const badgeCaptura = badgeDoRascunho(rascunhoCaptura.data ?? null);

  return (
    <div
      className={recolhida ? 'shell shell--recolhida' : 'shell'}
      data-orbe="global"
      data-density="operational"
    >
      <a className="skip-link" href="#conteudo">
        Pular para o conteúdo
      </a>
      <aside className="shell__aside" aria-label="Navegação e foco">
        <div className="shell__topo">
          <Link to="/" className="shell__marca" aria-label="Orbe — Hoje">
            <MarcaOrbe />
          </Link>
          <button
            type="button"
            className="orbe-icon-button shell__recolher"
            onClick={alternarNavegacao}
            aria-expanded={!recolhida}
            aria-label={recolhida ? 'Expandir navegação' : 'Recolher navegação'}
          >
            <IconePainel />
          </button>
        </div>

        <button
          ref={botaoCapturaRef}
          type="button"
          className="orbe-button orbe-button--primario shell__captura"
          onClick={abrirCaptura}
          title="Atalho: C (fora de campos de texto)"
          aria-keyshortcuts="C"
        >
          <IconeMais />
          <span className="shell__captura-texto">Capturar</span>
          {badgeCaptura === '' ? (
            <kbd className="kbd" aria-hidden="true">
              C
            </kbd>
          ) : (
            <>
              <span className="captura-badge">{badgeCaptura}</span>
              <span className="sr-only">Atalho C</span>
            </>
          )}
        </button>

        <nav className="shell__nav" aria-label="Navegação principal">
          <Link
            to="/"
            className={caminhoAtivoHoje ? 'shell__link shell__link--ativo' : 'shell__link'}
            aria-label="Hoje"
            aria-current={caminhoAtivoHoje ? 'page' : undefined}
          >
            <IconeHoje />
            <span className="shell__link-texto">Hoje</span>
          </Link>
          <Link
            to="/tasks"
            className={caminhoAtivoTasks ? 'shell__link shell__link--ativo' : 'shell__link'}
            aria-label="Tasks"
            aria-current={caminhoAtivoTasks ? 'page' : undefined}
          >
            <IconeTarefas />
            <span className="shell__link-texto">Tasks</span>
          </Link>
        </nav>

        <IndicadorDeFoco />

        <div className="shell__rodape">
          <span className="shell__usuario">{usuario ?? 'Sessão ativa'}</span>
          <Botao
            variante="secundario"
            onClick={() => logout.mutate()}
            disabled={logout.isPending}
            aria-label="Sair da conta"
          >
            <IconeSair />
            {logout.isPending ? 'Saindo…' : 'Sair'}
          </Botao>
          {logout.isError ? <Alerta>{mensagemDeErro(logout.error)}</Alerta> : null}
        </div>
      </aside>

      <main id="conteudo" className="shell__main" tabIndex={-1}>
        {children}
      </main>

      <DialogoCaptura
        aberto={capturaAberta}
        aoFechar={fecharCaptura}
        aoAnunciar={anunciarCaptura}
      />
      <p id="anuncio-captura" className="sr-only" role="status" aria-live="polite">
        {anuncioCaptura}
      </p>
    </div>
  );
}
