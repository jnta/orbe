import {
  AutenticaoApi,
  Configuration,
  FocoApi,
  HojeApi,
  ResponseError,
  TarefasApi,
} from './generated';
import type {
  CompromissoResposta,
  DescobertaResposta,
  HojeResposta,
  IndicadoresResposta,
  IntervaloResposta,
  ProblemDetails,
  ProximaTarefaResposta,
  ProximoCompromissoResposta,
  RegistroDescobertaResposta,
  SessaoFocoResposta,
  SessaoHistoricoResposta,
  TarefaResposta,
} from './generated';
import type {
  Compromisso,
  CriarCompromissoEntrada,
  Descoberta,
  HojeLeitura,
  IndicadoresHoje,
  Intervalo,
  ProximaTarefa,
  ProximoCompromisso,
  RegistroDescoberta,
  SessaoAtiva,
  SessaoFoco,
  SessaoHistorico,
  SessaoUsuario,
  StatusSessao,
  StatusTarefa,
  Tarefa,
  TipoIntervalo,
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
