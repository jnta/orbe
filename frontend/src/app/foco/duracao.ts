import type { SessaoFoco } from '../../api/modelos';

/**
 * Tempo de foco exibido: usa a duração calculada pelo servidor (fonte única da regra, a partir
 * dos intervalos persistidos) e acrescenta apenas o delta monotônico de apresentação desde a
 * resposta enquanto a sessão está ATIVA. Sessão pausada/encerrada não avança. O relógio
 * monotônico é injetado para o teste e vem de performance.now() na UI, nunca de Date.now().
 */
export function tempoExibidoMs(
  sessao: Pick<SessaoFoco, 'status' | 'duracaoTrabalhadaMs' | 'recebidaEmMs'>,
  agoraMonotonicoMs: number,
): number {
  const base = Math.max(0, sessao.duracaoTrabalhadaMs);
  if (sessao.status !== 'ativa') {
    return base;
  }
  const delta = Math.max(0, agoraMonotonicoMs - sessao.recebidaEmMs);
  return base + delta;
}

export function formatarCronometro(ms: number): string {
  const totalSegundos = Math.max(0, Math.floor(ms / 1000));
  const horas = Math.floor(totalSegundos / 3600);
  const minutos = Math.floor((totalSegundos % 3600) / 60);
  const segundos = totalSegundos % 60;
  return [horas, minutos, segundos].map((parte) => String(parte).padStart(2, '0')).join(':');
}

export function formatarDataHora(iso: string): string {
  const data = new Date(iso);
  if (Number.isNaN(data.getTime())) return 'Data inválida';
  return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(data);
}

export function formatarDataLonga(data: Date): string {
  return new Intl.DateTimeFormat('pt-BR', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  }).format(data);
}

export function mensagemDeErro(erro: unknown): string {
  if (erro instanceof Error && erro.message.length > 0) return erro.message;
  return 'Não foi possível concluir a ação.';
}
