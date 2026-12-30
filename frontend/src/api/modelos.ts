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

export type TipoItemCaptura = 'tarefa' | 'estudo';

export type StatusItemCaptura = 'pronto' | 'pendente_duplicata' | 'pendente_revisao' | 'invalido';

interface ErroDeItemCaptura {
  campo: string;
  mensagem: string;
}

export interface ItemCaptura {
  id: string;
  ordem: number;
  trecho: string;
  tipo: TipoItemCaptura;
  titulo: string;
  estimativaMinutos: number | null;
  referenciaUrl: string | null;
  origemAmbigua: boolean;
  ambiguidadeResolvida: boolean;
  forcarNovo: boolean;
  status: StatusItemCaptura;
  motivo: string;
  erros: ErroDeItemCaptura[];
}

export interface Captura {
  id: string;
  textoOriginal: string;
  status: 'aberta' | 'confirmada';
  criadaEm: string;
  atualizadaEm: string;
  itens: ItemCaptura[];
}

export interface ItemCriado {
  tipo: TipoItemCaptura;
  titulo: string;
  referenciaId: string;
}

export interface ConfirmacaoCaptura {
  capturaId: string;
  chaveIdempotencia: string;
  itensCriados: ItemCriado[];
  captura: Captura | null;
}

export interface EditarItemCapturaEntrada {
  titulo: string;
  tipo: TipoItemCaptura;
  estimativaMinutos: number | null;
  referenciaUrl: string | null;
}

export type StatusItemEstudo = 'na_fila' | 'em_foco' | 'concluido';
export type DecisaoConclusao = 'nao_informar' | 'concluir' | 'continua';
export type DificuldadeEstudo = 'tranquila' | 'alguma_dificuldade' | 'dificil';

export interface SessaoEstudo {
  sessaoFocoId: string;
  iniciadaEm: string;
  encerradaEm: string;
  duracaoTrabalhadaMs: number;
  decisaoConclusao: DecisaoConclusao;
  dificuldade: DificuldadeEstudo | null;
}

export interface ItemEstudo {
  id: string;
  tarefaId: string;
  titulo: string;
  estimativaMinutos: number | null;
  referenciaUrl: string | null;
  posicao: number;
  status: StatusItemEstudo;
  proximaRevisao: string | null;
  criadoEm: string;
  atualizadoEm: string;
  versao: number;
  totalSessoes: number;
  totalDuracaoMs: number;
  sessoes: SessaoEstudo[];
}

export interface ResumoEstudo {
  totalSessoes: number;
  totalDuracaoMs: number;
}

export interface EstudosLeitura {
  itens: ItemEstudo[];
  resumo: ResumoEstudo;
}

export interface SessaoEstudoEmAndamento {
  itemId: string;
  itemTitulo: string;
  sessaoFocoId: string;
  statusSessao: 'ativa' | 'pausada';
  iniciadaEm: string;
  duracaoTrabalhadaMs: number;
}

export interface SessaoEstudoEncerrada {
  item: ItemEstudo;
  sessao: SessaoEstudo;
}

export interface CriarEstudoEntrada {
  titulo: string;
  estimativaMinutos: number | null;
  referenciaUrl: string | null;
  proximaRevisao: string | null;
}

export interface EncerrarSessaoEstudoEntrada {
  decisaoConclusao: DecisaoConclusao;
  dificuldade: DificuldadeEstudo | null;
  proximaRevisao: string | null;
}
