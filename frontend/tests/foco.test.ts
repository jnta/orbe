import { describe, expect, it } from 'vitest';
import { formatarCronometro, tempoExibidoMs } from '../src/app/foco/duracao';

function sessao(
  status: 'ativa' | 'pausada' | 'encerrada',
  duracaoTrabalhadaMs: number,
  recebidaEmMs: number,
) {
  return { status, duracaoTrabalhadaMs, recebidaEmMs };
}

describe('tempoExibidoMs (base do servidor + tick monotônico)', () => {
  it('usa a duração do servidor como base enquanto a sessão está ativa', () => {
    const ativa = sessao('ativa', 3_000, 1_000);

    expect(tempoExibidoMs(ativa, 1_000)).toBe(3_000);
    expect(tempoExibidoMs(ativa, 2_500)).toBe(4_500);
  });

  it('não depende do relógio de parede do cliente: só do delta monotônico recebido', () => {
    // Duas sessões com a mesma base e o mesmo delta exibem o mesmo tempo, qualquer que seja a
    // "parede"; o servidor é quem calcula a duração a partir dos intervalos.
    const comRelogioLocalAtrasado = sessao('ativa', 12_000, 50_000);
    const comRelogioLocalAdiantado = sessao('ativa', 12_000, 10);

    expect(tempoExibidoMs(comRelogioLocalAtrasado, 51_250)).toBe(13_250);
    expect(tempoExibidoMs(comRelogioLocalAdiantado, 1_260)).toBe(13_250);
  });

  it('não avança quando a sessão está pausada ou encerrada', () => {
    expect(tempoExibidoMs(sessao('pausada', 4_000, 1_000), 60_000)).toBe(4_000);
    expect(tempoExibidoMs(sessao('encerrada', 7_500, 1_000), 60_000)).toBe(7_500);
  });

  it('mantém o delta monotônico não negativo e a base não negativa', () => {
    expect(tempoExibidoMs(sessao('ativa', 3_000, 5_000), 4_000)).toBe(3_000);
    expect(tempoExibidoMs(sessao('ativa', -500, 1_000), 1_200)).toBe(200);
  });
});

describe('formatarCronometro', () => {
  it('formata horas, minutos e segundos com dois dígitos', () => {
    expect(formatarCronometro(0)).toBe('00:00:00');
    expect(formatarCronometro(59_999)).toBe('00:00:59');
    expect(formatarCronometro(3_661_000)).toBe('01:01:01');
    expect(formatarCronometro(360_000_000)).toBe('100:00:00');
  });

  it('não formata tempo negativo', () => {
    expect(formatarCronometro(-5000)).toBe('00:00:00');
  });
});
