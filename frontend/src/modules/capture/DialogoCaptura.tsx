import { useEffect, useRef, useState } from 'react';
import type { FormEvent, KeyboardEvent } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  confirmarCaptura,
  confirmarInterpretacaoItemCaptura,
  criarCaptura,
  descartarCaptura,
  descartarItemCaptura,
  editarItemCaptura,
  manterItemCapturaComoNovo,
} from '../../api/cliente';
import type {
  Captura,
  EditarItemCapturaEntrada,
  ItemCaptura,
  ItemCriado,
  TipoItemCaptura,
} from '../../api/modelos';
import { chaves, opcoesRascunhoCaptura } from '../../app/consultas';
import { mensagemDeErro } from '../../app/foco/duracao';
import {
  Alerta,
  BlocoErro,
  Botao,
  BotaoIcone,
  EstadoCarregando,
  IconeAlerta,
  IconeAtualizar,
  IconeCheck,
  IconeLixeira,
  IconeLivro,
  IconeTarefas,
  IconeX,
  RegiaoViva,
} from '../../design-system/componentes';
import {
  classeBadgeStatus,
  contarPendentesDeItens,
  contarProntos,
  dicaConfirmar,
  erroDoCampo,
  novaChaveIdempotencia,
  rotuloStatus,
  rotuloTipo,
  textoBotaoConfirmar,
} from './logica';

type Etapa =
  'carregando' | 'erroCarregamento' | 'escrever' | 'interpretando' | 'revisar' | 'confirmado';

type AcaoPendente = 'criar' | 'confirmar' | 'descartar' | 'item' | null;

interface ResultadoConfirmacao {
  criados: ItemCriado[];
  restante: Captura | null;
}

interface Props {
  aberto: boolean;
  aoFechar: () => void;
  aoAnunciar: (mensagem: string) => void;
}

function mesclarAvaliacoes(local: Captura, servidor: Captura): Captura {
  const locais = new Map(local.itens.map((item) => [item.id, item]));
  const itens = servidor.itens.map((servidorItem) => {
    const localItem = locais.get(servidorItem.id);
    if (localItem === undefined) return servidorItem;
    return {
      ...localItem,
      status: servidorItem.status,
      motivo: servidorItem.motivo,
      erros: servidorItem.erros,
      forcarNovo: servidorItem.forcarNovo,
      ambiguidadeResolvida: servidorItem.ambiguidadeResolvida,
      origemAmbigua: servidorItem.origemAmbigua,
      ordem: servidorItem.ordem,
      trecho: servidorItem.trecho,
    };
  });
  return { ...local, ...servidor, itens };
}

function tituloEtapa(etapa: Etapa): string {
  switch (etapa) {
    case 'carregando':
    case 'erroCarregamento':
      return 'Captura rápida';
    case 'escrever':
      return 'Captura rápida';
    case 'interpretando':
      return 'Interpretando…';
    case 'revisar':
      return 'Revisar itens';
    case 'confirmado':
      return 'Itens confirmados';
  }
}

export function DialogoCaptura({ aberto, aoFechar, aoAnunciar }: Props) {
  const cliente = useQueryClient();
  const rascunho = useQuery(opcoesRascunhoCaptura);
  const dialogRef = useRef<HTMLDialogElement>(null);
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const tituloRef = useRef<HTMLHeadingElement>(null);

  const [etapa, setEtapa] = useState<Etapa>('carregando');
  const [texto, setTexto] = useState('');
  const [captura, setCapturaState] = useState<Captura | null>(null);
  const capturaRef = useRef<Captura | null>(null);
  const [resultado, setResultado] = useState<ResultadoConfirmacao | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [erroValidacao, setErroValidacao] = useState<string | null>(null);
  const [erroAcao, setErroAcao] = useState<string | null>(null);
  const [erroEdicao, setErroEdicao] = useState<string | null>(null);
  const [confirmarDescarte, setConfirmarDescarte] = useState(false);
  const [recuperado, setRecuperado] = useState(false);
  const [acaoPendente, setAcaoPendente] = useState<AcaoPendente>(null);
  const [anuncioInterno, setAnuncioInterno] = useState('');

  const abertoAnteriorRef = useRef(false);
  const enviandoRef = useRef(false);
  const chaveCriacaoRef = useRef<{ texto: string; chave: string } | null>(null);
  const chaveConfirmacaoRef = useRef<{ capturaId: string; chave: string } | null>(null);
  const pendentesEdicaoRef = useRef(new Map<string, EditarItemCapturaEntrada>());
  const temporizadoresRef = useRef(new Map<string, ReturnType<typeof setTimeout>>());
  const drenandoRef = useRef<Promise<boolean> | null>(null);

  function definirCaptura(nova: Captura | null) {
    capturaRef.current = nova;
    setCapturaState(nova);
  }

  function anunciar(mensagem: string) {
    setAnuncioInterno(mensagem);
  }

  useEffect(() => {
    const dlg = dialogRef.current;
    if (dlg === null) return;
    if (aberto && !dlg.open) {
      dlg.showModal();
    } else if (!aberto && dlg.open) {
      dlg.close();
    }
  }, [aberto]);

  useEffect(() => {
    if (!aberto) return undefined;
    const dlg = dialogRef.current;
    if (dlg === null) return undefined;
    const id = window.setTimeout(() => {
      if (etapa === 'escrever') {
        textareaRef.current?.focus();
        return;
      }
      if (etapa === 'revisar') {
        const primeiro = dlg.querySelector<HTMLInputElement>(
          '.item-captura input[data-campo="titulo"]',
        );
        if (primeiro !== null) primeiro.focus();
        else tituloRef.current?.focus();
        return;
      }
      tituloRef.current?.focus();
    }, 0);
    return () => window.clearTimeout(id);
  }, [aberto, etapa]);

  useEffect(() => {
    if (!aberto) {
      abertoAnteriorRef.current = false;
      return undefined;
    }
    const acabouDeAbrir = !abertoAnteriorRef.current;
    if (acabouDeAbrir) abertoAnteriorRef.current = true;

    if (etapa === 'interpretando') return undefined;
    const podeSincronizar = acabouDeAbrir || etapa === 'carregando' || etapa === 'erroCarregamento';
    if (!podeSincronizar) return undefined;

    let cancelado = false;
    queueMicrotask(() => {
      if (cancelado) return;
      if (rascunho.isPending && rascunho.data === undefined) {
        if (etapa !== 'carregando') setEtapa('carregando');
        return;
      }
      if (rascunho.isError && rascunho.data === undefined) {
        if (etapa !== 'erroCarregamento') setEtapa('erroCarregamento');
        return;
      }

      const dados = rascunho.data ?? null;
      setErro(null);
      setErroValidacao(null);
      setErroAcao(null);
      setErroEdicao(null);
      setConfirmarDescarte(false);
      if (dados !== null) {
        capturaRef.current = dados;
        setCapturaState(dados);
        setTexto(dados.textoOriginal);
        setResultado(null);
        if (dados.itens.length > 0) {
          setEtapa('revisar');
          setRecuperado(true);
          if (acabouDeAbrir) setAnuncioInterno('Rascunho de captura recuperado.');
        } else {
          setEtapa('escrever');
          setRecuperado(true);
        }
        return;
      }

      if (etapa === 'escrever' && texto.trim().length > 0) {
        setRecuperado(false);
        setResultado(null);
        return;
      }
      capturaRef.current = null;
      setCapturaState(null);
      setTexto('');
      setResultado(null);
      setRecuperado(false);
      chaveCriacaoRef.current = null;
      chaveConfirmacaoRef.current = null;
      setEtapa('escrever');
    });
    return () => {
      cancelado = true;
    };
  }, [aberto, rascunho.isPending, rascunho.isError, rascunho.data, etapa, texto]);

  useEffect(
    () => () => {
      for (const timer of temporizadoresRef.current.values()) {
        window.clearTimeout(timer);
      }
      temporizadoresRef.current.clear();
    },
    [],
  );

  function limparFilaEdicao() {
    for (const timer of temporizadoresRef.current.values()) {
      window.clearTimeout(timer);
    }
    temporizadoresRef.current.clear();
    pendentesEdicaoRef.current.clear();
  }

  function drenarEdicoes(): Promise<boolean> {
    if (drenandoRef.current !== null) return drenandoRef.current;
    const executar = async (): Promise<boolean> => {
      while (pendentesEdicaoRef.current.size > 0) {
        const primeira = pendentesEdicaoRef.current.entries().next().value as
          [string, EditarItemCapturaEntrada] | undefined;
        if (primeira === undefined) break;
        const [itemId, entrada] = primeira;
        pendentesEdicaoRef.current.delete(itemId);
        const atual = capturaRef.current;
        if (atual === null) return true;
        try {
          const resposta = await editarItemCaptura(atual.id, itemId, entrada);
          const local = capturaRef.current;
          if (local === null || local.id !== resposta.id) continue;
          const mesclada = mesclarAvaliacoes(local, resposta);
          definirCaptura(mesclada);
          cliente.setQueryData(chaves.capturaRascunho, mesclada);
          setErroEdicao(null);
        } catch (falha) {
          if (capturaRef.current === null) return true;
          if (!pendentesEdicaoRef.current.has(itemId)) {
            pendentesEdicaoRef.current.set(itemId, entrada);
          }
          setErroEdicao(mensagemDeErro(falha));
          return false;
        }
      }
      return true;
    };
    const promessa = executar().finally(() => {
      drenandoRef.current = null;
    });
    drenandoRef.current = promessa;
    return promessa;
  }

  function flushEdicoes(): Promise<boolean> {
    for (const [itemId, timer] of temporizadoresRef.current) {
      window.clearTimeout(timer);
      temporizadoresRef.current.delete(itemId);
    }
    return drenarEdicoes();
  }

  function agendarEdicao(itemId: string, entrada: EditarItemCapturaEntrada, atrasoMs: number) {
    pendentesEdicaoRef.current.set(itemId, entrada);
    const timerAnterior = temporizadoresRef.current.get(itemId);
    if (timerAnterior !== undefined) window.clearTimeout(timerAnterior);
    if (atrasoMs <= 0) {
      temporizadoresRef.current.delete(itemId);
      void drenarEdicoes();
      return;
    }
    const timer = setTimeout(() => {
      temporizadoresRef.current.delete(itemId);
      void drenarEdicoes();
    }, atrasoMs);
    temporizadoresRef.current.set(itemId, timer);
  }

  function estimativaParaEnvio(valor: number | null): number | null {
    if (valor === null) return null;
    if (!Number.isFinite(valor) || !Number.isInteger(valor)) return 0;
    return valor;
  }

  function alterarCampo(
    itemId: string,
    mudancas: {
      titulo?: string;
      tipo?: TipoItemCaptura;
      estimativaMinutos?: number | null;
      referenciaUrl?: string | null;
    },
  ) {
    const atual = capturaRef.current;
    if (atual === null) return;
    const item = atual.itens.find((candidato) => candidato.id === itemId);
    if (item === undefined) return;
    const atualizado: ItemCaptura = { ...item, ...mudancas };
    const nova: Captura = {
      ...atual,
      itens: atual.itens.map((candidato) => (candidato.id === itemId ? atualizado : candidato)),
    };
    definirCaptura(nova);
    agendarEdicao(
      itemId,
      {
        titulo: atualizado.titulo,
        tipo: atualizado.tipo,
        estimativaMinutos: estimativaParaEnvio(atualizado.estimativaMinutos),
        referenciaUrl: atualizado.referenciaUrl,
      },
      mudancas.tipo !== undefined ? 0 : 180,
    );
  }

  async function interpretar() {
    if (enviandoRef.current || acaoPendente !== null) return;
    const limpo = texto.trim();
    if (limpo.length === 0) {
      setErro(null);
      setErroValidacao('Escreva uma frase para capturar.');
      textareaRef.current?.focus();
      return;
    }
    enviandoRef.current = true;
    setErro(null);
    setErroValidacao(null);
    setErroAcao(null);
    setAcaoPendente('criar');
    if (chaveCriacaoRef.current === null || chaveCriacaoRef.current.texto !== texto) {
      chaveCriacaoRef.current = { texto, chave: novaChaveIdempotencia() };
    }
    const chave = chaveCriacaoRef.current.chave;
    const capturaExistente = capturaRef.current;
    setEtapa('interpretando');
    try {
      if (capturaExistente !== null && capturaExistente.itens.length === 0) {
        await descartarCaptura(capturaExistente.id);
        definirCaptura(null);
        cliente.setQueryData(chaves.capturaRascunho, null);
      }
      const criada = await criarCaptura(texto, chave);
      chaveCriacaoRef.current = null;
      chaveConfirmacaoRef.current = null;
      definirCaptura(criada);
      cliente.setQueryData(chaves.capturaRascunho, criada);
      setTexto(criada.textoOriginal);
      setRecuperado(false);
      setConfirmarDescarte(false);
      setResultado(null);
      setEtapa('revisar');
      const total = criada.itens.length;
      anunciar(
        `${total} ${total === 1 ? 'item interpretado' : 'itens interpretados'}. Revise antes de confirmar.`,
      );
    } catch (falha) {
      setEtapa('escrever');
      setErro(mensagemDeErro(falha));
    } finally {
      enviandoRef.current = false;
      setAcaoPendente(null);
    }
  }

  async function acaoNoItem(itemId: string, tipoAcao: 'manter' | 'interpretacao') {
    if (enviandoRef.current || acaoPendente !== null) return;
    enviandoRef.current = true;
    setAcaoPendente('item');
    setErroAcao(null);
    try {
      const ok = await flushEdicoes();
      if (!ok) return;
      const atual = capturaRef.current;
      if (atual === null) return;
      const resposta =
        tipoAcao === 'manter'
          ? await manterItemCapturaComoNovo(atual.id, itemId)
          : await confirmarInterpretacaoItemCaptura(atual.id, itemId);
      definirCaptura(resposta);
      cliente.setQueryData(chaves.capturaRascunho, resposta);
      anunciar('Status do item atualizado.');
      window.setTimeout(() => {
        const campo = document.querySelector<HTMLInputElement>(
          `[data-item-id="${itemId}"] input[data-campo="titulo"]`,
        );
        campo?.focus();
      }, 0);
    } catch (falha) {
      setErroAcao(mensagemDeErro(falha));
    } finally {
      enviandoRef.current = false;
      setAcaoPendente(null);
    }
  }

  async function descartarItem(itemId: string) {
    if (enviandoRef.current || acaoPendente !== null) return;
    enviandoRef.current = true;
    setAcaoPendente('item');
    setErroAcao(null);
    try {
      const ok = await flushEdicoes();
      if (!ok) return;
      const atual = capturaRef.current;
      if (atual === null) return;
      const resposta = await descartarItemCaptura(atual.id, itemId);
      definirCaptura(resposta);
      cliente.setQueryData(chaves.capturaRascunho, resposta);
      if (resposta.itens.length === 0) {
        setTexto(resposta.textoOriginal);
        setErro('Todos os itens foram descartados. Ajuste o texto ou descarte a captura.');
        setErroValidacao(null);
        setConfirmarDescarte(false);
        setEtapa('escrever');
        anunciar('Item descartado. Nada foi gravado.');
        window.setTimeout(() => textareaRef.current?.focus(), 0);
        return;
      }
      anunciar('Item descartado. Nada foi gravado.');
      window.setTimeout(() => {
        const campo = document.querySelector<HTMLInputElement>(
          '.item-captura input[data-campo="titulo"]',
        );
        campo?.focus();
      }, 0);
    } catch (falha) {
      setErroAcao(mensagemDeErro(falha));
    } finally {
      enviandoRef.current = false;
      setAcaoPendente(null);
    }
  }

  async function confirmar() {
    if (enviandoRef.current || acaoPendente !== null) return;
    const inicial = capturaRef.current;
    if (inicial === null) return;
    enviandoRef.current = true;
    setAcaoPendente('confirmar');
    setErroAcao(null);
    try {
      const ok = await flushEdicoes();
      if (!ok) return;
      const atual = capturaRef.current;
      if (atual === null) return;
      if (contarProntos(atual.itens) === 0) return;
      if (
        chaveConfirmacaoRef.current === null ||
        chaveConfirmacaoRef.current.capturaId !== atual.id
      ) {
        chaveConfirmacaoRef.current = {
          capturaId: atual.id,
          chave: novaChaveIdempotencia(),
        };
      }
      const chave = chaveConfirmacaoRef.current.chave;
      const resposta = await confirmarCaptura(atual.id, chave);
      chaveConfirmacaoRef.current = null;
      setResultado({ criados: resposta.itensCriados, restante: resposta.captura });
      if (resposta.captura !== null) {
        definirCaptura(resposta.captura);
        cliente.setQueryData(chaves.capturaRascunho, resposta.captura);
      } else {
        definirCaptura(null);
        cliente.setQueryData(chaves.capturaRascunho, null);
      }
      setConfirmarDescarte(false);
      setRecuperado(false);
      setEtapa('confirmado');
      void cliente.invalidateQueries({ queryKey: chaves.tarefas });
      void cliente.invalidateQueries({ queryKey: chaves.estudos });
      void cliente.invalidateQueries({ queryKey: chaves.hoje });
      const total = resposta.itensCriados.length;
      anunciar(`${total} ${total === 1 ? 'item criado' : 'itens criados'}.`);
    } catch (falha) {
      setErroAcao(mensagemDeErro(falha));
    } finally {
      enviandoRef.current = false;
      setAcaoPendente(null);
    }
  }

  async function descartarTudo() {
    const atual = capturaRef.current;
    if (atual === null || enviandoRef.current || acaoPendente !== null) return;
    enviandoRef.current = true;
    setAcaoPendente('descartar');
    setErroAcao(null);
    try {
      limparFilaEdicao();
      await descartarCaptura(atual.id);
      definirCaptura(null);
      cliente.setQueryData(chaves.capturaRascunho, null);
      setTexto('');
      setResultado(null);
      setErro(null);
      setErroValidacao(null);
      setErroAcao(null);
      setErroEdicao(null);
      setConfirmarDescarte(false);
      setRecuperado(false);
      chaveCriacaoRef.current = null;
      chaveConfirmacaoRef.current = null;
      setEtapa('escrever');
      setAnuncioInterno('Captura descartada. Nada foi gravado.');
      aoAnunciar('Captura descartada. Nada foi gravado.');
      aoFechar();
    } catch (falha) {
      setErroAcao(mensagemDeErro(falha));
    } finally {
      enviandoRef.current = false;
      setAcaoPendente(null);
    }
  }

  async function fechar() {
    if (etapa === 'revisar' && acaoPendente === null) {
      const ok = await flushEdicoes();
      if (!ok) return;
    }
    if (etapa === 'interpretando' || acaoPendente !== null) {
      aoFechar();
      return;
    }
    aoFechar();
  }

  function aoSubmeterTexto(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    void interpretar();
  }

  function aoTeclarDialogo(evento: KeyboardEvent<HTMLDialogElement>) {
    if (evento.key === 'Enter' && (evento.ctrlKey || evento.metaKey)) {
      if (etapa === 'escrever') {
        evento.preventDefault();
        void interpretar();
      } else if (etapa === 'revisar') {
        evento.preventDefault();
        void confirmar();
      }
      return;
    }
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

  function pedirDescarte() {
    setConfirmarDescarte(true);
    window.setTimeout(() => {
      document.getElementById('captura-cancelar-descarte')?.focus();
    }, 0);
  }

  function cancelarDescarte() {
    setConfirmarDescarte(false);
    window.setTimeout(() => {
      document.getElementById('captura-descartar-captura')?.focus();
    }, 0);
  }

  function revisarPendentes() {
    if (resultado === null || resultado.restante === null) return;
    definirCaptura(resultado.restante);
    setResultado(null);
    setRecuperado(false);
    setErroAcao(null);
    setConfirmarDescarte(false);
    setEtapa('revisar');
  }

  const erroTexto = erroValidacao ?? erro;
  const prontos = captura === null ? 0 : contarProntos(captura.itens);
  const pendentes = captura === null ? 0 : contarPendentesDeItens(captura.itens);
  const ocupadoGeral = acaoPendente !== null;
  const corpoDialogo = (() => {
    if (etapa === 'carregando') {
      return (
        <EstadoCarregando texto="Carregando rascunho de captura…" className="carregando-dialogo" />
      );
    }
    if (etapa === 'erroCarregamento') {
      return (
        <BlocoErro
          className="bloco-erro--compacto"
          titulo="Não foi possível carregar o rascunho de captura."
          descricao="Verifique a conexão e tente novamente."
          aoTentarNovamente={() => {
            setEtapa('carregando');
            void rascunho.refetch();
          }}
        />
      );
    }
    if (etapa === 'escrever') {
      return (
        <>
          {erroTexto !== null ? <Alerta id="erro-captura-texto">{erroTexto}</Alerta> : null}
          <p className="section-hint">
            Escreva uma frase em português. O Orbe separa em itens editáveis e nada é gravado antes
            da sua confirmação.
          </p>
          {recuperado ? <p className="field-hint">Rascunho recuperado.</p> : null}
          <form id="form-captura" className="form-captura" onSubmit={aoSubmeterTexto} noValidate>
            <div className="orbe-field">
              <label htmlFor="captura-texto">O que você quer registrar?</label>
              <textarea
                ref={textareaRef}
                id="captura-texto"
                name="texto"
                rows={4}
                maxLength={4000}
                value={texto}
                onChange={(evento) => {
                  const valor = evento.target.value;
                  setTexto(valor);
                  setErro(null);
                  setErroValidacao(null);
                  if (chaveCriacaoRef.current?.texto !== valor) {
                    chaveCriacaoRef.current = null;
                  }
                }}
                aria-invalid={erroTexto !== null}
                aria-describedby={
                  erroTexto !== null ? 'captura-dica erro-captura-texto' : 'captura-dica'
                }
                placeholder="Ex.: Estudar 40 min de estatística; ligar para o dentista"
              />
              <p className="field-hint" id="captura-dica">
                Separe registros com ponto e vírgula ou quebra de linha. Atalho: Ctrl/Cmd + Enter.
              </p>
            </div>
          </form>
          {confirmarDescarte ? blocoDescarte() : null}
        </>
      );
    }
    if (etapa === 'interpretando') {
      return (
        <>
          <EstadoCarregando texto="Interpretando texto…" className="carregando-dialogo" />
          <section className="captura-original" aria-label="Texto original preservado">
            <p className="rotulo-campo">Texto original</p>
            <p className="captura-original__texto">{texto}</p>
          </section>
        </>
      );
    }
    if (etapa === 'revisar' && captura !== null) {
      return (
        <>
          <section className="captura-original" aria-labelledby="rotulo-texto-original">
            <p id="rotulo-texto-original" className="rotulo-campo">
              Texto original
            </p>
            <p className="captura-original__texto">{captura.textoOriginal}</p>
            <p className="field-hint">
              Preservado para conferência; editar um item não altera este texto.
            </p>
          </section>
          {recuperado ? <p className="field-hint">Rascunho recuperado.</p> : null}
          {erroAcao !== null ? <Alerta>{erroAcao}</Alerta> : null}
          {erroEdicao !== null ? (
            <div className="captura-erro">
              <Alerta>{erroEdicao}</Alerta>
              <Botao variante="secundario" onClick={() => void drenarEdicoes()}>
                <IconeAtualizar />
                Tentar novamente
              </Botao>
            </div>
          ) : null}
          <ul className="captura-itens" aria-label="Itens interpretados">
            {captura.itens.map((item, indice) => renderItem(item, indice, captura.itens.length))}
          </ul>
          {confirmarDescarte ? blocoDescarte() : null}
        </>
      );
    }
    if (etapa === 'confirmado' && resultado !== null) {
      const restante = resultado.restante;
      const pendentesRestantes = restante === null ? 0 : restante.itens.length;
      return (
        <div className="resultado-captura">
          <p className="resultado-captura__linha">
            <IconeCheck />
            {resultado.criados.length}{' '}
            {resultado.criados.length === 1 ? 'item criado' : 'itens criados'}.
          </p>
          <ul className="lista-criados" aria-label="Itens criados">
            {resultado.criados.map((criado, indice) => (
              <li key={`${criado.referenciaId}-${indice}`} className="orbe-item">
                <span className="orbe-badge">
                  {criado.tipo === 'estudo' ? (
                    <IconeLivro tamanho="sm" />
                  ) : (
                    <IconeTarefas tamanho="sm" />
                  )}
                  <span>{rotuloTipo(criado.tipo)}</span>
                </span>
                <span>{criado.titulo}</span>
              </li>
            ))}
          </ul>
          {pendentesRestantes > 0 ? (
            <p className="aviso-pendencia" role="status">
              <span className="aviso-pendencia__linha">
                <IconeAlerta tamanho="sm" />
                <span>
                  {pendentesRestantes}{' '}
                  {pendentesRestantes === 1
                    ? 'item pendente continua no rascunho para revisão.'
                    : 'itens pendentes continuam no rascunho para revisão.'}{' '}
                  Nada pendente foi gravado.
                </span>
              </span>
            </p>
          ) : (
            <p className="field-hint">Rascunho concluído. Nenhum item ficou pendente.</p>
          )}
          <section className="captura-original" aria-label="Texto original preservado">
            <p className="rotulo-campo">Texto original</p>
            <p className="captura-original__texto">{texto}</p>
          </section>
        </div>
      );
    }
    return null;
  })();

  function blocoDescarte() {
    return (
      <div className="captura-descarte" role="group" aria-label="Confirmar descarte da captura">
        <p>Descartar esta captura e todos os itens? Nada será gravado.</p>
        <div className="captura-descarte__acoes">
          <Botao variante="secundario" id="captura-cancelar-descarte" onClick={cancelarDescarte}>
            Cancelar
          </Botao>
          <Botao variante="perigo" onClick={() => void descartarTudo()} disabled={ocupadoGeral}>
            {acaoPendente === 'descartar' ? 'Descartando…' : 'Descartar tudo'}
          </Botao>
        </div>
      </div>
    );
  }

  function renderItem(item: ItemCaptura, indice: number, total: number) {
    const idBase = `captura-item-${item.id}`;
    const erroTitulo = erroDoCampo(item, 'titulo');
    const erroEstimativa = erroDoCampo(item, 'estimativaMinutos');
    const erroReferencia = erroDoCampo(item, 'referenciaUrl');
    const status = item.status;
    return (
      <li
        key={item.id}
        className="orbe-item item-captura"
        data-item-id={item.id}
        data-status={status}
      >
        <div className="item-captura__cabecalho">
          <span className="item-captura__indice">
            Item {indice + 1} de {total}
          </span>
          <span className={`orbe-badge ${classeBadgeStatus(status)}`}>
            {status === 'pronto' ? <IconeCheck tamanho="sm" /> : <IconeAlerta tamanho="sm" />}
            <span>{rotuloStatus(status)}</span>
          </span>
        </div>
        <div className="item-captura__campos">
          <div className="orbe-field campo-titulo">
            <label htmlFor={`${idBase}-titulo`}>
              Título<span className="sr-only"> do item {indice + 1}</span>
            </label>
            <input
              id={`${idBase}-titulo`}
              data-campo="titulo"
              type="text"
              maxLength={200}
              value={item.titulo}
              onChange={(evento) => alterarCampo(item.id, { titulo: evento.target.value })}
              onBlur={() => void flushEdicoes()}
              aria-invalid={erroTitulo !== null}
              aria-describedby={erroTitulo !== null ? `${idBase}-erro-titulo` : undefined}
            />
            {erroTitulo !== null ? (
              <p className="campo__erro" id={`${idBase}-erro-titulo`}>
                {erroTitulo}
              </p>
            ) : null}
          </div>
          <div className="orbe-field">
            <label htmlFor={`${idBase}-tipo`}>
              Tipo<span className="sr-only"> do item {indice + 1}</span>
            </label>
            <select
              id={`${idBase}-tipo`}
              value={item.tipo}
              onChange={(evento) =>
                alterarCampo(item.id, {
                  tipo: evento.target.value === 'estudo' ? 'estudo' : 'tarefa',
                })
              }
              disabled={ocupadoGeral}
            >
              <option value="tarefa">Tarefa</option>
              <option value="estudo">Estudo</option>
            </select>
          </div>
          {item.tipo === 'estudo' ? (
            <div className="campos-estudo">
              <div className="orbe-field">
                <label htmlFor={`${idBase}-estimativa`}>
                  Duração estimada (min)<span className="sr-only"> do item {indice + 1}</span>
                </label>
                <input
                  id={`${idBase}-estimativa`}
                  data-campo="estimativa"
                  type="number"
                  min={1}
                  max={1440}
                  step={1}
                  inputMode="numeric"
                  value={item.estimativaMinutos === null ? '' : String(item.estimativaMinutos)}
                  onChange={(evento) => {
                    const bruto = evento.target.value;
                    if (bruto.trim() === '') {
                      alterarCampo(item.id, { estimativaMinutos: null });
                      return;
                    }
                    const numero = Number(bruto);
                    alterarCampo(item.id, {
                      estimativaMinutos: Number.isFinite(numero) ? numero : 0,
                    });
                  }}
                  onBlur={() => void flushEdicoes()}
                  aria-invalid={erroEstimativa !== null}
                  aria-describedby={
                    erroEstimativa !== null ? `${idBase}-erro-estimativa` : undefined
                  }
                />
                {erroEstimativa !== null ? (
                  <p className="campo__erro" id={`${idBase}-erro-estimativa`}>
                    {erroEstimativa}
                  </p>
                ) : null}
              </div>
              <div className="orbe-field">
                <label htmlFor={`${idBase}-referencia`}>
                  Referência externa (URL)
                  <span className="sr-only"> do item {indice + 1}</span>
                </label>
                <input
                  id={`${idBase}-referencia`}
                  data-campo="referenciaUrl"
                  type="url"
                  placeholder="https://..."
                  value={item.referenciaUrl ?? ''}
                  onChange={(evento) => {
                    const valor = evento.target.value;
                    alterarCampo(item.id, { referenciaUrl: valor === '' ? null : valor });
                  }}
                  onBlur={() => void flushEdicoes()}
                  aria-invalid={erroReferencia !== null}
                  aria-describedby={
                    erroReferencia !== null ? `${idBase}-erro-referencia` : undefined
                  }
                />
                {erroReferencia !== null ? (
                  <p className="campo__erro" id={`${idBase}-erro-referencia`}>
                    {erroReferencia}
                  </p>
                ) : null}
              </div>
            </div>
          ) : null}
        </div>
        <p className="item-captura__trecho">Trecho original: “{item.trecho}”</p>
        {status !== 'pronto' ? (
          <div className="aviso-pendencia">
            <p className="aviso-pendencia__linha">
              <IconeAlerta tamanho="sm" />
              <span>{item.motivo}</span>
            </p>
            {status === 'pendente_duplicata' || status === 'pendente_revisao' ? (
              <div className="aviso-pendencia__acoes">
                {status === 'pendente_duplicata' ? (
                  <Botao
                    variante="secundario"
                    onClick={() => void acaoNoItem(item.id, 'manter')}
                    disabled={ocupadoGeral}
                  >
                    Manter como novo<span className="sr-only"> item {indice + 1}</span>
                  </Botao>
                ) : null}
                {status === 'pendente_revisao' ? (
                  <Botao
                    variante="secundario"
                    onClick={() => void acaoNoItem(item.id, 'interpretacao')}
                    disabled={ocupadoGeral}
                  >
                    Confirmar interpretação<span className="sr-only"> do item {indice + 1}</span>
                  </Botao>
                ) : null}
              </div>
            ) : null}
          </div>
        ) : null}
        <div className="item-captura__acoes">
          <Botao
            variante="perigo"
            onClick={() => void descartarItem(item.id)}
            disabled={ocupadoGeral}
          >
            <IconeLixeira />
            Descartar item<span className="sr-only"> {indice + 1}</span>
          </Botao>
        </div>
      </li>
    );
  }

  function rodape() {
    if (etapa === 'carregando' || etapa === 'erroCarregamento') {
      return (
        <div className="dialogo__rodape">
          <Botao variante="secundario" className="dialogo__descartar" onClick={() => void fechar()}>
            Fechar
          </Botao>
        </div>
      );
    }
    if (etapa === 'escrever') {
      return (
        <div className="dialogo__rodape">
          {captura !== null ? (
            <Botao
              variante="perigo"
              className="dialogo__descartar"
              id="captura-descartar-captura"
              onClick={pedirDescarte}
              disabled={confirmarDescarte || ocupadoGeral}
            >
              <IconeLixeira />
              Descartar captura
            </Botao>
          ) : (
            <Botao
              variante="secundario"
              className="dialogo__descartar"
              onClick={() => void fechar()}
            >
              Cancelar
            </Botao>
          )}
          <div className="dialogo__rodape-acoes">
            <Botao
              type="submit"
              form="form-captura"
              className="dialogo__principal"
              disabled={ocupadoGeral}
            >
              {erro !== null ? <IconeAtualizar /> : <IconeCheck />}
              {erro !== null ? 'Tentar novamente' : 'Interpretar'}
            </Botao>
          </div>
        </div>
      );
    }
    if (etapa === 'interpretando') {
      return (
        <div className="dialogo__rodape">
          <Botao variante="secundario" className="dialogo__descartar" onClick={() => void fechar()}>
            Fechar e manter rascunho
          </Botao>
        </div>
      );
    }
    if (etapa === 'revisar' && captura !== null) {
      return (
        <div className="dialogo__rodape dialogo__rodape--revisao">
          <Botao
            variante="perigo"
            className="dialogo__descartar"
            id="captura-descartar-captura"
            onClick={pedirDescarte}
            disabled={confirmarDescarte || ocupadoGeral}
          >
            <IconeLixeira />
            Descartar captura
          </Botao>
          <div className="dialogo__rodape-acoes">
            <span className="field-hint dialogo__dica" id="dica-confirmar-captura">
              {dicaConfirmar(prontos, pendentes)}
            </span>
            <Botao
              variante="primario"
              className="dialogo__principal"
              onClick={() => void confirmar()}
              disabled={prontos === 0 || ocupadoGeral}
              aria-describedby="dica-confirmar-captura"
            >
              <IconeCheck />
              {acaoPendente === 'confirmar' ? 'Confirmando…' : textoBotaoConfirmar(prontos)}
            </Botao>
          </div>
        </div>
      );
    }
    if (etapa === 'confirmado' && resultado !== null) {
      const pendentesRestantes = resultado.restante === null ? 0 : resultado.restante.itens.length;
      return (
        <div className="dialogo__rodape">
          <Botao variante="secundario" className="dialogo__descartar" onClick={() => void fechar()}>
            Fechar
          </Botao>
          <div className="dialogo__rodape-acoes">
            {pendentesRestantes > 0 ? (
              <Botao variante="primario" className="dialogo__principal" onClick={revisarPendentes}>
                <IconeAlerta tamanho="sm" />
                Revisar pendentes
              </Botao>
            ) : null}
          </div>
        </div>
      );
    }
    return null;
  }

  const titulo = tituloEtapa(etapa);

  return (
    <dialog
      ref={dialogRef}
      id="dialogo-captura"
      className="orbe-dialog"
      data-orbe="global"
      data-density="operational"
      aria-labelledby="captura-titulo"
      aria-describedby="captura-descricao"
      aria-busy={
        etapa === 'interpretando' ||
        etapa === 'carregando' ||
        acaoPendente === 'confirmar' ||
        acaoPendente === 'descartar'
      }
      onCancel={(evento) => {
        evento.preventDefault();
        void fechar();
      }}
      onKeyDown={aoTeclarDialogo}
    >
      <div className="dialogo__cabecalho">
        <div>
          <p className="eyebrow">Captura · texto</p>
          <h2 id="captura-titulo" ref={tituloRef} tabIndex={-1}>
            {titulo}
          </h2>
        </div>
        <BotaoIcone rotulo="Fechar captura" onClick={() => void fechar()}>
          <IconeX />
        </BotaoIcone>
      </div>
      <p id="captura-descricao" className="sr-only">
        Captura textual global: escreva uma frase, revise itens editáveis e confirme explicitamente
        o que será gravado.
      </p>
      <div className="dialogo__corpo">{corpoDialogo}</div>
      {rodape()}
      <RegiaoViva mensagem={anuncioInterno} />
    </dialog>
  );
}
