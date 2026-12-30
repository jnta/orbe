import {
  AutenticaoApi,
  CapturasApi,
  Configuration,
  EditarItemCapturaRequisicaoTipoEnum,
  EncerrarSessaoEstudoRequisicaoDecisaoConclusaoEnum,
  EncerrarSessaoEstudoRequisicaoDificuldadeEnum,
  EstudosApi,
  FocoApi,
  HojeApi,
  MoverItemEstudoRequisicaoDirecaoEnum,
  ResponseError,
  TarefasApi,
} from './generated';
import type {
  CapturaResposta,
  CompromissoResposta,
  ConfirmacaoResposta,
  DescobertaResposta,
  EstudosResposta,
  HojeResposta,
  IndicadoresResposta,
  IntervaloResposta,
  ItemCapturaResposta,
  ItemEstudoResposta,
  ProblemDetails,
  ProximaTarefaResposta,
  ProximoCompromissoResposta,
  RegistroDescobertaResposta,
  SessaoEstudoEmAndamentoResposta,
  SessaoEstudoEncerradaResposta,
  SessaoEstudoResposta,
  SessaoFocoResposta,
  SessaoHistoricoResposta,
  TarefaResposta,
} from './generated';
import type {
  Captura,
  Compromisso,
  ConfirmacaoCaptura,
  CriarCompromissoEntrada,
  CriarEstudoEntrada,
  DecisaoConclusao,
  Descoberta,
  DificuldadeEstudo,
  EditarItemCapturaEntrada,
  EncerrarSessaoEstudoEntrada,
  EstudosLeitura,
  HojeLeitura,
  IndicadoresHoje,
  Intervalo,
  ItemCaptura,
  ItemCriado,
  ItemEstudo,
  ProximaTarefa,
  ProximoCompromisso,
  RegistroDescoberta,
  ResumoEstudo,
  SessaoAtiva,
  SessaoEstudo,
  SessaoEstudoEmAndamento,
  SessaoEstudoEncerrada,
  SessaoFoco,
  SessaoHistorico,
  SessaoUsuario,
  StatusItemCaptura,
  StatusItemEstudo,
  StatusSessao,
  StatusTarefa,
  Tarefa,
  TipoIntervalo,
  TipoItemCaptura,
} from './modelos';

/** Erro normalizado da API: status HTTP e detalhe vindo de Problem Details. */
export class ErroDaApi extends Error {
  override name = 'ErroDaApi';

  constructor(
    public readonly status: number,
    detalhe: string,
  ) {
    super(detalhe);
  }
}

function lerCookie(nome: string): string | undefined {
  const prefixo = `${nome}=`;
  for (const parte of document.cookie.split(';')) {
    const limpa = parte.trim();
    if (limpa.startsWith(prefixo)) {
      return decodeURIComponent(limpa.slice(prefixo.length));
    }
  }
  return undefined;
}

/**
 * Fetch usado pela cliente gerada: mesma origem com cookie de sessão e, em mutações, o token
 * CSRF do cookie XSRF-TOKEN no cabeçalho X-XSRF-TOKEN.
 */
function fetchComCsrf(input: RequestInfo | URL, init?: RequestInit): Promise<Response> {
  const metodo = (init?.method ?? 'GET').toUpperCase();
  const cabecalhos = new Headers(init?.headers);
  if (!['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(metodo)) {
    const token = lerCookie('XSRF-TOKEN');
    if (token !== undefined) {
      cabecalhos.set('X-XSRF-TOKEN', token);
    }
  }
  return fetch(input, {
    ...(init ?? {}),
    headers: cabecalhos,
    credentials: 'same-origin',
  });
}

const configuracao = new Configuration({
  basePath: '',
  fetchApi: fetchComCsrf,
});

const apiAutenticacao = new AutenticaoApi(configuracao);
const apiTarefas = new TarefasApi(configuracao);
const apiFoco = new FocoApi(configuracao);
const apiHoje = new HojeApi(configuracao);
const apiCapturas = new CapturasApi(configuracao);
const apiEstudos = new EstudosApi(configuracao);

async function comoErroDaApi(erro: unknown): Promise<ErroDaApi> {
  if (erro instanceof ErroDaApi) return erro;
  if (erro instanceof ResponseError) {
    let detalhe = `Falha na requisição (HTTP ${erro.response.status}).`;
    try {
      const corpo: unknown = await erro.response.json();
      if (typeof corpo === 'object' && corpo !== null) {
        const problema = corpo as Partial<ProblemDetails>;
        if (typeof problema.detail === 'string' && problema.detail.length > 0) {
          detalhe = problema.detail;
        } else if (typeof problema.title === 'string' && problema.title.length > 0) {
          detalhe = problema.title;
        }
      }
    } catch {
      // Resposta sem corpo JSON: mantém a mensagem padrão.
    }
    return new ErroDaApi(erro.response.status, detalhe);
  }
  if (erro instanceof Error) return new ErroDaApi(0, erro.message);
  return new ErroDaApi(0, 'Não foi possível falar com o servidor.');
}

async function executar<T>(acao: () => Promise<T>): Promise<T> {
  try {
    return await acao();
  } catch (erro) {
    throw await comoErroDaApi(erro);
  }
}

function exigirTexto(valor: string | null | undefined, campo: string): string {
  if (valor === undefined || valor === null) {
    throw new Error(`Resposta da API sem o campo ${campo}.`);
  }
  return valor;
}

function exigirNumero(valor: number | null | undefined, campo: string): number {
  if (valor === undefined || valor === null) {
    throw new Error(`Resposta da API sem o campo ${campo}.`);
  }
  return valor;
}

function exigirData(valor: Date | null | undefined, campo: string): string {
  if (!(valor instanceof Date) || Number.isNaN(valor.getTime())) {
    throw new Error(`Resposta da API sem data válida em ${campo}.`);
  }
  return valor.toISOString();
}

function dataOuNulo(valor: Date | null | undefined, campo: string): string | null {
  return valor === null || valor === undefined ? null : exigirData(valor, campo);
}

/** Datas locais (format: date) chegam como Date no meia-noite local; devolve YYYY-MM-DD. */
function exigirDataLocalIso(valor: Date | null | undefined, campo: string): string {
  if (!(valor instanceof Date) || Number.isNaN(valor.getTime())) {
    throw new Error(`Resposta da API sem data local válida em ${campo}.`);
  }
  const ano = String(valor.getFullYear()).padStart(4, '0');
  const mes = String(valor.getMonth() + 1).padStart(2, '0');
  const dia = String(valor.getDate()).padStart(2, '0');
  return `${ano}-${mes}-${dia}`;
}

function statusTarefaDe(valor: string | null | undefined): StatusTarefa {
  if (valor === 'aberta' || valor === 'concluida') return valor;
  throw new Error('Resposta da API com status de tarefa inválido.');
}

function statusSessaoDe(valor: string | null | undefined): StatusSessao {
  if (valor === 'ativa' || valor === 'pausada' || valor === 'encerrada') return valor;
  throw new Error('Resposta da API com status de sessão inválido.');
}

function tipoIntervaloDe(valor: string | null | undefined): TipoIntervalo {
  if (valor === 'trabalho' || valor === 'pausa') return valor;
  throw new Error('Resposta da API com tipo de intervalo inválido.');
}

function mapearTarefa(resposta: TarefaResposta): Tarefa {
  return {
    id: exigirTexto(resposta.id, 'id'),
    titulo: exigirTexto(resposta.titulo, 'titulo'),
    status: statusTarefaDe(resposta.status),
    criadaEm: exigirData(resposta.criadaEm, 'criadaEm'),
    atualizadaEm: exigirData(resposta.atualizadaEm, 'atualizadaEm'),
    versao: exigirNumero(resposta.versao, 'versao'),
  };
}

function mapearIntervalo(resposta: IntervaloResposta): Intervalo {
  return {
    id: exigirTexto(resposta.id, 'intervalo.id'),
    tipo: tipoIntervaloDe(resposta.tipo),
    inicioEm: exigirData(resposta.inicioEm, 'intervalo.inicioEm'),
    fimEm: dataOuNulo(resposta.fimEm, 'intervalo.fimEm'),
  };
}

function mapearSessaoFoco(resposta: SessaoFocoResposta): SessaoFoco {
  return {
    id: exigirTexto(resposta.id, 'sessao.id'),
    tarefaId: exigirTexto(resposta.tarefaId, 'sessao.tarefaId'),
    tarefaTitulo: exigirTexto(resposta.tarefaTitulo, 'sessao.tarefaTitulo'),
    status: statusSessaoDe(resposta.status),
    iniciadaEm: exigirData(resposta.iniciadaEm, 'sessao.iniciadaEm'),
    encerradaEm: dataOuNulo(resposta.encerradaEm, 'sessao.encerradaEm'),
    duracaoTrabalhadaMs: exigirNumero(resposta.duracaoTrabalhadaMs, 'sessao.duracaoTrabalhadaMs'),
    recebidaEmMs: performance.now(),
    intervalos: (resposta.intervalos ?? []).map(mapearIntervalo),
    versao: exigirNumero(resposta.versao, 'sessao.versao'),
  };
}

function mapearHistorico(resposta: SessaoHistoricoResposta): SessaoHistorico {
  return {
    id: exigirTexto(resposta.id, 'historico.id'),
    tarefaId: exigirTexto(resposta.tarefaId, 'historico.tarefaId'),
    tarefaTitulo: exigirTexto(resposta.tarefaTitulo, 'historico.tarefaTitulo'),
    iniciadaEm: exigirData(resposta.iniciadaEm, 'historico.iniciadaEm'),
    encerradaEm: exigirData(resposta.encerradaEm, 'historico.encerradaEm'),
    duracaoTrabalhadaMs: exigirNumero(
      resposta.duracaoTrabalhadaMs,
      'historico.duracaoTrabalhadaMs',
    ),
  };
}

function mapearSessaoUsuario(resposta: {
  autenticado: boolean | null | undefined;
  usuario: string | null | undefined;
}): SessaoUsuario {
  return {
    autenticado: resposta.autenticado === true,
    usuario: resposta.usuario ?? null,
  };
}

export function obterSessaoUsuario(): Promise<SessaoUsuario> {
  return executar(async () => mapearSessaoUsuario(await apiAutenticacao.sessao()));
}

export function entrar(username: string, password: string): Promise<SessaoUsuario> {
  return executar(async () => {
    const resposta = await apiAutenticacao.login({
      loginRequisicao: { username, password },
    });
    return mapearSessaoUsuario(resposta);
  });
}

export async function sair(): Promise<void> {
  await executar(async () => {
    await apiAutenticacao.logout();
  });
}

export function listarTarefas(): Promise<Tarefa[]> {
  return executar(async () => (await apiTarefas.listar()).map(mapearTarefa));
}

export function criarTarefa(titulo: string): Promise<Tarefa> {
  return executar(async () => {
    const resposta = await apiTarefas.criar({ criarTarefaRequisicao: { titulo } });
    return mapearTarefa(resposta);
  });
}

export function concluirTarefa(id: string): Promise<Tarefa> {
  return executar(async () => mapearTarefa(await apiTarefas.concluir({ id })));
}

export function obterSessaoAtiva(): Promise<SessaoAtiva> {
  return executar(async () => {
    const resposta = await apiFoco.ativa();
    if (resposta.ativa === true) {
      if (resposta.sessao === null) {
        throw new Error('Resposta da API indicou sessão ativa sem o objeto da sessão.');
      }
      return { ativa: true, sessao: mapearSessaoFoco(resposta.sessao) };
    }
    return { ativa: false, sessao: null };
  });
}

export function iniciarFoco(tarefaId: string): Promise<SessaoFoco> {
  return executar(async () => {
    const resposta = await apiFoco.iniciar({ iniciarFocoRequisicao: { tarefaId } });
    return mapearSessaoFoco(resposta);
  });
}

export function pausarFoco(id: string): Promise<SessaoFoco> {
  return executar(async () => mapearSessaoFoco(await apiFoco.pausar({ id })));
}

export function retomarFoco(id: string): Promise<SessaoFoco> {
  return executar(async () => mapearSessaoFoco(await apiFoco.retomar({ id })));
}

export function encerrarFoco(id: string): Promise<SessaoFoco> {
  return executar(async () => mapearSessaoFoco(await apiFoco.encerrar({ id })));
}

export function listarHistorico(): Promise<SessaoHistorico[]> {
  return executar(async () => (await apiFoco.historico()).map(mapearHistorico));
}

function mapearCompromisso(resposta: CompromissoResposta): Compromisso {
  return {
    id: exigirTexto(resposta.id, 'compromisso.id'),
    titulo: exigirTexto(resposta.titulo, 'compromisso.titulo'),
    dia: exigirDataLocalIso(resposta.dia, 'compromisso.dia'),
    inicio: exigirTexto(resposta.inicio, 'compromisso.inicio'),
    fim: resposta.fim ?? null,
    criadoEm: exigirData(resposta.criadoEm, 'compromisso.criadoEm'),
  };
}

function mapearProximaTarefa(resposta: ProximaTarefaResposta | null): ProximaTarefa | null {
  if (resposta === null) return null;
  return {
    id: exigirTexto(resposta.id, 'proximaTarefa.id'),
    titulo: exigirTexto(resposta.titulo, 'proximaTarefa.titulo'),
  };
}

function mapearProximoCompromisso(
  resposta: ProximoCompromissoResposta | null,
): ProximoCompromisso | null {
  if (resposta === null) return null;
  return {
    compromisso: mapearCompromisso(resposta.compromisso),
    emAndamento: resposta.emAndamento === true,
  };
}

function mapearIndicadores(resposta: IndicadoresResposta): IndicadoresHoje {
  return {
    focoTrabalhadoMs: resposta.focoTrabalhadoMs ?? null,
    tempoReservadoMs: resposta.tempoReservadoMs ?? null,
    compromissosSemDuracao: resposta.compromissosSemDuracao,
    tarefasConcluidasHoje: resposta.tarefasConcluidasHoje ?? null,
  };
}

function mapearRegistroDescoberta(resposta: RegistroDescobertaResposta): RegistroDescoberta {
  const semana = resposta.semana;
  if (semana !== 'atual' && semana !== 'anterior') {
    throw new Error('Resposta da API com semana de descoberta inválida.');
  }
  return {
    dia: exigirDataLocalIso(resposta.dia, 'descoberta.registro.dia'),
    semana,
    duracaoMs: exigirNumero(resposta.duracaoMs, 'descoberta.registro.duracaoMs'),
  };
}

function mapearDescoberta(resposta: DescobertaResposta | null): Descoberta | null {
  if (resposta === null) return null;
  return {
    periodoInicio: exigirDataLocalIso(resposta.periodoInicio, 'descoberta.periodoInicio'),
    periodoFim: exigirDataLocalIso(resposta.periodoFim, 'descoberta.periodoFim'),
    comparacaoInicio: exigirDataLocalIso(resposta.comparacaoInicio, 'descoberta.comparacaoInicio'),
    comparacaoFim: exigirDataLocalIso(resposta.comparacaoFim, 'descoberta.comparacaoFim'),
    totalPeriodoMs: exigirNumero(resposta.totalPeriodoMs, 'descoberta.totalPeriodoMs'),
    totalComparacaoMs: exigirNumero(resposta.totalComparacaoMs, 'descoberta.totalComparacaoMs'),
    diasComRegistroPeriodo: exigirNumero(
      resposta.diasComRegistroPeriodo,
      'descoberta.diasComRegistroPeriodo',
    ),
    diasComRegistroComparacao: exigirNumero(
      resposta.diasComRegistroComparacao,
      'descoberta.diasComRegistroComparacao',
    ),
    registros: resposta.registros.map(mapearRegistroDescoberta),
  };
}

function mapearHoje(resposta: HojeResposta): HojeLeitura {
  return {
    dia: exigirDataLocalIso(resposta.dia, 'hoje.dia'),
    geradoEm: exigirData(resposta.geradoEm, 'hoje.geradoEm'),
    compromissos: resposta.compromissos.map(mapearCompromisso),
    proximoCompromisso: mapearProximoCompromisso(resposta.proximoCompromisso),
    proximaTarefa: mapearProximaTarefa(resposta.proximaTarefa),
    indicadores: mapearIndicadores(resposta.indicadores),
    descoberta: mapearDescoberta(resposta.descoberta),
  };
}

export function obterHoje(): Promise<HojeLeitura> {
  return executar(async () => mapearHoje(await apiHoje.lerHoje()));
}

export function criarCompromisso(entrada: CriarCompromissoEntrada): Promise<Compromisso> {
  return executar(async () => {
    const resposta = await apiHoje.criarCompromisso({
      criarCompromissoRequisicao: {
        titulo: entrada.titulo,
        inicio: entrada.inicio,
        fim: entrada.fim,
      },
    });
    return mapearCompromisso(resposta);
  });
}

export async function removerCompromisso(id: string): Promise<void> {
  await executar(async () => {
    await apiHoje.removerCompromisso({ id });
  });
}

function tipoItemCapturaDe(valor: string | null | undefined): TipoItemCaptura {
  if (valor === 'tarefa' || valor === 'estudo') return valor;
  throw new Error('Resposta da API com tipo de item de captura inválido.');
}

function statusItemCapturaDe(valor: string | null | undefined): StatusItemCaptura {
  if (
    valor === 'pronto' ||
    valor === 'pendente_duplicata' ||
    valor === 'pendente_revisao' ||
    valor === 'invalido'
  ) {
    return valor;
  }
  throw new Error('Resposta da API com status de item de captura inválido.');
}

function mapearItemCaptura(resposta: ItemCapturaResposta): ItemCaptura {
  return {
    id: exigirTexto(resposta.id, 'captura.item.id'),
    ordem: exigirNumero(resposta.ordem, 'captura.item.ordem'),
    trecho: exigirTexto(resposta.trecho, 'captura.item.trecho'),
    tipo: tipoItemCapturaDe(resposta.tipo),
    titulo: exigirTexto(resposta.titulo, 'captura.item.titulo'),
    estimativaMinutos: resposta.estimativaMinutos ?? null,
    referenciaUrl: resposta.referenciaUrl ?? null,
    origemAmbigua: resposta.origemAmbigua === true,
    ambiguidadeResolvida: resposta.ambiguidadeResolvida === true,
    forcarNovo: resposta.forcarNovo === true,
    status: statusItemCapturaDe(resposta.status),
    motivo: exigirTexto(resposta.motivo, 'captura.item.motivo'),
    erros: resposta.erros.map((erro) => ({
      campo: exigirTexto(erro.campo, 'captura.item.erro.campo'),
      mensagem: exigirTexto(erro.mensagem, 'captura.item.erro.mensagem'),
    })),
  };
}

function mapearCaptura(resposta: CapturaResposta): Captura {
  const status = resposta.status;
  if (status !== 'aberta' && status !== 'confirmada') {
    throw new Error('Resposta da API com status de captura inválido.');
  }
  return {
    id: exigirTexto(resposta.id, 'captura.id'),
    textoOriginal: exigirTexto(resposta.textoOriginal, 'captura.textoOriginal'),
    status,
    criadaEm: exigirData(resposta.criadaEm, 'captura.criadaEm'),
    atualizadaEm: exigirData(resposta.atualizadaEm, 'captura.atualizadaEm'),
    itens: resposta.itens.map(mapearItemCaptura),
  };
}

function mapearConfirmacao(resposta: ConfirmacaoResposta): ConfirmacaoCaptura {
  const itensCriados: ItemCriado[] = resposta.itensCriados.map((criado) => ({
    tipo: tipoItemCapturaDe(criado.tipo),
    titulo: exigirTexto(criado.titulo, 'captura.criado.titulo'),
    referenciaId: exigirTexto(criado.referenciaId, 'captura.criado.referenciaId'),
  }));
  return {
    capturaId: exigirTexto(resposta.capturaId, 'captura.confirmacao.capturaId'),
    chaveIdempotencia: exigirTexto(
      resposta.chaveIdempotencia,
      'captura.confirmacao.chaveIdempotencia',
    ),
    itensCriados,
    captura: resposta.captura === null ? null : mapearCaptura(resposta.captura),
  };
}

export function obterRascunhoCaptura(): Promise<Captura | null> {
  return executar(async () => {
    const resposta = await apiCapturas.lerRascunhoCaptura();
    return resposta.captura === null ? null : mapearCaptura(resposta.captura);
  });
}

export function criarCaptura(texto: string, chaveIdempotencia: string): Promise<Captura> {
  return executar(async () => {
    const resposta = await apiCapturas.criarCaptura({
      criarCapturaRequisicao: { texto, chaveIdempotencia },
    });
    return mapearCaptura(resposta);
  });
}

export function editarItemCaptura(
  capturaId: string,
  itemId: string,
  entrada: EditarItemCapturaEntrada,
): Promise<Captura> {
  return executar(async () => {
    const resposta = await apiCapturas.editarItemCaptura({
      id: capturaId,
      itemId,
      editarItemCapturaRequisicao: {
        titulo: entrada.titulo,
        tipo:
          entrada.tipo === 'estudo'
            ? EditarItemCapturaRequisicaoTipoEnum.estudo
            : EditarItemCapturaRequisicaoTipoEnum.tarefa,
        estimativaMinutos: entrada.estimativaMinutos,
        referenciaUrl: entrada.referenciaUrl,
      },
    });
    return mapearCaptura(resposta);
  });
}

export function manterItemCapturaComoNovo(capturaId: string, itemId: string): Promise<Captura> {
  return executar(async () => {
    const resposta = await apiCapturas.manterItemCapturaComoNovo({ id: capturaId, itemId });
    return mapearCaptura(resposta);
  });
}

export function confirmarInterpretacaoItemCaptura(
  capturaId: string,
  itemId: string,
): Promise<Captura> {
  return executar(async () => {
    const resposta = await apiCapturas.confirmarInterpretacaoItemCaptura({
      id: capturaId,
      itemId,
    });
    return mapearCaptura(resposta);
  });
}

export function descartarItemCaptura(capturaId: string, itemId: string): Promise<Captura> {
  return executar(async () => {
    const resposta = await apiCapturas.descartarItemCaptura({ id: capturaId, itemId });
    return mapearCaptura(resposta);
  });
}

export function confirmarCaptura(
  capturaId: string,
  chaveIdempotencia: string,
): Promise<ConfirmacaoCaptura> {
  return executar(async () => {
    const resposta = await apiCapturas.confirmarCaptura({
      id: capturaId,
      confirmarCapturaRequisicao: { chaveIdempotencia },
    });
    return mapearConfirmacao(resposta);
  });
}

export async function descartarCaptura(capturaId: string): Promise<void> {
  await executar(async () => {
    await apiCapturas.descartarCaptura({ id: capturaId });
  });
}

function statusItemEstudoDe(valor: string | null | undefined): StatusItemEstudo {
  if (valor === 'na_fila' || valor === 'em_foco' || valor === 'concluido') return valor;
  throw new Error('Resposta da API com status de item de estudo inválido.');
}

function decisaoConclusaoDe(valor: string | null | undefined): DecisaoConclusao {
  if (valor === 'nao_informar' || valor === 'concluir' || valor === 'continua') return valor;
  throw new Error('Resposta da API com decisão de conclusão inválida.');
}

function dificuldadeEstudoDe(valor: string | null | undefined): DificuldadeEstudo | null {
  if (valor === null || valor === undefined) return null;
  if (valor === 'tranquila' || valor === 'alguma_dificuldade' || valor === 'dificil') return valor;
  throw new Error('Resposta da API com dificuldade de estudo inválida.');
}

function dataLocalDeIso(iso: string): Date {
  const partes = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso);
  if (partes === null) {
    throw new Error(`Data local inválida: ${iso}`);
  }
  const ano = Number(partes[1]);
  const mes = Number(partes[2]);
  const dia = Number(partes[3]);
  const data = new Date(0);
  data.setFullYear(ano, mes - 1, dia);
  data.setHours(0, 0, 0, 0);
  if (data.getFullYear() !== ano || data.getMonth() !== mes - 1 || data.getDate() !== dia) {
    throw new Error(`Data local inválida: ${iso}`);
  }
  return data;
}

function dataLocalOuNula(valor: Date | null | undefined, campo: string): string | null {
  if (valor === null || valor === undefined) return null;
  return exigirDataLocalIso(valor, campo);
}

function dataLocalParaEnvio(iso: string | null): Date | null {
  return iso === null ? null : dataLocalDeIso(iso);
}

function mapearSessaoEstudo(resposta: SessaoEstudoResposta): SessaoEstudo {
  return {
    sessaoFocoId: exigirTexto(resposta.sessaoFocoId, 'sessaoEstudo.sessaoFocoId'),
    iniciadaEm: exigirData(resposta.iniciadaEm, 'sessaoEstudo.iniciadaEm'),
    encerradaEm: exigirData(resposta.encerradaEm, 'sessaoEstudo.encerradaEm'),
    duracaoTrabalhadaMs: exigirNumero(
      resposta.duracaoTrabalhadaMs,
      'sessaoEstudo.duracaoTrabalhadaMs',
    ),
    decisaoConclusao: decisaoConclusaoDe(resposta.decisaoConclusao),
    dificuldade: dificuldadeEstudoDe(resposta.dificuldade),
  };
}

function mapearItemEstudo(resposta: ItemEstudoResposta): ItemEstudo {
  return {
    id: exigirTexto(resposta.id, 'estudo.id'),
    tarefaId: exigirTexto(resposta.tarefaId, 'estudo.tarefaId'),
    titulo: exigirTexto(resposta.titulo, 'estudo.titulo'),
    estimativaMinutos: resposta.estimativaMinutos ?? null,
    referenciaUrl: resposta.referenciaUrl ?? null,
    posicao: exigirNumero(resposta.posicao, 'estudo.posicao'),
    status: statusItemEstudoDe(resposta.status),
    proximaRevisao: dataLocalOuNula(resposta.proximaRevisao, 'estudo.proximaRevisao'),
    criadoEm: exigirData(resposta.criadoEm, 'estudo.criadoEm'),
    atualizadoEm: exigirData(resposta.atualizadoEm, 'estudo.atualizadoEm'),
    versao: exigirNumero(resposta.versao, 'estudo.versao'),
    totalSessoes: exigirNumero(resposta.totalSessoes, 'estudo.totalSessoes'),
    totalDuracaoMs: exigirNumero(resposta.totalDuracaoMs, 'estudo.totalDuracaoMs'),
    sessoes: resposta.sessoes.map(mapearSessaoEstudo),
  };
}

function mapearEstudos(resposta: EstudosResposta): EstudosLeitura {
  const resumo: ResumoEstudo = {
    totalSessoes: exigirNumero(resposta.resumo.totalSessoes, 'estudos.resumo.totalSessoes'),
    totalDuracaoMs: exigirNumero(resposta.resumo.totalDuracaoMs, 'estudos.resumo.totalDuracaoMs'),
  };
  return {
    itens: resposta.itens.map(mapearItemEstudo),
    resumo,
  };
}

function mapearSessaoEstudoEmAndamento(
  resposta: SessaoEstudoEmAndamentoResposta,
): SessaoEstudoEmAndamento {
  const status = resposta.statusSessao;
  if (status !== 'ativa' && status !== 'pausada') {
    throw new Error('Resposta da API com status de sessão de estudo inválido.');
  }
  return {
    itemId: exigirTexto(resposta.itemId, 'sessaoEstudo.itemId'),
    itemTitulo: exigirTexto(resposta.itemTitulo, 'sessaoEstudo.itemTitulo'),
    sessaoFocoId: exigirTexto(resposta.sessaoFocoId, 'sessaoEstudo.sessaoFocoId'),
    statusSessao: status,
    iniciadaEm: exigirData(resposta.iniciadaEm, 'sessaoEstudo.iniciadaEm'),
    duracaoTrabalhadaMs: exigirNumero(
      resposta.duracaoTrabalhadaMs,
      'sessaoEstudo.duracaoTrabalhadaMs',
    ),
  };
}

function mapearSessaoEstudoEncerrada(
  resposta: SessaoEstudoEncerradaResposta,
): SessaoEstudoEncerrada {
  return {
    item: mapearItemEstudo(resposta.item),
    sessao: mapearSessaoEstudo(resposta.sessao),
  };
}

export function listarEstudos(): Promise<EstudosLeitura> {
  return executar(async () => mapearEstudos(await apiEstudos.listarEstudos()));
}

export function criarEstudo(entrada: CriarEstudoEntrada): Promise<ItemEstudo> {
  return executar(async () => {
    const resposta = await apiEstudos.criarEstudo({
      criarItemEstudoRequisicao: {
        titulo: entrada.titulo,
        estimativaMinutos: entrada.estimativaMinutos,
        referenciaUrl: entrada.referenciaUrl,
        proximaRevisao: dataLocalParaEnvio(entrada.proximaRevisao),
      },
    });
    return mapearItemEstudo(resposta);
  });
}

export function moverEstudo(id: string, direcao: 'cima' | 'baixo'): Promise<EstudosLeitura> {
  return executar(async () => {
    const resposta = await apiEstudos.moverEstudo({
      id,
      moverItemEstudoRequisicao: {
        direcao:
          direcao === 'cima'
            ? MoverItemEstudoRequisicaoDirecaoEnum.cima
            : MoverItemEstudoRequisicaoDirecaoEnum.baixo,
      },
    });
    return mapearEstudos(resposta);
  });
}

export async function removerEstudo(id: string): Promise<void> {
  await executar(async () => {
    await apiEstudos.removerEstudo({ id });
  });
}

export function restaurarEstudo(id: string): Promise<ItemEstudo> {
  return executar(async () => mapearItemEstudo(await apiEstudos.restaurarEstudo({ id })));
}

export function reabrirEstudo(id: string): Promise<ItemEstudo> {
  return executar(async () => mapearItemEstudo(await apiEstudos.reabrirEstudo({ id })));
}

export function iniciarSessaoEstudo(id: string): Promise<SessaoEstudoEmAndamento> {
  return executar(async () =>
    mapearSessaoEstudoEmAndamento(await apiEstudos.iniciarSessaoEstudo({ id })),
  );
}

export function pausarSessaoEstudo(
  id: string,
  sessaoFocoId: string,
): Promise<SessaoEstudoEmAndamento> {
  return executar(async () =>
    mapearSessaoEstudoEmAndamento(await apiEstudos.pausarSessaoEstudo({ id, sessaoFocoId })),
  );
}

export function retomarSessaoEstudo(
  id: string,
  sessaoFocoId: string,
): Promise<SessaoEstudoEmAndamento> {
  return executar(async () =>
    mapearSessaoEstudoEmAndamento(await apiEstudos.retomarSessaoEstudo({ id, sessaoFocoId })),
  );
}

export function encerrarSessaoEstudo(
  id: string,
  sessaoFocoId: string,
  entrada: EncerrarSessaoEstudoEntrada,
): Promise<SessaoEstudoEncerrada> {
  return executar(async () => {
    const resposta = await apiEstudos.encerrarSessaoEstudo({
      id,
      sessaoFocoId,
      encerrarSessaoEstudoRequisicao: {
        decisaoConclusao:
          entrada.decisaoConclusao === 'concluir'
            ? EncerrarSessaoEstudoRequisicaoDecisaoConclusaoEnum.concluir
            : entrada.decisaoConclusao === 'continua'
              ? EncerrarSessaoEstudoRequisicaoDecisaoConclusaoEnum.continua
              : EncerrarSessaoEstudoRequisicaoDecisaoConclusaoEnum.nao_informar,
        dificuldade:
          entrada.dificuldade === 'tranquila'
            ? EncerrarSessaoEstudoRequisicaoDificuldadeEnum.tranquila
            : entrada.dificuldade === 'alguma_dificuldade'
              ? EncerrarSessaoEstudoRequisicaoDificuldadeEnum.alguma_dificuldade
              : entrada.dificuldade === 'dificil'
                ? EncerrarSessaoEstudoRequisicaoDificuldadeEnum.dificil
                : null,
        proximaRevisao: dataLocalParaEnvio(entrada.proximaRevisao),
      },
    });
    return mapearSessaoEstudoEncerrada(resposta);
  });
}
