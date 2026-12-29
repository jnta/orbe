import { AutenticaoApi, Configuration, FocoApi, ResponseError, TarefasApi } from './generated';
import type {
  IntervaloResposta,
  ProblemDetails,
  SessaoFocoResposta,
  SessaoHistoricoResposta,
  TarefaResposta,
} from './generated';
import type {
  Intervalo,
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
