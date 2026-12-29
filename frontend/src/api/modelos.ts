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
