export type StatusTarefa = 'aberta' | 'concluida';
export type StatusSessao = 'ativa' | 'pausada' | 'encerrada';
export type TipoIntervalo = 'trabalho' | 'pausa';

export interface Tarefa {
  id: string;
  titulo: string;
  status: StatusTarefa;
  criadaEm: string;
  atualizadaEm: string;
  versao: number;
}

export interface Intervalo {
  id: string;
  tipo: TipoIntervalo;
  inicioEm: string;
  fimEm: string | null;
}

export interface SessaoFoco {
  id: string;
  tarefaId: string;
  tarefaTitulo: string;
  status: StatusSessao;
  iniciadaEm: string;
  encerradaEm: string | null;
  /** Duração calculada pelo servidor a partir dos intervalos persistidos (base do relógio). */
  duracaoTrabalhadaMs: number;
  /**
   * Marca monotônica (performance.now) de quando a resposta que trouxe duracaoTrabalhadaMs
   * chegou ao cliente. Serve apenas para o tick de apresentação enquanto a sessão está ativa;
   * a regra de duração continua no backend.
   */
  recebidaEmMs: number;
  intervalos: Intervalo[];
  versao: number;
}

export interface SessaoAtiva {
  ativa: boolean;
  sessao: SessaoFoco | null;
}

export interface SessaoHistorico {
  id: string;
  tarefaId: string;
  tarefaTitulo: string;
  iniciadaEm: string;
  encerradaEm: string;
  duracaoTrabalhadaMs: number;
}

export interface SessaoUsuario {
  autenticado: boolean;
  usuario: string | null;
}

export type SemanaDescoberta = 'atual' | 'anterior';

export interface Compromisso {
  id: string;
  titulo: string;
  dia: string;
  inicio: string;
  fim: string | null;
  criadoEm: string;
}

export interface ProximaTarefa {
  id: string;
  titulo: string;
}

export interface ProximoCompromisso {
  compromisso: Compromisso;
  emAndamento: boolean;
}

export interface IndicadoresHoje {
  focoTrabalhadoMs: number | null;
  tempoReservadoMs: number | null;
  compromissosSemDuracao: number;
  tarefasConcluidasHoje: number | null;
}

export interface RegistroDescoberta {
  dia: string;
  semana: SemanaDescoberta;
  duracaoMs: number;
}

export interface Descoberta {
  periodoInicio: string;
  periodoFim: string;
  comparacaoInicio: string;
  comparacaoFim: string;
  totalPeriodoMs: number;
  totalComparacaoMs: number;
  diasComRegistroPeriodo: number;
  diasComRegistroComparacao: number;
  registros: RegistroDescoberta[];
}

export interface HojeLeitura {
  dia: string;
  geradoEm: string;
  compromissos: Compromisso[];
  proximoCompromisso: ProximoCompromisso | null;
  proximaTarefa: ProximaTarefa | null;
  indicadores: IndicadoresHoje;
  descoberta: Descoberta | null;
}

export interface CriarCompromissoEntrada {
  titulo: string;
  inicio: string;
  fim: string | null;
}
