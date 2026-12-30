import type { Descoberta, SemanaDescoberta } from '../../api/modelos';

interface PartesData {
  ano: number;
  mes: number;
  dia: number;
}

function partesDataLocal(diaIso: string): PartesData | null {
  const encontrada = /^(\d{4})-(\d{2})-(\d{2})$/.exec(diaIso);
  if (encontrada === null) return null;
  const ano = Number(encontrada[1]);
  const mes = Number(encontrada[2]);
  const dia = Number(encontrada[3]);
  if (!Number.isFinite(ano) || !Number.isFinite(mes) || !Number.isFinite(dia)) return null;
  const data = new Date(ano, mes - 1, dia);
  if (data.getFullYear() !== ano || data.getMonth() !== mes - 1 || data.getDate() !== dia) {
    return null;
  }
  return { ano, mes, dia };
}

function doisDigitos(valor: number): string {
  return String(valor).padStart(2, '0');
}

export function formatarDataLocalLonga(diaIso: string): string {
  const partes = partesDataLocal(diaIso);
  if (partes === null) return diaIso;
  return new Intl.DateTimeFormat('pt-BR', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  }).format(new Date(partes.ano, partes.mes - 1, partes.dia));
}

export function formatarDiaMes(diaIso: string): string {
  const partes = partesDataLocal(diaIso);
  if (partes === null) return diaIso;
  return `${doisDigitos(partes.dia)}/${doisDigitos(partes.mes)}`;
}

function mesAbreviado(partes: PartesData): string {
  return new Intl.DateTimeFormat('pt-BR', { month: 'short' })
    .format(new Date(partes.ano, partes.mes - 1, 1))
    .replace('.', '');
}

export function formatarPeriodoCurto(inicioIso: string, fimIso: string): string {
  const inicio = partesDataLocal(inicioIso);
  const fim = partesDataLocal(fimIso);
  if (inicio === null || fim === null) return `${inicioIso}–${fimIso}`;
  if (inicio.ano === fim.ano && inicio.mes === fim.mes) {
    if (inicio.dia === fim.dia) {
      return `${inicio.dia} ${mesAbreviado(inicio)}`;
    }
    return `${inicio.dia}–${fim.dia} ${mesAbreviado(inicio)}`;
  }
  if (inicio.ano === fim.ano) {
    return `${inicio.dia} ${mesAbreviado(inicio)}–${fim.dia} ${mesAbreviado(fim)}`;
  }
  return `${inicio.dia} ${mesAbreviado(inicio)} ${inicio.ano}–${fim.dia} ${mesAbreviado(fim)} ${fim.ano}`;
}

/**
 * Formata duração em ms para leitura. Zero observado é "0 min"; duração positiva menor que um
 * minuto é "< 1 min" para não se confundir com zero.
 */
export function formatarMinutos(ms: number): string {
  if (!Number.isFinite(ms) || ms <= 0) return '0 min';
  const totalMinutos = Math.round(ms / 60_000);
  if (totalMinutos === 0) return '< 1 min';
  const horas = Math.floor(totalMinutos / 60);
  const minutos = totalMinutos % 60;
  if (horas === 0) return `${minutos} min`;
  if (minutos === 0) return `${horas} h`;
  return `${horas} h ${minutos} min`;
}

export function formatarHoraInstant(iso: string): string {
  const data = new Date(iso);
  if (Number.isNaN(data.getTime())) return '';
  return new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit' }).format(data);
}

export function rotuloSemana(semana: SemanaDescoberta): string {
  return semana === 'atual' ? 'Atual' : 'Anterior';
}

export interface TextoDescoberta {
  titulo: string;
  periodo: string;
  comparacao: string;
  nota: string;
}

export function descreverDescoberta(descoberta: Descoberta): TextoDescoberta {
  const periodo = formatarPeriodoCurto(descoberta.periodoInicio, descoberta.periodoFim);
  const comparacao = formatarPeriodoCurto(descoberta.comparacaoInicio, descoberta.comparacaoFim);
  const totalPeriodo = formatarMinutos(descoberta.totalPeriodoMs);
  const totalComparacao = formatarMinutos(descoberta.totalComparacaoMs);
  return {
    titulo: `O foco registrado de ${periodo} somou ${totalPeriodo}, contra ${totalComparacao} de ${comparacao}.`,
    periodo,
    comparacao,
    nota: 'Os dados mostram associação nos registros; não indicam causa.',
  };
}
