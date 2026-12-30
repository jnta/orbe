import { useRef, useState } from 'react';
import type { FormEvent } from 'react';
import type {
  Compromisso,
  CriarCompromissoEntrada,
  Descoberta,
  IndicadoresHoje,
} from '../../api/modelos';
import { mensagemDeErro } from '../../app/foco/duracao';
import {
  Alerta,
  Botao,
  EstadoVazio,
  IconeLixeira,
  IconeLivro,
  IconeMais,
  IconeX,
} from '../../design-system/componentes';
import { descreverDescoberta, formatarDiaMes, formatarMinutos, rotuloSemana } from './formato';

export function CartaoDescoberta({ descoberta }: { descoberta: Descoberta }) {
  const [aberto, setAberto] = useState(false);
  const texto = descreverDescoberta(descoberta);
  const registros = [...descoberta.registros].sort(
    (a, b) => a.dia.localeCompare(b.dia) || a.semana.localeCompare(b.semana),
  );

  return (
    <section className="orbe-card sinal-card" aria-labelledby="sinal-titulo">
      <div className="sinal-card__topo">
        <p className="sinal-card__marca">
          <img src="/brand/sinal.svg" alt="" aria-hidden="true" />
          Orbe · Sinal
        </p>
      </div>
      <h2 id="sinal-titulo" className="sinal-card__titulo">
        {texto.titulo}
      </h2>
      <p className="sinal-card__meta">
        Período: {texto.periodo} · Comparação: {texto.comparacao} (
        {formatarMinutos(descoberta.totalComparacaoMs)}) · Total:{' '}
        {formatarMinutos(descoberta.totalPeriodoMs)}
      </p>
      <p className="sinal-card__nota">{texto.nota}</p>
      <div className="acoes-linha">
        <button
          type="button"
          className="orbe-button orbe-button--secundario"
          aria-expanded={aberto}
          aria-controls="registros-descoberta"
          onClick={() => setAberto((valor) => !valor)}
        >
          {aberto ? <IconeX /> : <IconeLivro />}
          {aberto ? 'Fechar registros' : 'Abrir registros'}
        </button>
      </div>
      {aberto ? (
        <div className="registros" id="registros-descoberta">
          <table className="tabela">
            <caption>
              Registros de origem · {texto.periodo} (atual) e {texto.comparacao} (anterior)
            </caption>
            <thead>
              <tr>
                <th scope="col">Dia</th>
                <th scope="col">Semana</th>
                <th scope="col">Tempo de foco</th>
              </tr>
            </thead>
            <tbody>
              {registros.map((registro) => (
                <tr key={`${registro.semana}-${registro.dia}`}>
                  <th scope="row">{formatarDiaMes(registro.dia)}</th>
                  <td>{rotuloSemana(registro.semana)}</td>
                  <td>{formatarMinutos(registro.duracaoMs)}</td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr>
                <th scope="row" colSpan={2}>
                  Total de {texto.periodo} (atual)
                </th>
                <td>{formatarMinutos(descoberta.totalPeriodoMs)}</td>
              </tr>
              <tr>
                <th scope="row" colSpan={2}>
                  Total de {texto.comparacao} (anterior)
                </th>
                <td>{formatarMinutos(descoberta.totalComparacaoMs)}</td>
              </tr>
            </tfoot>
          </table>
          <p className="sinal-card__meta">
            Dias com registro: {descoberta.diasComRegistroPeriodo} na semana atual ·{' '}
            {descoberta.diasComRegistroComparacao} na anterior.
          </p>
          <p className="sinal-card__nota">{texto.nota} Fonte: sessões de foco.</p>
        </div>
      ) : null}
    </section>
  );
}

interface IndicadoresProps {
  indicadores: IndicadoresHoje;
  compromissos: Compromisso[];
}

interface CartaoIndicadorProps {
  rotulo: string;
  valor: string;
  semRegistro: boolean;
  legenda: string;
  periodo: string;
}

function CartaoIndicador({ rotulo, valor, semRegistro, legenda, periodo }: CartaoIndicadorProps) {
  return (
    <article className="indicador">
      <h3 className="indicador__rotulo">{rotulo}</h3>
      <p
        className={
          semRegistro ? 'indicador__valor indicador__valor--sem-registro' : 'indicador__valor'
        }
      >
        {semRegistro ? 'Sem registro' : valor}
      </p>
      <p className="indicador__legenda">{legenda}</p>
      <p className="indicador__periodo">{periodo}</p>
    </article>
  );
}

export function IndicadoresHoje({ indicadores, compromissos }: IndicadoresProps) {
  const focoMs = indicadores.focoTrabalhadoMs;
  const focoSemRegistro = focoMs === null;
  const focoLegenda = focoSemRegistro
    ? 'Dado indisponível nas sessões de foco.'
    : focoMs === 0
      ? 'Nenhuma sessão registrada hoje.'
      : 'Realizado · pausas descontadas.';

  const reservadoMs = indicadores.tempoReservadoMs;
  const reservadoSemRegistro = reservadoMs === null;
  const comDuracao = compromissos.filter((compromisso) => compromisso.fim !== null).length;
  const semDuracao = indicadores.compromissosSemDuracao;
  let reservadoLegenda: string;
  if (reservadoSemRegistro) {
    reservadoLegenda = 'Agenda indisponível para o cálculo do tempo reservado.';
  } else if (reservadoMs === 0) {
    reservadoLegenda = 'Nenhum compromisso com duração hoje.';
  } else {
    reservadoLegenda = `${comDuracao} ${comDuracao === 1 ? 'compromisso' : 'compromissos'} no dia.`;
  }
  if (!reservadoSemRegistro && semDuracao > 0) {
    reservadoLegenda += ` ${semDuracao} ${
      semDuracao === 1 ? 'compromisso sem duração não entra' : 'compromissos sem duração não entram'
    } no total.`;
  }

  const concluidas = indicadores.tarefasConcluidasHoje;
  const concluidasSemRegistro = concluidas === null;
  const concluidasLegenda = concluidasSemRegistro
    ? 'Dado indisponível nas tarefas.'
    : concluidas === 0
      ? 'Nenhuma tarefa concluída hoje.'
      : `${concluidas} ${concluidas === 1 ? 'tarefa concluída' : 'tarefas concluídas'} hoje.`;

  return (
    <section className="indicadores" aria-label="Indicadores de hoje">
      <CartaoIndicador
        rotulo="Tempo de foco hoje"
        valor={formatarMinutos(focoMs ?? 0)}
        semRegistro={focoSemRegistro}
        legenda={focoLegenda}
        periodo="Hoje · realizado"
      />
      <CartaoIndicador
        rotulo="Tempo reservado na agenda"
        valor={formatarMinutos(reservadoMs ?? 0)}
        semRegistro={reservadoSemRegistro}
        legenda={reservadoLegenda}
        periodo="Hoje · reservado"
      />
      <CartaoIndicador
        rotulo="Tarefas concluídas"
        valor={String(concluidas ?? 0)}
        semRegistro={concluidasSemRegistro}
        legenda={concluidasLegenda}
        periodo="Hoje"
      />
    </section>
  );
}

interface ListaCompromissosProps {
  compromissos: Compromisso[];
  aoRemover: (compromisso: Compromisso) => void;
  remocaoPendente: boolean;
}

export function ListaCompromissos({
  compromissos,
  aoRemover,
  remocaoPendente,
}: ListaCompromissosProps) {
  if (compromissos.length === 0) {
    return <EstadoVazio descricao="Nenhum compromisso cadastrado para hoje." />;
  }
  return (
    <ul className="agenda-lista">
      {compromissos.map((compromisso) => {
        const intervalo =
          compromisso.fim !== null
            ? `${compromisso.inicio}–${compromisso.fim}`
            : compromisso.inicio;
        return (
          <li key={compromisso.id} className="agenda-item">
            <p className="agenda-item__hora">{intervalo}</p>
            <div className="agenda-item__info">
              <p className="agenda-item__titulo">{compromisso.titulo}</p>
              <p className="agenda-item__meta">
                {compromisso.fim !== null
                  ? 'Início e fim informados'
                  : 'Fim não informado · fica fora do tempo reservado'}
              </p>
            </div>
            <Botao
              variante="secundario"
              onClick={() => aoRemover(compromisso)}
              disabled={remocaoPendente}
              aria-label={`Remover compromisso: ${compromisso.titulo}`}
            >
              <IconeLixeira />
              Remover
            </Botao>
          </li>
        );
      })}
    </ul>
  );
}

interface FormularioCompromissoProps {
  aoCriar: (entrada: CriarCompromissoEntrada) => Promise<void>;
  aoAnunciar: (mensagem: string) => void;
}

const FORMATO_HORA = /^([01]\d|2[0-3]):[0-5]\d$/;

export function FormularioCompromisso({ aoCriar, aoAnunciar }: FormularioCompromissoProps) {
  const [titulo, setTitulo] = useState('');
  const [inicio, setInicio] = useState('');
  const [fim, setFim] = useState('');
  const [erroMensagem, setErroMensagem] = useState<string | null>(null);
  const [camposInvalidos, setCamposInvalidos] = useState<string[]>([]);
  const [enviando, setEnviando] = useState(false);
  const tituloRef = useRef<HTMLInputElement>(null);
  const inicioRef = useRef<HTMLInputElement>(null);
  const fimRef = useRef<HTMLInputElement>(null);

  async function aoSubmeter(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (enviando) return;

    const mensagens: string[] = [];
    const invalidos: string[] = [];
    let primeiroInvalido: HTMLInputElement | null = null;
    const tituloLimpo = titulo.trim();
    if (tituloLimpo.length === 0) {
      mensagens.push('Informe o título do compromisso.');
      invalidos.push('titulo');
      primeiroInvalido ??= tituloRef.current;
    } else if (tituloLimpo.length > 120) {
      mensagens.push('O título do compromisso deve ter no máximo 120 caracteres.');
      invalidos.push('titulo');
      primeiroInvalido ??= tituloRef.current;
    }
    if (inicio.length === 0) {
      mensagens.push('Informe o horário de início.');
      invalidos.push('inicio');
      primeiroInvalido ??= inicioRef.current;
    } else if (!FORMATO_HORA.test(inicio)) {
      mensagens.push('Informe o início no formato HH:mm.');
      invalidos.push('inicio');
      primeiroInvalido ??= inicioRef.current;
    }
    if (fim.length > 0) {
      if (!FORMATO_HORA.test(fim)) {
        mensagens.push('Informe o fim no formato HH:mm.');
        invalidos.push('fim');
        primeiroInvalido ??= fimRef.current;
      } else if (FORMATO_HORA.test(inicio) && fim <= inicio) {
        mensagens.push('O fim deve ser posterior ao início.');
        invalidos.push('fim');
        primeiroInvalido ??= fimRef.current;
      }
    }
    if (mensagens.length > 0) {
      setErroMensagem(mensagens.join(' '));
      setCamposInvalidos(invalidos);
      primeiroInvalido?.focus();
      return;
    }

    setErroMensagem(null);
    setCamposInvalidos([]);
    setEnviando(true);
    try {
      await aoCriar({ titulo: tituloLimpo, inicio, fim: fim.length > 0 ? fim : null });
      setTitulo('');
      setInicio('');
      setFim('');
      aoAnunciar(`Compromisso “${tituloLimpo}” adicionado.`);
      tituloRef.current?.focus();
    } catch (erro) {
      setErroMensagem(mensagemDeErro(erro));
      setCamposInvalidos([]);
      tituloRef.current?.focus();
    } finally {
      setEnviando(false);
    }
  }

  const descritoPor = erroMensagem !== null ? 'erro-compromisso' : undefined;
  const descreverCampo = (campo: string): string | undefined => {
    const ids: string[] = [];
    if (camposInvalidos.includes(campo)) ids.push('erro-compromisso');
    else if (descritoPor !== undefined) ids.push(descritoPor);
    return ids.length > 0 ? ids.join(' ') : undefined;
  };

  return (
    <form
      className="agenda-form"
      onSubmit={(evento) => {
        void aoSubmeter(evento);
      }}
      noValidate
      aria-labelledby="titulo-adicionar-compromisso"
    >
      <h3 id="titulo-adicionar-compromisso" className="section-title">
        Adicionar compromisso
      </h3>
      <div className="agenda-form__linha">
        <div className="orbe-field">
          <label htmlFor="compromisso-titulo">Título</label>
          <input
            ref={tituloRef}
            id="compromisso-titulo"
            name="titulo"
            type="text"
            maxLength={120}
            autoComplete="off"
            required
            value={titulo}
            onChange={(evento) => setTitulo(evento.target.value)}
            aria-invalid={camposInvalidos.includes('titulo') ? true : undefined}
            aria-describedby={descreverCampo('titulo')}
          />
        </div>
        <div className="orbe-field">
          <label htmlFor="compromisso-inicio">Início</label>
          <input
            ref={inicioRef}
            id="compromisso-inicio"
            name="inicio"
            type="time"
            required
            value={inicio}
            onChange={(evento) => setInicio(evento.target.value)}
            aria-invalid={camposInvalidos.includes('inicio') ? true : undefined}
            aria-describedby={descreverCampo('inicio')}
          />
        </div>
        <div className="orbe-field">
          <label htmlFor="compromisso-fim">Fim (opcional)</label>
          <input
            ref={fimRef}
            id="compromisso-fim"
            name="fim"
            type="time"
            value={fim}
            onChange={(evento) => setFim(evento.target.value)}
            aria-invalid={camposInvalidos.includes('fim') ? true : undefined}
            aria-describedby={descreverCampo('fim')}
          />
        </div>
      </div>
      <p className="field-hint">
        O fim é opcional; sem fim, o compromisso aparece na agenda mas não entra no tempo reservado.
      </p>
      {erroMensagem !== null ? <Alerta id="erro-compromisso">{erroMensagem}</Alerta> : null}
      <div className="acoes-linha">
        <Botao type="submit" disabled={enviando}>
          <IconeMais />
          {enviando ? 'Adicionando…' : 'Adicionar'}
        </Botao>
      </div>
    </form>
  );
}
