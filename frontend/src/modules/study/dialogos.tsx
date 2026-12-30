import { useLayoutEffect, useRef } from 'react';
import type { FormEvent, KeyboardEvent, ReactNode } from 'react';
import type {
  DecisaoConclusao,
  DificuldadeEstudo,
  EncerrarSessaoEstudoEntrada,
  ItemEstudo,
} from '../../api/modelos';
import { formatarCronometro } from '../../app/foco/duracao';
import {
  Alerta,
  Botao,
  BotaoIcone,
  IconeCheck,
  IconePlay,
  IconeX,
} from '../../design-system/componentes';
import {
  formatarDataIso,
  formatarDataRevisao,
  minutosInteiros,
  sugerirRevisaoMaisSeteDias,
} from './formato';

interface DialogoBaseProps {
  tituloId: string;
  descricaoId: string;
  eyebrow: string;
  titulo: string;
  aoFechar: () => void;
  fechandoBloqueado?: boolean | undefined;
  children: ReactNode;
  rodape: ReactNode;
}

function DialogoBase({
  tituloId,
  descricaoId,
  eyebrow,
  titulo,
  aoFechar,
  fechandoBloqueado = false,
  children,
  rodape,
}: DialogoBaseProps) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const tituloRef = useRef<HTMLHeadingElement>(null);

  useLayoutEffect(() => {
    const dialogo = dialogRef.current;
    if (dialogo === null) return undefined;
    if (!dialogo.open) {
      dialogo.showModal();
    }
    const id = window.setTimeout(() => tituloRef.current?.focus(), 0);
    return () => {
      window.clearTimeout(id);
      if (dialogo.open) dialogo.close();
    };
  }, []);

  function aoTeclar(evento: KeyboardEvent<HTMLDialogElement>) {
    if (evento.key !== 'Tab' || dialogRef.current === null) return;
    const focaveis = Array.from(
      dialogRef.current.querySelectorAll<HTMLElement>(
        'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
      ),
    );
    if (focaveis.length === 0) return;
    const primeiro = focaveis[0];
    const ultimo = focaveis[focaveis.length - 1];
    if (primeiro === undefined || ultimo === undefined) return;
    const ativo = document.activeElement;
    if (evento.shiftKey && (ativo === primeiro || !dialogRef.current.contains(ativo))) {
      evento.preventDefault();
      ultimo.focus();
    } else if (!evento.shiftKey && (ativo === ultimo || !dialogRef.current.contains(ativo))) {
      evento.preventDefault();
      primeiro.focus();
    }
  }

  return (
    <dialog
      ref={dialogRef}
      className="orbe-dialog dialogo-estudo"
      data-orbe="learn"
      data-density="immersive"
      aria-labelledby={tituloId}
      aria-describedby={descricaoId}
      onCancel={(evento) => {
        evento.preventDefault();
        if (!fechandoBloqueado) aoFechar();
      }}
      onKeyDown={aoTeclar}
    >
      <div className="dialogo__cabecalho">
        <div>
          <p className="eyebrow">{eyebrow}</p>
          <h2 id={tituloId} ref={tituloRef} tabIndex={-1}>
            {titulo}
          </h2>
        </div>
        <BotaoIcone rotulo="Fechar" onClick={aoFechar} disabled={fechandoBloqueado} title="Fechar">
          <IconeX />
        </BotaoIcone>
      </div>
      <p id={descricaoId} className="sr-only">
        {titulo}
      </p>
      <div className="dialogo__corpo">{children}</div>
      {rodape}
    </dialog>
  );
}

interface DialogoConflitoFocoProps {
  aberto: boolean;
  focoTitulo: string;
  itemTitulo: string;
  aoContinuar: () => void;
  aoEncerrarEIniciar: () => void;
  pendente: boolean;
  erro: string | null;
}

export function DialogoConflitoFoco({
  aberto,
  focoTitulo,
  itemTitulo,
  aoContinuar,
  aoEncerrarEIniciar,
  pendente,
  erro,
}: DialogoConflitoFocoProps) {
  if (!aberto) return null;
  return (
    <DialogoBase
      tituloId="foco-titulo"
      descricaoId="foco-descricao"
      eyebrow="Estudos · foco em andamento"
      titulo="Já existe um foco em andamento"
      aoFechar={aoContinuar}
      fechandoBloqueado={pendente}
      rodape={
        <div className="dialogo__rodape">
          <Botao
            variante="secundario"
            className="dialogo__descartar"
            onClick={aoContinuar}
            disabled={pendente}
          >
            Continuar foco atual
          </Botao>
          <div className="dialogo__rodape-acoes">
            <Botao
              variante="primario"
              className="dialogo__principal"
              onClick={aoEncerrarEIniciar}
              disabled={pendente}
            >
              <IconePlay />
              {pendente ? 'Iniciando…' : 'Encerrar e iniciar estudo'}
            </Botao>
          </div>
        </div>
      }
    >
      <p className="section-hint">
        “{focoTitulo}” está em foco agora. Para iniciar uma sessão de estudo em “{itemTitulo}”,
        encerre o foco atual — a tarefa continua aberta — ou continue no foco atual.
      </p>
      {erro !== null ? <Alerta>{erro}</Alerta> : null}
    </DialogoBase>
  );
}

interface DialogoEstudoOcupadoProps {
  aberto: boolean;
  tituloAtual: string;
  aoContinuar: () => void;
  aoIrParaSessao: () => void;
}

export function DialogoEstudoOcupado({
  aberto,
  tituloAtual,
  aoContinuar,
  aoIrParaSessao,
}: DialogoEstudoOcupadoProps) {
  if (!aberto) return null;
  return (
    <DialogoBase
      tituloId="sessao-ocupada-titulo"
      descricaoId="sessao-ocupada-descricao"
      eyebrow="Estudos · foco em andamento"
      titulo="Já existe uma sessão de estudo em andamento"
      aoFechar={aoContinuar}
      rodape={
        <div className="dialogo__rodape">
          <Botao variante="secundario" className="dialogo__descartar" onClick={aoContinuar}>
            Continuar na atual
          </Botao>
          <div className="dialogo__rodape-acoes">
            <Botao variante="primario" className="dialogo__principal" onClick={aoIrParaSessao}>
              <IconePlay />
              Ir para a sessão
            </Botao>
          </div>
        </div>
      }
    >
      <p className="section-hint">
        “{tituloAtual}” está em foco. Encerre essa sessão antes de iniciar outra; o Orbe mantém uma
        sessão de estudo por vez.
      </p>
    </DialogoBase>
  );
}

interface DialogoEncerrarSessaoProps {
  aberto: boolean;
  item: ItemEstudo;
  tempoCongeladoMs: number;
  aoCancelar: () => void;
  aoConfirmar: (entrada: EncerrarSessaoEstudoEntrada) => void;
  pendente: boolean;
  erro: string | null;
}

function decisaoDoSelect(valor: string): DecisaoConclusao {
  if (valor === 'concluir') return 'concluir';
  if (valor === 'continua') return 'continua';
  return 'nao_informar';
}

function dificuldadeDoSelect(valor: string): DificuldadeEstudo | null {
  if (valor === 'tranquila') return 'tranquila';
  if (valor === 'alguma_dificuldade') return 'alguma_dificuldade';
  if (valor === 'dificil') return 'dificil';
  return null;
}

export function DialogoEncerrarSessao({
  aberto,
  item,
  tempoCongeladoMs,
  aoCancelar,
  aoConfirmar,
  pendente,
  erro,
}: DialogoEncerrarSessaoProps) {
  const decisaoRef = useRef<HTMLSelectElement>(null);
  const dificuldadeRef = useRef<HTMLSelectElement>(null);
  const revisaoRef = useRef<HTMLInputElement>(null);

  if (!aberto) return null;

  const duracaoInsuficiente = tempoCongeladoMs < 60_000;
  const minutos = minutosInteiros(tempoCongeladoMs);
  const sugestao = sugerirRevisaoMaisSeteDias();

  function aoSubmeter(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (duracaoInsuficiente || pendente) return;
    aoConfirmar({
      decisaoConclusao: decisaoDoSelect(decisaoRef.current?.value ?? 'nao_informar'),
      dificuldade: dificuldadeDoSelect(dificuldadeRef.current?.value ?? ''),
      proximaRevisao: (revisaoRef.current?.value ?? '').trim() || null,
    });
  }

  return (
    <DialogoBase
      tituloId="sessao-titulo"
      descricaoId="sessao-descricao"
      eyebrow="Estudos · encerrar sessão"
      titulo="Revisar sessão de estudo"
      aoFechar={aoCancelar}
      fechandoBloqueado={pendente}
      rodape={
        <div className="dialogo__rodape">
          <Botao
            variante="secundario"
            className="dialogo__descartar"
            onClick={aoCancelar}
            disabled={pendente}
          >
            Cancelar
          </Botao>
          <div className="dialogo__rodape-acoes">
            <Botao
              type="submit"
              form="form-encerrar-sessao"
              variante="primario"
              className="dialogo__principal"
              disabled={pendente || duracaoInsuficiente}
            >
              <IconeCheck />
              {pendente ? 'Encerrando…' : 'Salvar e encerrar'}
            </Botao>
          </div>
        </div>
      }
    >
      <p className="field-hint">
        O relógio está congelado enquanto você revisa. Cancelar retoma a sessão.
      </p>
      <div className="captura-original">
        <p className="section-title">{item.titulo}</p>
        <p className="sessao-estudo__timer">{formatarCronometro(tempoCongeladoMs)}</p>
        <p className="field-hint">
          Tempo trabalhado, pausas descontadas: <strong>{minutos} min</strong>.
        </p>
      </div>
      <form id="form-encerrar-sessao" className="form-captura" onSubmit={aoSubmeter} noValidate>
        <div className="orbe-field">
          <label htmlFor="sessao-terminou">A tarefa terminou? (opcional)</label>
          <select id="sessao-terminou" ref={decisaoRef} defaultValue="nao_informar">
            <option value="nao_informar">Não informar</option>
            <option value="concluir">Sim, marcar item como concluído</option>
            <option value="continua">Não, continua na fila</option>
          </select>
        </div>
        <div className="orbe-field">
          <label htmlFor="sessao-dificuldade">Dificuldade (opcional)</label>
          <select id="sessao-dificuldade" ref={dificuldadeRef} defaultValue="">
            <option value="">Não informar</option>
            <option value="tranquila">Tranquila</option>
            <option value="alguma_dificuldade">Alguma dificuldade</option>
            <option value="dificil">Difícil</option>
          </select>
        </div>
        <div className="orbe-field">
          <label htmlFor="sessao-revisao">Próxima revisão (opcional)</label>
          <input
            id="sessao-revisao"
            ref={revisaoRef}
            name="revisao"
            type="date"
            aria-describedby="dica-sessao-revisao"
          />
          <p id="dica-sessao-revisao" className="field-hint">
            Sugestão: {formatarDataIso(sugestao)} (+7 dias). Deixe em branco para não alterar.
            Próxima revisão atual: {formatarDataRevisao(item.proximaRevisao)}. Definir revisão não
            presume domínio.
          </p>
        </div>
        {duracaoInsuficiente ? (
          <Alerta id="erro-tempo-minimo">
            A sessão ainda não completou 1 minuto. Continue estudando para encerrar e registrar.
          </Alerta>
        ) : null}
        {erro !== null ? <Alerta id="erro-encerrar-sessao">{erro}</Alerta> : null}
      </form>
    </DialogoBase>
  );
}
