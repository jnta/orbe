import { useCallback, useEffect, useRef, useState } from 'react';
import type { ReactNode, RefObject } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link, useNavigate, useRouterState } from '@tanstack/react-router';
import { sair } from '../api/cliente';
import type { SessaoUsuario } from '../api/modelos';
import {
  Alerta,
  Botao,
  BotaoIcone,
  IconeHoje,
  IconeLivro,
  IconeMais,
  IconePainel,
  IconeSair,
  IconeTarefas,
  MarcaOrbe,
  RegiaoViva,
} from '../design-system/componentes';
import { DialogoCaptura } from '../modules/capture/DialogoCaptura';
import { badgeDoRascunho, contarPendentesDeItens } from '../modules/capture/logica';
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
  const [anuncioRota, setAnuncioRota] = useState('');
  const rascunhoCaptura = useQuery(opcoesRascunhoCaptura);
  const capturaAtual = rascunhoCaptura.data ?? null;
  const badgeCaptura = badgeDoRascunho(capturaAtual);
  const pendentesCaptura = capturaAtual === null ? 0 : contarPendentesDeItens(capturaAtual.itens);
  const botaoCapturaDesktopRef = useRef<HTMLButtonElement>(null);
  const botaoCapturaMobileRef = useRef<HTMLButtonElement>(null);
  const origemCapturaRef = useRef<HTMLElement | null>(null);
  const estavaComCapturaAbertaRef = useRef(false);
  const caminhoAnteriorRef = useRef(caminho);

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
        const candidato =
          [botaoCapturaDesktopRef.current, botaoCapturaMobileRef.current].find(
            (botao) => botao !== null && botao.offsetParent !== null,
          ) ?? null;
        candidato?.focus();
      }
      origemCapturaRef.current = null;
    }, 0);
    return () => window.clearTimeout(id);
  }, [capturaAberta]);

  useEffect(() => {
    if (caminhoAnteriorRef.current === caminho) return undefined;
    caminhoAnteriorRef.current = caminho;
    const rotulo =
      caminho === '/'
        ? 'Hoje'
        : caminho === '/tasks'
          ? 'Tasks'
          : caminho === '/estudos'
            ? 'Estudos'
            : 'Página não encontrada';
    setAnuncioRota(`Página ${rotulo}`);
    if (document.querySelector('dialog[open]') !== null) return undefined;
    const id = window.setTimeout(() => {
      const titulo = document.querySelector<HTMLElement>('#conteudo h1');
      if (titulo !== null) {
        if (!titulo.hasAttribute('tabindex')) titulo.tabIndex = -1;
        titulo.focus();
      } else {
        document.getElementById('conteudo')?.focus();
      }
    }, 0);
    return () => window.clearTimeout(id);
  }, [caminho]);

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
  const caminhoAtivoEstudos = caminho === '/estudos';
  const rotuloSair = usuario !== null ? `Sair da conta de ${usuario}` : 'Sair da conta';

  function renderBotaoCaptura(
    ref: RefObject<HTMLButtonElement | null>,
    origem: 'desktop' | 'mobile',
  ) {
    return (
      <Botao
        ref={ref}
        type="button"
        variante="primario"
        className={`shell__captura shell__captura--${origem}`}
        onClick={abrirCaptura}
        title="Capturar (atalho: C fora de campos de texto)"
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
            <span
              className="captura-badge"
              data-pendente={pendentesCaptura > 0 ? 'true' : 'false'}
              aria-hidden="true"
            >
              <span className="captura-badge__texto">{badgeCaptura}</span>
              <span className="captura-badge__contagem">
                {pendentesCaptura > 0 ? pendentesCaptura : '•'}
              </span>
            </span>
            <span className="sr-only">{badgeCaptura}. Atalho C</span>
          </>
        )}
      </Botao>
    );
  }

  function renderMarca() {
    return (
      <Link to="/" className="shell__marca" aria-label="Orbe — ir para Hoje" title="Ir para Hoje">
        <MarcaOrbe />
      </Link>
    );
  }

  function renderNavegacao() {
    return (
      <nav className="shell__nav" aria-label="Navegação principal">
        <Link
          to="/"
          className={caminhoAtivoHoje ? 'shell__link shell__link--ativo' : 'shell__link'}
          aria-label="Hoje"
          aria-current={caminhoAtivoHoje ? 'page' : undefined}
          title="Hoje"
        >
          <IconeHoje />
          <span className="shell__link-texto">Hoje</span>
        </Link>
        <Link
          to="/estudos"
          className={caminhoAtivoEstudos ? 'shell__link shell__link--ativo' : 'shell__link'}
          aria-label="Estudos"
          aria-current={caminhoAtivoEstudos ? 'page' : undefined}
          title="Estudos"
        >
          <IconeLivro />
          <span className="shell__link-texto">Estudos</span>
        </Link>
        <Link
          to="/tasks"
          className={caminhoAtivoTasks ? 'shell__link shell__link--ativo' : 'shell__link'}
          aria-label="Tasks"
          aria-current={caminhoAtivoTasks ? 'page' : undefined}
          title="Tasks"
        >
          <IconeTarefas />
          <span className="shell__link-texto">Tasks</span>
        </Link>
      </nav>
    );
  }

  function renderBotaoSair(mobile: boolean) {
    return (
      <Botao
        variante="secundario"
        className={mobile ? 'shell__logout shell__logout--mobile' : 'shell__logout'}
        onClick={() => logout.mutate()}
        disabled={logout.isPending}
        aria-label={rotuloSair}
        title="Sair"
      >
        <IconeSair />
        <span className="shell__logout-texto">{logout.isPending ? 'Saindo…' : 'Sair'}</span>
      </Botao>
    );
  }

  return (
    <div
      className={recolhida ? 'shell shell--recolhida' : 'shell'}
      data-orbe={caminhoAtivoEstudos ? 'learn' : 'global'}
      data-density="operational"
    >
      <a className="skip-link" href="#conteudo">
        Pular para o conteúdo
      </a>

      <aside id="navegacao-lateral" className="shell__aside" aria-label="Navegação e foco">
        <div className="shell__topo">
          {renderMarca()}
          <BotaoIcone
            rotulo={recolhida ? 'Expandir navegação' : 'Recolher navegação'}
            className="shell__recolher"
            onClick={alternarNavegacao}
            aria-expanded={!recolhida}
            aria-controls="navegacao-lateral"
            title={recolhida ? 'Expandir navegação' : 'Recolher navegação'}
          >
            <IconePainel />
          </BotaoIcone>
        </div>

        {renderBotaoCaptura(botaoCapturaDesktopRef, 'desktop')}
        {renderNavegacao()}
        <IndicadorDeFoco />

        <div className="shell__rodape">
          <span className="shell__usuario" title={usuario ?? undefined}>
            {usuario ?? 'Sessão ativa'}
          </span>
          {renderBotaoSair(false)}
          {logout.isError ? <Alerta>{mensagemDeErro(logout.error)}</Alerta> : null}
        </div>
      </aside>

      <header className="shell__mobile" aria-label="Navegação e foco">
        <div className="shell__mobile-topo">
          <div className="shell__mobile-identidade">
            {renderMarca()}
            <span className="shell__usuario" title={usuario ?? undefined}>
              {usuario ?? 'Sessão ativa'}
            </span>
          </div>
          {renderBotaoCaptura(botaoCapturaMobileRef, 'mobile')}
          {renderBotaoSair(true)}
        </div>
        {renderNavegacao()}
        <IndicadorDeFoco />
        {logout.isError ? <Alerta>{mensagemDeErro(logout.error)}</Alerta> : null}
      </header>

      <main id="conteudo" className="shell__main" tabIndex={-1}>
        {children}
      </main>

      <DialogoCaptura
        aberto={capturaAberta}
        aoFechar={fecharCaptura}
        aoAnunciar={anunciarCaptura}
      />
      <RegiaoViva id="anuncio-captura" mensagem={anuncioCaptura} />
      <RegiaoViva id="anuncio-rota" mensagem={anuncioRota} />
    </div>
  );
}
