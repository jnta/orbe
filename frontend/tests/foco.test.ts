import { describe, expect, it } from 'vitest';
import type { Intervalo } from '../src/api/modelos';
import { calcularDuracaoTrabalhadaMs, formatarCronometro } from '../src/app/foco/duracao';

function intervalo(tipo: Intervalo['tipo'], inicioIso: string, fimIso: string | null): Intervalo {
  return { id: `${tipo}-${inicioIso}`, tipo, inicioEm: inicioIso, fimEm: fimIso };
}

const INICIO = '2026-12-29T12:00:00.000Z';
const EM = (segundos: number) => new Date(Date.parse(INICIO) + segundos * 1000).toISOString();

describe('calcularDuracaoTrabalhadaMs', () => {
  it('soma o intervalo de trabalho aberto até agora', () => {
    const sessao = {
      intervalos: [intervalo('trabalho', INICIO, null)],
    };
    expect(calcularDuracaoTrabalhadaMs(sessao, Date.parse(EM(12)))).toBe(12_000);
  });

  it('desconta pausas entre trabalhos e usa apenas os intervalos de trabalho', () => {
    const sessao = {
      intervalos: [
        intervalo('trabalho', EM(0), EM(2)),
        intervalo('pausa', EM(2), EM(10)),
        intervalo('trabalho', EM(10), null),
      ],
    };
    expect(calcularDuracaoTrabalhadaMs(sessao, Date.parse(EM(13)))).toBe(5_000);
  });

  it('mantém o tempo constante durante a pausa', () => {
    const sessao = {
      intervalos: [intervalo('trabalho', EM(0), EM(4)), intervalo('pausa', EM(4), null)],
    };
    expect(calcularDuracaoTrabalhadaMs(sessao, Date.parse(EM(4)))).toBe(4_000);
    expect(calcularDuracaoTrabalhadaMs(sessao, Date.parse(EM(400)))).toBe(4_000);
  });

  it('nunca devolve duração negativa se o relógio local estiver antes do início', () => {
    const sessao = {
      intervalos: [intervalo('trabalho', EM(30), null)],
    };
    expect(calcularDuracaoTrabalhadaMs(sessao, Date.parse(EM(0)))).toBe(0);
  });

  it('ignora intervalos com datas inválidas', () => {
    const sessao = {
      intervalos: [
        intervalo('trabalho', 'data-invalida', null),
        intervalo('trabalho', EM(0), EM(1)),
      ],
    };
    expect(calcularDuracaoTrabalhadaMs(sessao, Date.parse(EM(5)))).toBe(1_000);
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
