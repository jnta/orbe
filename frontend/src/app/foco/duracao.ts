import type { SessaoFoco } from '../../api/modelos';

/**
 * Apresentação do tempo de foco a partir dos intervalos persistidos (nunca de um contador
 * acumulado em setInterval): soma somente intervalos de trabalho; pausas não contam e o resultado
 * nunca é negativo. A regra canônica vive no backend; aqui é exibição ao vivo do mesmo modelo.
 */
export function calcularDuracaoTrabalhadaMs(
  sessao: Pick<SessaoFoco, 'intervalos'>,
  agoraMs: number,
): number {
  let total = 0;
  for (const intervalo of sessao.intervalos) {
    if (intervalo.tipo !== 'trabalho') continue;
    const inicio = Date.parse(intervalo.inicioEm);
    if (Number.isNaN(inicio)) continue;
    let fim: number;
    if (intervalo.fimEm === null) {
      fim = Math.max(inicio, agoraMs);
    } else {
      fim = Date.parse(intervalo.fimEm);
      if (Number.isNaN(fim)) continue;
    }
    total += Math.max(0, fim - inicio);
  }
  return total;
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
