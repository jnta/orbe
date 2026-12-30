import { useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  criarEstudo,
  encerrarFoco,
  encerrarSessaoEstudo,
  iniciarSessaoEstudo,
  moverEstudo,
  pausarSessaoEstudo,
  reabrirEstudo,
  removerEstudo,
  restaurarEstudo,
  retomarSessaoEstudo,
} from '../../api/cliente';
import type {
  EncerrarSessaoEstudoEntrada,
  EstudosLeitura,
  ItemEstudo,
  SessaoFoco,
} from '../../api/modelos';
import { chaves, opcoesEstudos, opcoesFocoAtivo } from '../../app/consultas';
import { mensagemDeErro } from '../../app/foco/duracao';
import { TempoDaSessao } from '../../app/foco/TempoDaSessao';
import { useTituloPagina } from '../../app/titulo';
import {
  Alerta,
  BlocoErro,
  Botao,
  BotaoIcone,
  BotaoLink,
  Cartao,
  EstadoCarregando,
  EstadoVazio,
  IconeAlerta,
  IconeAtualizar,
  IconeCheck,
  IconeEncerrar,
  IconeLixeira,
  IconeLinkExterno,
  IconeLivro,
  IconeMais,
  IconePausa,
  IconePlay,
  IconeSetaBaixo,
  IconeSetaCima,
  IconeX,
  RegiaoViva,
  Selo,
} from '../../design-system/componentes';
import { DialogoConflitoFoco, DialogoEncerrarSessao, DialogoEstudoOcupado } from './dialogos';
import {
  formatarDataRevisao,
  formatarDiaSessao,
  formatarHoraLocal,
  formatarMinutosEstudo,
  hojeLocalIso,
  minutosInteiros,
  revisaoAtrasada,
  textoTotalEstudado,
  validarFormularioEstudo,
} from './formato';

interface DialogoEncerrarEstado {
  item: ItemEstudo;
  focoId: string;
  tempoMs: number;
  statusAnterior: 'ativa' | 'pausada';
}

const RESUMO_VAZIO = { totalSessoes: 0, totalDuracaoMs: 0 };

class ErroTrocaFoco extends Error {
  readonly focoEncerrado: boolean;

  constructor(mensagem: string, focoEncerrado: boolean) {
    super(mensagem);
    this.name = 'ErroTrocaFoco';
    this.focoEncerrado = focoEncerrado;
  }
}

function EsqueletoEstudos() {
  return (
    <EstadoCarregando texto="Carregando Estudos…" className="estudos-carregando">
      <div className="orbe-card sessao-estudo">
        <div className="esqueleto esqueleto--linha esqueleto--curta" />
        <div className="esqueleto esqueleto--titulo" />
        <div className="esqueleto esqueleto--linha" />
      </div>
      <div className="estudos-grid">
        <div className="orbe-card">
          <div className="esqueleto esqueleto--linha esqueleto--curta" />
          <div className="esqueleto esqueleto--bloco" />
          <div className="esqueleto esqueleto--bloco" />
          <div className="esqueleto esqueleto--bloco" />
        </div>
        <div className="estudos-lateral">
          <div className="orbe-card">
            <div className="esqueleto esqueleto--titulo" />
            <div className="esqueleto esqueleto--linha" />
          </div>
          <div className="orbe-card">
            <div className="esqueleto esqueleto--bloco" />
          </div>
        </div>
      </div>
    </EstadoCarregando>
  );
}

function focarTituloSessao() {
  window.setTimeout(() => {
    const elemento = document.getElementById('titulo-sessao-estudo');
    if (elemento instanceof HTMLElement) {
      elemento.scrollIntoView({ block: 'center' });
      elemento.focus();
    }
  }, 0);
}

function irParaSessao() {
  const elemento = document.getElementById('titulo-sessao-estudo');
  if (elemento instanceof HTMLElement) {
    elemento.scrollIntoView({ block: 'center' });
    elemento.focus();
  }
}

export function StudyPage() {
  useTituloPagina('Estudos');
  const cliente = useQueryClient();
  const estudos = useQuery(opcoesEstudos);
  const foco = useQuery(opcoesFocoAtivo);

  const [anuncio, setAnuncio] = useState('');
  const [erroAcao, setErroAcao] = useState<string | null>(null);
  const [erroDialogo, setErroDialogo] = useState<string | null>(null);
  const [retryInicioItemId, setRetryInicioItemId] = useState<string | null>(null);
  const [dialogoFocoItemId, setDialogoFocoItemId] = useState<string | null>(null);
  const [dialogoEstudoOcupadoItemId, setDialogoEstudoOcupadoItemId] = useState<string | null>(null);
  const [dialogoEncerrar, setDialogoEncerrar] = useState<DialogoEncerrarEstado | null>(null);
  const [confirmandoRemocaoId, setConfirmandoRemocaoId] = useState<string | null>(null);
  const [sessoesAbertas, setSessoesAbertas] = useState<ReadonlySet<string>>(() => new Set());
  const [ultimoRemovido, setUltimoRemovido] = useState<ItemEstudo | null>(null);
  const origemDialogoRef = useRef<HTMLElement | null>(null);
  const avisoRemocaoRef = useRef<HTMLDivElement>(null);
  const filaTituloRef = useRef<HTMLHeadingElement>(null);

  const [titulo, setTitulo] = useState('');
  const [estimativa, setEstimativa] = useState('');
  const [referencia, setReferencia] = useState('');
  const [revisao, setRevisao] = useState('');
  const [erroFormulario, setErroFormulario] = useState<string | null>(null);
  const [camposInvalidos, setCamposInvalidos] = useState<string[]>([]);
  const tituloRef = useRef<HTMLInputElement>(null);
  const estimativaRef = useRef<HTMLInputElement>(null);
  const referenciaRef = useRef<HTMLInputElement>(null);
  const revisaoRef = useRef<HTMLInputElement>(null);

  const dados = estudos.data;
  const itens = dados?.itens ?? [];
  const resumo = dados?.resumo ?? RESUMO_VAZIO;
  const sessaoAberta = foco.data?.ativa === true ? foco.data.sessao : null;
  const itemEmFoco =
    sessaoAberta === null
      ? null
      : (itens.find((item) => item.tarefaId === sessaoAberta.tarefaId) ?? null);
  const proximoItem = itens.find((item) => item.status !== 'concluido') ?? null;
  const hojeIso = hojeLocalIso();

  function lembrarOrigem() {
    origemDialogoRef.current =
      document.activeElement instanceof HTMLElement ? document.activeElement : null;
  }

  function fecharDialogosComFoco(focoFallback?: () => void, preferirFallback = false) {
    setDialogoFocoItemId(null);
    setDialogoEstudoOcupadoItemId(null);
    setErroDialogo(null);
    const origem = origemDialogoRef.current;
    origemDialogoRef.current = null;
    window.setTimeout(() => {
      if (
        !preferirFallback &&
        origem instanceof HTMLElement &&
        origem.isConnected &&
        !(origem instanceof HTMLButtonElement && origem.disabled)
      ) {
        origem.focus();
        return;
      }
      if (focoFallback !== undefined) {
        focoFallback();
        return;
      }
      if (
        origem instanceof HTMLElement &&
        origem.isConnected &&
        !(origem instanceof HTMLButtonElement && origem.disabled)
      ) {
        origem.focus();
      }
    }, 0);
  }

  function invalidarFocoEEstudos() {
    return Promise.all([
      cliente.invalidateQueries({ queryKey: chaves.focoAtivo }),
      cliente.invalidateQueries({ queryKey: chaves.estudos }),
    ]);
  }

  const criar = useMutation({
    mutationFn: criarEstudo,
    onSuccess: async (itemCriado) => {
      setTitulo('');
      setEstimativa('');
      setReferencia('');
      setRevisao('');
      setErroFormulario(null);
      setCamposInvalidos([]);
      setErroAcao(null);
      setAnuncio(`Item de estudo “${itemCriado.titulo}” adicionado à fila.`);
      await cliente.invalidateQueries({ queryKey: chaves.estudos });
      tituloRef.current?.focus();
    },
    onError: (erro) => {
      setErroFormulario(mensagemDeErro(erro));
      setCamposInvalidos([]);
      tituloRef.current?.focus();
    },
  });

  const mover = useMutation({
    mutationFn: ({ id, direcao }: { id: string; direcao: 'cima' | 'baixo' }) =>
      moverEstudo(id, direcao),
    onSuccess: (leitura, variaveis) => {
      setErroAcao(null);
      cliente.setQueryData<EstudosLeitura>(chaves.estudos, leitura);
      const posicao = leitura.itens.findIndex((item) => item.id === variaveis.id);
      const itemMovido = leitura.itens[posicao];
      setAnuncio(
        `“${itemMovido?.titulo ?? ''}” movido para a posição ${posicao + 1} de ${
          leitura.itens.length
        }.`,
      );
      window.setTimeout(() => {
        const mesmoBotao = document.getElementById(`mover-${variaveis.direcao}-${variaveis.id}`);
        if (mesmoBotao instanceof HTMLButtonElement && !mesmoBotao.disabled) {
          mesmoBotao.focus();
          return;
        }
        const oposta = variaveis.direcao === 'cima' ? 'baixo' : 'cima';
        const outroBotao = document.getElementById(`mover-${oposta}-${variaveis.id}`);
        if (outroBotao instanceof HTMLButtonElement) {
          outroBotao.focus();
        } else {
          document.getElementById(`estudo-titulo-${variaveis.id}`)?.focus();
        }
      }, 0);
    },
    onError: (erro) => {
      setErroAcao(mensagemDeErro(erro));
      void cliente.invalidateQueries({ queryKey: chaves.estudos });
    },
  });

  const remover = useMutation({
    mutationFn: ({ item }: { item: ItemEstudo; comSessoes: boolean }) => removerEstudo(item.id),
    onSuccess: async (_resultado, variaveis) => {
      setErroAcao(null);
      setConfirmandoRemocaoId(null);
      if (variaveis.comSessoes) {
        setUltimoRemovido(null);
        setAnuncio(
          `Item “${variaveis.item.titulo}” e histórico de ${variaveis.item.totalSessoes} ${
            variaveis.item.totalSessoes === 1 ? 'sessão' : 'sessões'
          } removidos.`,
        );
      } else {
        setUltimoRemovido(variaveis.item);
        setAnuncio(`Item “${variaveis.item.titulo}” removido. Desfazer disponível.`);
      }
      await cliente.invalidateQueries({ queryKey: chaves.estudos });
      filaTituloRef.current?.focus();
    },
    onError: (erro) => {
      setErroAcao(mensagemDeErro(erro));
      setConfirmandoRemocaoId(null);
    },
  });

  const desfazer = useMutation({
    mutationFn: restaurarEstudo,
    onSuccess: async (itemRestaurado) => {
      setErroAcao(null);
      setUltimoRemovido(null);
      setAnuncio(`Item “${itemRestaurado.titulo}” restaurado.`);
      await cliente.invalidateQueries({ queryKey: chaves.estudos });
      window.setTimeout(() => {
        document.getElementById(`estudo-titulo-${itemRestaurado.id}`)?.focus();
      }, 0);
    },
    onError: (erro) => setErroAcao(mensagemDeErro(erro)),
  });

  const reabrir = useMutation({
    mutationFn: reabrirEstudo,
    onSuccess: async (itemReaberto) => {
      setErroAcao(null);
      setAnuncio(`Item “${itemReaberto.titulo}” reaberto na fila.`);
      await Promise.all([
        cliente.invalidateQueries({ queryKey: chaves.estudos }),
        cliente.invalidateQueries({ queryKey: chaves.tarefas }),
        cliente.invalidateQueries({ queryKey: chaves.hoje }),
      ]);
      window.setTimeout(() => {
        document.getElementById(`estudo-titulo-${itemReaberto.id}`)?.focus();
      }, 0);
    },
    onError: (erro) => setErroAcao(mensagemDeErro(erro)),
  });

  const iniciarSessao = useMutation({
    mutationFn: iniciarSessaoEstudo,
    onSuccess: async (sessao) => {
      setDialogoFocoItemId(null);
      setDialogoEstudoOcupadoItemId(null);
      setErroDialogo(null);
      setErroAcao(null);
      setRetryInicioItemId(null);
      origemDialogoRef.current = null;
      setAnuncio(`Sessão de estudo iniciada em “${sessao.itemTitulo}”.`);
      await invalidarFocoEEstudos();
      focarTituloSessao();
    },
    onError: (erro) => {
      const mensagem = mensagemDeErro(erro);
      setErroAcao(mensagem);
      setAnuncio(mensagem);
      void invalidarFocoEEstudos();
    },
  });

  const trocarFoco = useMutation({
    mutationFn: async ({ focoId, itemId }: { focoId: string; itemId: string }) => {
      let focoEncerrado = false;
      try {
        await encerrarFoco(focoId);
        focoEncerrado = true;
        return await iniciarSessaoEstudo(itemId);
      } catch (erro) {
        const detalhe = mensagemDeErro(erro);
        throw new ErroTrocaFoco(
          focoEncerrado
            ? `Foco atual encerrado, mas a sessão de estudo não foi iniciada. ${detalhe}`
            : `Não foi possível encerrar o foco atual. ${detalhe}`,
          focoEncerrado,
        );
      }
    },
    onSuccess: async (sessao) => {
      setDialogoFocoItemId(null);
      setDialogoEstudoOcupadoItemId(null);
      setErroDialogo(null);
      setErroAcao(null);
      setRetryInicioItemId(null);
      origemDialogoRef.current = null;
      setAnuncio(`Foco atual encerrado e sessão de estudo iniciada em “${sessao.itemTitulo}”.`);
      await Promise.all([
        cliente.invalidateQueries({ queryKey: chaves.focoAtivo }),
        cliente.invalidateQueries({ queryKey: chaves.focoHistorico }),
        cliente.invalidateQueries({ queryKey: chaves.estudos }),
        cliente.invalidateQueries({ queryKey: chaves.tarefas }),
        cliente.invalidateQueries({ queryKey: chaves.hoje }),
      ]);
      focarTituloSessao();
    },
    onError: (erro, variaveis) => {
      const mensagem = mensagemDeErro(erro);
      const focoEncerrado = erro instanceof ErroTrocaFoco && erro.focoEncerrado;
      setErroAcao(mensagem);
      setAnuncio(mensagem);
      if (focoEncerrado) {
        setDialogoFocoItemId(null);
        setDialogoEstudoOcupadoItemId(null);
        setErroDialogo(null);
        origemDialogoRef.current = null;
        setRetryInicioItemId(variaveis.itemId);
      } else {
        setErroDialogo(mensagem);
      }
      void Promise.all([
        cliente.invalidateQueries({ queryKey: chaves.focoAtivo }),
        cliente.invalidateQueries({ queryKey: chaves.focoHistorico }),
        cliente.invalidateQueries({ queryKey: chaves.estudos }),
        cliente.invalidateQueries({ queryKey: chaves.tarefas }),
        cliente.invalidateQueries({ queryKey: chaves.hoje }),
      ]);
    },
  });

  const pausarSessao = useMutation({
    mutationFn: ({ itemId, focoId }: { itemId: string; focoId: string }) =>
      pausarSessaoEstudo(itemId, focoId),
    onSuccess: async () => {
      setErroAcao(null);
      setAnuncio('Sessão de estudo pausada.');
      await invalidarFocoEEstudos();
    },
    onError: (erro) => setErroAcao(mensagemDeErro(erro)),
  });

  const retomarSessao = useMutation({
    mutationFn: ({ itemId, focoId }: { itemId: string; focoId: string }) =>
      retomarSessaoEstudo(itemId, focoId),
    onSuccess: async () => {
      setErroAcao(null);
      setAnuncio('Sessão de estudo retomada.');
      await invalidarFocoEEstudos();
    },
    onError: (erro) => setErroAcao(mensagemDeErro(erro)),
  });

  const prepararEncerramento = useMutation({
    mutationFn: ({ item, focoId }: { item: ItemEstudo; focoId: string }) =>
      pausarSessaoEstudo(item.id, focoId),
    onSuccess: (sessao, variaveis) => {
      setErroAcao(null);
      setErroDialogo(null);
      setDialogoEncerrar({
        item: variaveis.item,
        focoId: sessao.sessaoFocoId,
        tempoMs: sessao.duracaoTrabalhadaMs,
        statusAnterior: 'ativa',
      });
      setAnuncio('Sessão pausada para revisão.');
      void invalidarFocoEEstudos();
    },
    onError: (erro) => setErroAcao(mensagemDeErro(erro)),
  });

  const encerrar = useMutation({
    mutationFn: ({
      itemId,
      focoId,
      entrada,
    }: {
      itemId: string;
      focoId: string;
      entrada: EncerrarSessaoEstudoEntrada;
    }) => encerrarSessaoEstudo(itemId, focoId, entrada),
    onSuccess: async (resultado) => {
      const minutos = Math.max(1, minutosInteiros(resultado.sessao.duracaoTrabalhadaMs));
      const base = `Sessão de ${minutos} min registrada em “${resultado.item.titulo}”.`;
      setDialogoEncerrar(null);
      setErroDialogo(null);
      setErroAcao(null);
      origemDialogoRef.current = null;
      setAnuncio(
        resultado.item.status === 'concluido' ? `${base} Item marcado como concluído.` : base,
      );
      await Promise.all([
        cliente.invalidateQueries({ queryKey: chaves.estudos }),
        cliente.invalidateQueries({ queryKey: chaves.focoAtivo }),
        cliente.invalidateQueries({ queryKey: chaves.focoHistorico }),
        cliente.invalidateQueries({ queryKey: chaves.tarefas }),
        cliente.invalidateQueries({ queryKey: chaves.hoje }),
      ]);
      focarTituloSessao();
    },
    onError: (erro) => setErroDialogo(mensagemDeErro(erro)),
  });

  const cancelarRevisao = useMutation({
    mutationFn: async (estado: DialogoEncerrarEstado) => {
      if (estado.statusAnterior === 'ativa') {
        return retomarSessaoEstudo(estado.item.id, estado.focoId);
      }
      return null;
    },
    onSuccess: async (_resultado, estado) => {
      setDialogoEncerrar(null);
      setErroDialogo(null);
      origemDialogoRef.current = null;
      setAnuncio(
        estado.statusAnterior === 'ativa'
          ? 'Revisão cancelada. A sessão de estudo foi retomada.'
          : 'Revisão cancelada. A sessão permanece pausada.',
      );
      await invalidarFocoEEstudos();
      window.setTimeout(() => {
        document.getElementById('btn-encerrar-sessao')?.focus();
      }, 0);
    },
    onError: (erro) => setErroDialogo(mensagemDeErro(erro)),
  });

  useEffect(() => {
    if (retryInicioItemId === null) return undefined;
    const id = window.setTimeout(() => {
      document.getElementById('tentar-iniciar-estudo')?.focus();
    }, 0);
    return () => window.clearTimeout(id);
  }, [retryInicioItemId]);

  useEffect(() => {
    if (ultimoRemovido === null) return undefined;
    const id = window.setTimeout(() => {
      const focoNoAviso = avisoRemocaoRef.current?.contains(document.activeElement) ?? false;
      setUltimoRemovido(null);
      if (focoNoAviso) {
        window.setTimeout(() => filaTituloRef.current?.focus(), 0);
      }
    }, 8_000);
    return () => window.clearTimeout(id);
  }, [ultimoRemovido]);

  function focarFormulario() {
    const campo = document.getElementById('estudo-titulo');
    if (campo instanceof HTMLInputElement) {
      campo.scrollIntoView({ block: 'center' });
      campo.focus();
    }
  }

  function iniciarItem(item: ItemEstudo) {
    if (item.status === 'concluido') return;
    setErroAcao(null);
    setRetryInicioItemId(null);
    if (sessaoAberta !== null) {
      if (itemEmFoco !== null) {
        if (itemEmFoco.id === item.id) {
          irParaSessao();
          return;
        }
        lembrarOrigem();
        setErroDialogo(null);
        setDialogoEstudoOcupadoItemId(item.id);
        return;
      }
      lembrarOrigem();
      setErroDialogo(null);
      setDialogoFocoItemId(item.id);
      return;
    }
    iniciarSessao.mutate(item.id);
  }

  function pedirEncerrar(item: ItemEstudo, sessao: SessaoFoco) {
    setErroAcao(null);
    setErroDialogo(null);
    if (sessao.status === 'pausada') {
      setDialogoEncerrar({
        item,
        focoId: sessao.id,
        tempoMs: sessao.duracaoTrabalhadaMs,
        statusAnterior: 'pausada',
      });
      return;
    }
    prepararEncerramento.mutate({ item, focoId: sessao.id });
  }

  function cancelarEncerramento() {
    if (dialogoEncerrar === null || cancelarRevisao.isPending || encerrar.isPending) return;
    cancelarRevisao.mutate(dialogoEncerrar);
  }

  function alternarSessoes(itemId: string) {
    setSessoesAbertas((atuais) => {
      const proximas = new Set(atuais);
      if (proximas.has(itemId)) proximas.delete(itemId);
      else proximas.add(itemId);
      return proximas;
    });
  }

  function pedirRemocao(item: ItemEstudo) {
    setErroAcao(null);
    if (item.totalSessoes > 0) {
      setConfirmandoRemocaoId(item.id);
      window.setTimeout(() => {
        document.getElementById(`estudo-cancelar-remocao-${item.id}`)?.focus();
      }, 0);
      return;
    }
    remover.mutate({ item, comSessoes: false });
  }

  function cancelarRemocao(item: ItemEstudo) {
    setConfirmandoRemocaoId(null);
    window.setTimeout(() => {
      document.getElementById(`estudo-remover-${item.id}`)?.focus();
    }, 0);
  }

  function aoSubmeterFormulario(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (criar.isPending) return;
    const resultado = validarFormularioEstudo({ titulo, estimativa, referencia, revisao });
    if (resultado.erros.length > 0 || resultado.dados === null) {
      setErroFormulario(resultado.erros.map((erro) => erro.mensagem).join(' '));
      const campos = resultado.erros.map((erro) => erro.campo);
      setCamposInvalidos(campos);
      const primeiro = resultado.erros[0]?.campo;
      if (primeiro === 'titulo') tituloRef.current?.focus();
      else if (primeiro === 'estimativa') estimativaRef.current?.focus();
      else if (primeiro === 'referencia') referenciaRef.current?.focus();
      else if (primeiro === 'revisao') revisaoRef.current?.focus();
      return;
    }
    setErroFormulario(null);
    setCamposInvalidos([]);
    criar.mutate(resultado.dados);
  }

  function descricaoCampo(campo: string, dicaId: string): string {
    if (
      erroFormulario !== null &&
      (camposInvalidos.length === 0 || camposInvalidos.includes(campo))
    ) {
      return `${dicaId} erro-form-estudo`;
    }
    return dicaId;
  }

  function renderReferencia(item: ItemEstudo, textoAusente = 'Sem registro') {
    if (item.referenciaUrl === null) {
      return <span className="sem-registro-inline">{textoAusente}</span>;
    }
    return (
      <a
        href={item.referenciaUrl}
        target="_blank"
        rel="noopener noreferrer"
        className="estudo-referencia-link"
        title={item.referenciaUrl}
      >
        <IconeLinkExterno tamanho="sm" />
        <span>Abrir referência</span>
        <span className="sr-only"> — abre referência externa em nova aba; mantém a sessão</span>
      </a>
    );
  }

  function renderCartaoSessao() {
    if (foco.isPending) {
      return (
        <Cartao className="sessao-estudo">
          <p className="eyebrow">Sessão de estudo</p>
          <h2 id="titulo-sessao-estudo" className="section-title" tabIndex={-1}>
            Sessão de estudo
          </h2>
          <EstadoCarregando texto="Carregando foco…" />
        </Cartao>
      );
    }
    if (foco.isError) {
      return (
        <Cartao className="sessao-estudo">
          <p className="eyebrow">Sessão de estudo</p>
          <h2 id="titulo-sessao-estudo" className="section-title" tabIndex={-1}>
            Sessão de estudo
          </h2>
          <BlocoErro
            className="bloco-erro--compacto"
            titulo="Não foi possível carregar o foco em andamento."
            descricao="Tente novamente para atualizar a sessão."
            aoTentarNovamente={() => void foco.refetch()}
          />
        </Cartao>
      );
    }
    if (sessaoAberta !== null && itemEmFoco !== null) {
      const ativa = sessaoAberta.status === 'ativa';
      const estimativaTexto =
        itemEmFoco.estimativaMinutos === null
          ? 'Sem registro'
          : `${itemEmFoco.estimativaMinutos} min`;
      return (
        <Cartao className="sessao-estudo sessao-estudo--ativa">
          <div className="cabecalho-cartao">
            <div>
              <p className="eyebrow">Sessão de estudo</p>
              <h2 id="titulo-sessao-estudo" className="section-title" tabIndex={-1}>
                {itemEmFoco.titulo}
              </h2>
            </div>
            <Selo icone={ativa ? <IconePlay tamanho="sm" /> : <IconePausa tamanho="sm" />}>
              {ativa ? 'Em foco' : 'Pausada'}
            </Selo>
          </div>
          <TempoDaSessao sessao={sessaoAberta} className="sessao-estudo__timer" />
          <p className="sessao-estudo__meta">
            Estimativa: {estimativaTexto} · O relógio continua ao trocar de rota ou abrir a
            referência.
          </p>
          <div className="acoes-linha">
            {renderReferencia(itemEmFoco, 'Sem referência externa')}
          </div>
          <div className="acoes-linha">
            {ativa ? (
              <Botao
                variante="secundario"
                onClick={() =>
                  pausarSessao.mutate({ itemId: itemEmFoco.id, focoId: sessaoAberta.id })
                }
                disabled={pausarSessao.isPending || prepararEncerramento.isPending}
              >
                <IconePausa />
                {pausarSessao.isPending ? 'Pausando…' : 'Pausar sessão'}
              </Botao>
            ) : (
              <Botao
                variante="primario"
                onClick={() =>
                  retomarSessao.mutate({ itemId: itemEmFoco.id, focoId: sessaoAberta.id })
                }
                disabled={retomarSessao.isPending || prepararEncerramento.isPending}
              >
                <IconePlay />
                {retomarSessao.isPending ? 'Retomando…' : 'Retomar sessão'}
              </Botao>
            )}
            <Botao
              id="btn-encerrar-sessao"
              variante="secundario"
              onClick={() => pedirEncerrar(itemEmFoco, sessaoAberta)}
              disabled={prepararEncerramento.isPending || encerrar.isPending}
            >
              <IconeEncerrar />
              {prepararEncerramento.isPending ? 'Pausando para revisar…' : 'Encerrar sessão'}
            </Botao>
          </div>
          <p className="field-hint">
            Encerrar abre uma revisão opcional e não conclui o item automaticamente.
          </p>
        </Cartao>
      );
    }
    if (sessaoAberta !== null) {
      const ativa = sessaoAberta.status === 'ativa';
      return (
        <Cartao className="sessao-estudo">
          <div className="cabecalho-cartao">
            <div>
              <p className="eyebrow">Sessão de estudo</p>
              <h2 id="titulo-sessao-estudo" className="section-title" tabIndex={-1}>
                Foco de tarefa em andamento
              </h2>
            </div>
            <Selo icone={ativa ? <IconePlay tamanho="sm" /> : <IconePausa tamanho="sm" />}>
              {ativa ? 'Em foco · Tarefa' : 'Pausada · Tarefa'}
            </Selo>
          </div>
          <p className="sessao-estudo__meta">
            “{sessaoAberta.tarefaTitulo}” ·{' '}
            <TempoDaSessao sessao={sessaoAberta} className="sessao-estudo__tempo-inline" />
          </p>
          <p className="section-hint">
            Iniciar uma sessão de estudo pede para continuar ou encerrar o foco atual. Encerrar o
            foco não conclui a tarefa.
          </p>
          {proximoItem !== null ? (
            <>
              <p className="sessao-estudo__titulo">Próximo item da fila: {proximoItem.titulo}</p>
              <div className="acoes-linha">
                <Botao
                  variante="primario"
                  onClick={() => iniciarItem(proximoItem)}
                  disabled={trocarFoco.isPending}
                >
                  <IconePlay />
                  Iniciar sessão de estudo
                </Botao>
                <BotaoLink to="/tasks">Abrir Tasks</BotaoLink>
              </div>
            </>
          ) : (
            <EstadoVazio descricao="Nenhum item ativo na fila de estudos." />
          )}
        </Cartao>
      );
    }
    if (proximoItem === null) {
      return (
        <Cartao className="sessao-estudo">
          <div className="cabecalho-cartao">
            <div>
              <p className="eyebrow">Sessão de estudo</p>
              <h2 id="titulo-sessao-estudo" className="section-title" tabIndex={-1}>
                Sessão de estudo
              </h2>
            </div>
          </div>
          <EstadoVazio descricao="Nenhum item ativo na fila de estudos." />
        </Cartao>
      );
    }
    return (
      <Cartao className="sessao-estudo">
        <div className="cabecalho-cartao">
          <div>
            <p className="eyebrow">Sessão de estudo</p>
            <h2 id="titulo-sessao-estudo" className="section-title" tabIndex={-1}>
              Próxima sessão
            </h2>
          </div>
          <Selo icone={<IconeLivro tamanho="sm" />}>Na fila</Selo>
        </div>
        <p className="sessao-estudo__titulo">{proximoItem.titulo}</p>
        <p className="sessao-estudo__meta">
          Estimativa:{' '}
          {proximoItem.estimativaMinutos === null
            ? 'Sem registro'
            : `${proximoItem.estimativaMinutos} min`}{' '}
          ·{' '}
          {proximoItem.referenciaUrl !== null
            ? 'Referência externa disponível'
            : 'Sem referência externa'}
        </p>
        <div className="acoes-linha">
          <Botao
            variante="primario"
            onClick={() => iniciarItem(proximoItem)}
            disabled={iniciarSessao.isPending}
          >
            <IconePlay />
            {iniciarSessao.isPending ? 'Iniciando…' : 'Iniciar sessão'}
          </Botao>
          {proximoItem.referenciaUrl !== null ? renderReferencia(proximoItem) : null}
        </div>
        <p className="field-hint">Abrir a referência em outra aba não pausa nem encerra o foco.</p>
      </Cartao>
    );
  }

  function renderItemFila(item: ItemEstudo, indice: number, total: number) {
    const emFoco = emFocoDoItem(item);
    const concluido = item.status === 'concluido';
    const sessoesAberto = sessoesAbertas.has(item.id);
    const atrasada = !concluido && revisaoAtrasada(item.proximaRevisao, hojeIso);
    const emConfirmacao = confirmandoRemocaoId === item.id;
    const ultimo = indice === total - 1;

    return (
      <li
        key={item.id}
        className={[
          'orbe-item',
          'estudo-item',
          emFoco ? 'estudo-item--foco' : '',
          concluido ? 'estudo-item--concluido' : '',
        ]
          .filter(Boolean)
          .join(' ')}
      >
        <div className="estudo-item__cabecalho">
          <span className="estudo-item__posicao">
            <span aria-hidden="true">{String(indice + 1).padStart(2, '0')}</span>
            <span className="sr-only">
              Posição {indice + 1} de {total}
            </span>
          </span>
          <h3 id={`estudo-titulo-${item.id}`} className="estudo-item__titulo" tabIndex={-1}>
            {item.titulo}
          </h3>
          {emFoco && sessaoAberta !== null ? (
            <Selo
              icone={
                sessaoAberta.status === 'ativa' ? (
                  <IconePlay tamanho="sm" />
                ) : (
                  <IconePausa tamanho="sm" />
                )
              }
            >
              {sessaoAberta.status === 'ativa' ? 'Em foco' : 'Pausada'}
            </Selo>
          ) : concluido ? (
            <Selo icone={<IconeCheck tamanho="sm" />}>Concluído</Selo>
          ) : (
            <Selo icone={<IconeLivro tamanho="sm" />}>Na fila</Selo>
          )}
        </div>

        <dl className="estudo-item__dados">
          <div className="estudo-item__dado">
            <dt>Estimativa</dt>
            <dd>
              {item.estimativaMinutos === null ? (
                <span className="sem-registro-inline">Sem registro</span>
              ) : (
                `${item.estimativaMinutos} min`
              )}
            </dd>
          </div>
          <div className="estudo-item__dado">
            <dt>Referência externa</dt>
            <dd>{renderReferencia(item)}</dd>
          </div>
          <div className="estudo-item__dado">
            <dt>Tempo estudado</dt>
            <dd>{textoTotalEstudado(item.totalSessoes, item.totalDuracaoMs)}</dd>
          </div>
          <div className="estudo-item__dado">
            <dt>Próxima revisão</dt>
            <dd>
              {item.proximaRevisao === null ? (
                <span className="sem-registro-inline">Sem registro</span>
              ) : (
                <span>{formatarDataRevisao(item.proximaRevisao)}</span>
              )}
              {atrasada ? (
                <>
                  {' '}
                  <span className="revisao-atrasada">
                    <IconeAlerta tamanho="sm" />
                    Revisão atrasada
                  </span>
                </>
              ) : null}
            </dd>
          </div>
        </dl>

        {item.totalSessoes > 0 ? (
          <div className="estudo-item__sessoes">
            <Botao
              variante="texto"
              aria-expanded={sessoesAberto}
              aria-controls={`sessoes-${item.id}`}
              onClick={() => alternarSessoes(item.id)}
            >
              {sessoesAberto ? <IconeSetaCima /> : <IconeSetaBaixo />}
              {sessoesAberto ? 'Ocultar' : 'Ver'} sessões ({item.totalSessoes})
              <span className="sr-only"> de {item.titulo}</span>
            </Botao>
            {sessoesAberto ? (
              <div id={`sessoes-${item.id}`} className="estudo-item__sessoes-conteudo">
                <ul className="sessoes-lista">
                  {item.sessoes.map((sessao) => (
                    <li key={sessao.sessaoFocoId}>
                      <span>{formatarDiaSessao(sessao.encerradaEm)}</span>
                      <span>{formatarMinutosEstudo(sessao.duracaoTrabalhadaMs)}</span>
                    </li>
                  ))}
                  <li>
                    <strong>Total estudado</strong>
                    <strong>
                      {formatarMinutosEstudo(item.totalDuracaoMs)} em {item.totalSessoes}{' '}
                      {item.totalSessoes === 1 ? 'sessão' : 'sessões'}
                    </strong>
                  </li>
                </ul>
                <p className="sessoes-lista__nota">
                  Soma apenas sessões realizadas; pausas são descontadas pelo domínio. Tempo
                  estudado não indica domínio do assunto.
                </p>
              </div>
            ) : null}
          </div>
        ) : null}

        {emConfirmacao ? (
          <div className="confirmacao-remocao" role="group" aria-label="Confirmar remoção do item">
            <p>
              Remover item e histórico de {item.totalSessoes}{' '}
              {item.totalSessoes === 1 ? 'sessão' : 'sessões'}?
            </p>
            <div className="acoes-linha">
              <Botao
                variante="perigo"
                onClick={() => remover.mutate({ item, comSessoes: true })}
                disabled={remover.isPending}
              >
                <IconeLixeira />
                {remover.isPending ? 'Removendo…' : 'Remover'}
              </Botao>
              <Botao
                variante="secundario"
                id={`estudo-cancelar-remocao-${item.id}`}
                onClick={() => cancelarRemocao(item)}
                disabled={remover.isPending}
              >
                <IconeX />
                Cancelar
              </Botao>
            </div>
          </div>
        ) : (
          <div className="estudo-item__acoes">
            {concluido ? (
              <Botao
                variante="secundario"
                onClick={() => reabrir.mutate(item.id)}
                disabled={reabrir.isPending}
              >
                <IconeAtualizar />
                Reabrir
              </Botao>
            ) : emFoco ? (
              <Botao variante="secundario" onClick={irParaSessao}>
                <IconePlay />
                Ir para a sessão
              </Botao>
            ) : (
              <Botao
                variante="secundario"
                onClick={() => iniciarItem(item)}
                disabled={iniciarSessao.isPending || trocarFoco.isPending}
              >
                <IconePlay />
                Iniciar sessão
              </Botao>
            )}
            <span className="estudo-item__espaco" aria-hidden="true" />
            <BotaoIcone
              id={`mover-cima-${item.id}`}
              rotulo={`Mover ${item.titulo} para cima`}
              title="Mover para cima"
              onClick={() => mover.mutate({ id: item.id, direcao: 'cima' })}
              disabled={indice === 0 || mover.isPending}
            >
              <IconeSetaCima />
            </BotaoIcone>
            <BotaoIcone
              id={`mover-baixo-${item.id}`}
              rotulo={`Mover ${item.titulo} para baixo`}
              title="Mover para baixo"
              onClick={() => mover.mutate({ id: item.id, direcao: 'baixo' })}
              disabled={ultimo || mover.isPending}
            >
              <IconeSetaBaixo />
            </BotaoIcone>
            <Botao
              variante="perigo"
              id={`estudo-remover-${item.id}`}
              onClick={() => pedirRemocao(item)}
              disabled={remover.isPending}
              aria-label={`Remover ${item.titulo}`}
            >
              <IconeLixeira />
              Remover
            </Botao>
          </div>
        )}
      </li>
    );
  }

  function emFocoDoItem(item: ItemEstudo): boolean {
    return sessaoAberta !== null && itemEmFoco !== null && itemEmFoco.id === item.id;
  }

  const itemDialogoConflito =
    dialogoFocoItemId === null
      ? null
      : (itens.find((item) => item.id === dialogoFocoItemId) ?? null);
  const itemDialogoOcupado =
    dialogoEstudoOcupadoItemId === null
      ? null
      : (itens.find((item) => item.id === dialogoEstudoOcupadoItemId) ?? null);
  const carregandoInicial = estudos.isPending && dados === undefined;

  return (
    <div className="page estudos-page" data-orbe="learn" data-density="immersive">
      <header className="page__header">
        <p className="eyebrow">Estudos · mesa de estudos</p>
        <h1 className="page-title" tabIndex={-1}>
          Estudos
        </h1>
        <p className="page__subtitle">
          Uma sessão de cada vez. O material fica na fonte externa; o Orbe organiza e registra a
          rotina.
        </p>
      </header>

      <RegiaoViva mensagem={anuncio} />

      {erroAcao !== null ? (
        <div className="acoes-linha estudo-erro-acao" role="group" aria-label="Erro em Estudos">
          <Alerta>{erroAcao}</Alerta>
          {retryInicioItemId !== null ? (
            <Botao
              id="tentar-iniciar-estudo"
              variante="secundario"
              onClick={() => {
                setErroAcao(null);
                iniciarSessao.mutate(retryInicioItemId);
              }}
              disabled={iniciarSessao.isPending}
            >
              <IconePlay />
              {iniciarSessao.isPending ? 'Iniciando…' : 'Tentar iniciar estudo novamente'}
            </Botao>
          ) : null}
        </div>
      ) : null}

      {estudos.isError ? (
        <BlocoErro
          titulo="Não foi possível atualizar Estudos."
          descricao={
            dados !== undefined
              ? `Última leitura às ${formatarHoraLocal(
                  estudos.dataUpdatedAt,
                )}; a fila exibida pode estar desatualizada.`
              : 'Verifique a conexão e tente novamente.'
          }
          aoTentarNovamente={() => void estudos.refetch()}
        />
      ) : null}

      {carregandoInicial ? <EsqueletoEstudos /> : null}

      {!carregandoInicial && dados !== undefined ? (
        <>
          {renderCartaoSessao()}

          <div className="estudos-grid">
            <Cartao className="estudo-fila">
              <div className="cabecalho-cartao">
                <div>
                  <h2
                    id="titulo-fila-estudos"
                    ref={filaTituloRef}
                    className="section-title"
                    tabIndex={-1}
                  >
                    Fila de estudos
                  </h2>
                  <p className="section-hint">
                    {itens.length === 0
                      ? 'Sem itens na fila'
                      : `${itens.length} ${itens.length === 1 ? 'item' : 'itens'} · referências externas abrem em nova aba e mantêm o foco`}
                  </p>
                </div>
              </div>

              {ultimoRemovido !== null ? (
                <div className="estudo-aviso-remocao" ref={avisoRemocaoRef}>
                  <span>Item “{ultimoRemovido.titulo}” removido.</span>
                  <Botao
                    variante="secundario"
                    onClick={() => desfazer.mutate(ultimoRemovido.id)}
                    disabled={desfazer.isPending}
                  >
                    {desfazer.isPending ? 'Restaurando…' : 'Desfazer'}
                  </Botao>
                </div>
              ) : null}

              {itens.length === 0 ? (
                <EstadoVazio
                  descricao="Sua fila de estudos está vazia."
                  acao={
                    <Botao variante="primario" onClick={focarFormulario}>
                      <IconeMais />
                      Adicionar primeiro item
                    </Botao>
                  }
                />
              ) : (
                <ol className="fila-estudos">
                  {itens.map((item, indice) => renderItemFila(item, indice, itens.length))}
                </ol>
              )}
            </Cartao>

            <aside className="estudos-lateral" aria-label="Resumo e adicionar item de estudo">
              <Cartao className="resumo-estudo">
                <h2 className="section-title">Resumo de estudo</h2>
                <p className="resumo-estudo__valor">
                  {formatarMinutosEstudo(resumo.totalDuracaoMs)}
                </p>
                <p className="resumo-estudo__detalhe">
                  {resumo.totalSessoes === 0
                    ? 'Nenhuma sessão registrada.'
                    : `${resumo.totalSessoes} ${
                        resumo.totalSessoes === 1 ? 'sessão realizada' : 'sessões realizadas'
                      } · tempo efetivo, pausas descontadas.`}
                </p>
                <p className="nota-discreta">Tempo estudado mede dedicação, não domínio.</p>
              </Cartao>

              <Cartao className="estudo-form-card">
                <h2 id="titulo-adicionar-estudo" className="section-title">
                  Adicionar item
                </h2>
                <form
                  className="estudo-form"
                  onSubmit={aoSubmeterFormulario}
                  noValidate
                  aria-labelledby="titulo-adicionar-estudo"
                >
                  <div className="orbe-field">
                    <label htmlFor="estudo-titulo">Título</label>
                    <input
                      ref={tituloRef}
                      id="estudo-titulo"
                      name="titulo"
                      type="text"
                      maxLength={200}
                      autoComplete="off"
                      required
                      value={titulo}
                      onChange={(evento) => {
                        setTitulo(evento.target.value);
                        if (erroFormulario !== null) {
                          setErroFormulario(null);
                          setCamposInvalidos([]);
                        }
                      }}
                      aria-invalid={
                        camposInvalidos.includes('titulo') ||
                        (erroFormulario !== null && camposInvalidos.length === 0)
                          ? true
                          : undefined
                      }
                      aria-describedby={descricaoCampo('titulo', 'dica-estudo-titulo')}
                    />
                    <p id="dica-estudo-titulo" className="field-hint">
                      Obrigatório, até 200 caracteres.
                    </p>
                  </div>
                  <div className="estudo-form__grade">
                    <div className="orbe-field">
                      <label htmlFor="estudo-estimativa">Duração estimada (min)</label>
                      <input
                        ref={estimativaRef}
                        id="estudo-estimativa"
                        name="estimativa"
                        type="number"
                        min={1}
                        max={1440}
                        step={1}
                        inputMode="numeric"
                        value={estimativa}
                        onChange={(evento) => {
                          setEstimativa(evento.target.value);
                          if (erroFormulario !== null) {
                            setErroFormulario(null);
                            setCamposInvalidos([]);
                          }
                        }}
                        aria-invalid={
                          camposInvalidos.includes('estimativa') ||
                          (erroFormulario !== null && camposInvalidos.length === 0)
                            ? true
                            : undefined
                        }
                        aria-describedby={descricaoCampo('estimativa', 'dica-estudo-opcionais')}
                      />
                    </div>
                    <div className="orbe-field">
                      <label htmlFor="estudo-revisao">Próxima revisão</label>
                      <input
                        ref={revisaoRef}
                        id="estudo-revisao"
                        name="revisao"
                        type="date"
                        value={revisao}
                        onChange={(evento) => {
                          setRevisao(evento.target.value);
                          if (erroFormulario !== null) {
                            setErroFormulario(null);
                            setCamposInvalidos([]);
                          }
                        }}
                        aria-invalid={
                          camposInvalidos.includes('revisao') ||
                          (erroFormulario !== null && camposInvalidos.length === 0)
                            ? true
                            : undefined
                        }
                        aria-describedby={descricaoCampo('revisao', 'dica-estudo-opcionais')}
                      />
                    </div>
                    <div className="orbe-field estudo-form__largo">
                      <label htmlFor="estudo-referencia">Referência externa (URL)</label>
                      <input
                        ref={referenciaRef}
                        id="estudo-referencia"
                        name="referencia"
                        type="url"
                        placeholder="https://..."
                        value={referencia}
                        onChange={(evento) => {
                          setReferencia(evento.target.value);
                          if (erroFormulario !== null) {
                            setErroFormulario(null);
                            setCamposInvalidos([]);
                          }
                        }}
                        aria-invalid={
                          camposInvalidos.includes('referencia') ||
                          (erroFormulario !== null && camposInvalidos.length === 0)
                            ? true
                            : undefined
                        }
                        aria-describedby={descricaoCampo('referencia', 'dica-estudo-opcionais')}
                      />
                    </div>
                  </div>
                  <p id="dica-estudo-opcionais" className="field-hint">
                    Estimativa, referência e revisão são opcionais; ausentes aparecem como “Sem
                    registro”. A sugestão de +7 dias aparece ao encerrar uma sessão e nunca é
                    preenchida sozinha.
                  </p>
                  {erroFormulario !== null ? (
                    <Alerta id="erro-form-estudo">{erroFormulario}</Alerta>
                  ) : null}
                  <div className="acoes-linha">
                    <Botao type="submit" disabled={criar.isPending}>
                      <IconeMais />
                      {criar.isPending ? 'Adicionando…' : 'Adicionar à fila'}
                    </Botao>
                  </div>
                </form>
              </Cartao>
            </aside>
          </div>
        </>
      ) : null}

      {dialogoFocoItemId !== null && itemDialogoConflito !== null && sessaoAberta !== null ? (
        <DialogoConflitoFoco
          aberto
          focoTitulo={sessaoAberta.tarefaTitulo}
          itemTitulo={itemDialogoConflito.titulo}
          aoContinuar={() => fecharDialogosComFoco()}
          aoEncerrarEIniciar={() =>
            trocarFoco.mutate({ focoId: sessaoAberta.id, itemId: itemDialogoConflito.id })
          }
          pendente={trocarFoco.isPending}
          erro={erroDialogo}
        />
      ) : null}

      {dialogoEstudoOcupadoItemId !== null && itemDialogoOcupado !== null && itemEmFoco !== null ? (
        <DialogoEstudoOcupado
          aberto
          tituloAtual={itemEmFoco.titulo}
          aoContinuar={() => fecharDialogosComFoco()}
          aoIrParaSessao={() => fecharDialogosComFoco(irParaSessao, true)}
        />
      ) : null}

      {dialogoEncerrar !== null ? (
        <DialogoEncerrarSessao
          aberto
          item={dialogoEncerrar.item}
          tempoCongeladoMs={dialogoEncerrar.tempoMs}
          aoCancelar={cancelarEncerramento}
          aoConfirmar={(entrada) =>
            encerrar.mutate({
              itemId: dialogoEncerrar.item.id,
              focoId: dialogoEncerrar.focoId,
              entrada,
            })
          }
          pendente={encerrar.isPending || cancelarRevisao.isPending}
          erro={erroDialogo}
        />
      ) : null}
    </div>
  );
}
