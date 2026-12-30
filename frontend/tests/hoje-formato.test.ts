import { describe, expect, it } from 'vitest';
import type { Descoberta } from '../src/api/modelos';
import {
  descreverDescoberta,
  formatarDataLocalLonga,
  formatarDiaMes,
  formatarMinutos,
  formatarPeriodoCurto,
  rotuloSemana,
} from '../src/modules/today/formato';

const DESCOBERTA: Descoberta = {
  periodoInicio: '2026-12-22',
  periodoFim: '2026-12-28',
  comparacaoInicio: '2026-12-15',
  comparacaoFim: '2026-12-21',
  totalPeriodoMs: 4 * 60 * 60_000,
  totalComparacaoMs: 2 * 60 * 60_000,
  diasComRegistroPeriodo: 4,
  diasComRegistroComparacao: 4,
  registros: [
    { dia: '2026-12-22', semana: 'atual', duracaoMs: 60 * 60_000 },
    { dia: '2026-12-15', semana: 'anterior', duracaoMs: 30 * 60_000 },
  ],
};

describe('formato de Hoje', () => {
  it('formata a data local longa em português sem deslocar o dia', () => {
    const texto = formatarDataLocalLonga('2026-12-29');

    expect(texto).toContain('terça-feira');
    expect(texto).toContain('29');
    expect(texto).toContain('dezembro');
    expect(texto).toContain('2026');
  });

  it('formata períodos curtos e dias com mês', () => {
    expect(formatarPeriodoCurto('2026-12-22', '2026-12-28')).toBe('22–28 dez');
    expect(formatarPeriodoCurto('2026-12-28', '2027-01-03')).toBe('28 dez 2026–3 jan 2027');
    expect(formatarPeriodoCurto('2026-12-22', '2026-12-22')).toBe('22 dez');
    expect(formatarDiaMes('2026-12-05')).toBe('05/12');
  });

  it('distingue zero observado de duração positiva em minutos', () => {
    expect(formatarMinutos(0)).toBe('0 min');
    expect(formatarMinutos(10_000)).toBe('< 1 min');
    expect(formatarMinutos(60_000)).toBe('1 min');
    expect(formatarMinutos(90 * 60_000)).toBe('1 h 30 min');
    expect(formatarMinutos(2 * 60 * 60_000)).toBe('2 h');
    expect(formatarMinutos(-500)).toBe('0 min');
  });

  it('descreve a descoberta com período explícito e sem afirmar causalidade', () => {
    const texto = descreverDescoberta(DESCOBERTA);

    expect(texto.titulo).toContain('22–28 dez');
    expect(texto.titulo).toContain('15–21 dez');
    expect(texto.titulo).toContain('4 h');
    expect(texto.titulo).toContain('2 h');
    expect(texto.nota).toBe('Os dados mostram associação nos registros; não indicam causa.');
    expect(texto.titulo.toLowerCase()).not.toContain('porque');
    expect(rotuloSemana('atual')).toBe('Atual');
    expect(rotuloSemana('anterior')).toBe('Anterior');
  });
});
