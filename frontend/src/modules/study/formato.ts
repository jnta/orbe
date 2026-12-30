import type { CriarEstudoEntrada } from '../../api/modelos';

type CampoFormularioEstudo = 'titulo' | 'estimativa' | 'referencia' | 'revisao';

interface ErroFormularioEstudo {
  campo: CampoFormularioEstudo;
  mensagem: string;
}

export interface ValoresFormularioEstudo {
  titulo: string;
  estimativa: string;
  referencia: string;
  revisao: string;
}

export interface ResultadoValidacaoEstudo {
  erros: ErroFormularioEstudo[];
  dados: CriarEstudoEntrada | null;
}

function urlHttpValida(valor: string): boolean {
  try {
    const url = new URL(valor);
    return (
      (url.protocol === 'http:' || url.protocol === 'https:') && url.hostname.trim().length > 0
    );
  } catch {
    return false;
  }
}

function dataIsoValida(valor: string): boolean {
  const partes = /^(\d{4})-(\d{2})-(\d{2})$/.exec(valor);
  if (partes === null) return false;
  const ano = Number(partes[1]);
  const mes = Number(partes[2]);
  const dia = Number(partes[3]);
  const data = new Date(0);
  data.setFullYear(ano, mes - 1, dia);
  data.setHours(0, 0, 0, 0);
  return data.getFullYear() === ano && data.getMonth() === mes - 1 && data.getDate() === dia;
}

export function validarFormularioEstudo(
  valores: ValoresFormularioEstudo,
): ResultadoValidacaoEstudo {
  const erros: ErroFormularioEstudo[] = [];
  const titulo = valores.titulo.trim();
  if (titulo.length === 0) {
    erros.push({ campo: 'titulo', mensagem: 'Informe o título do item.' });
  } else if (titulo.length > 200) {
    erros.push({
      campo: 'titulo',
      mensagem: 'O título do item deve ter no máximo 200 caracteres.',
    });
  }

  let estimativaMinutos: number | null = null;
  const estimativaBruta = valores.estimativa.trim();
  if (estimativaBruta.length > 0) {
    if (!/^\d+$/.test(estimativaBruta)) {
      erros.push({
        campo: 'estimativa',
        mensagem: 'Informe uma duração inteira em minutos entre 1 e 1440.',
      });
    } else {
      const numero = Number(estimativaBruta);
      if (!Number.isInteger(numero) || numero < 1 || numero > 1440) {
        erros.push({
          campo: 'estimativa',
          mensagem: 'Informe uma duração inteira em minutos entre 1 e 1440.',
        });
      } else {
        estimativaMinutos = numero;
      }
    }
  }

  let referenciaUrl: string | null = null;
  const referenciaBruta = valores.referencia.trim();
  if (referenciaBruta.length > 0) {
    if (!urlHttpValida(referenciaBruta)) {
      erros.push({
        campo: 'referencia',
        mensagem: 'Informe uma URL http(s) válida ou deixe em branco.',
      });
    } else {
      referenciaUrl = referenciaBruta;
    }
  }

  let proximaRevisao: string | null = null;
  const revisaoBruta = valores.revisao.trim();
  if (revisaoBruta.length > 0) {
    if (!dataIsoValida(revisaoBruta)) {
      erros.push({ campo: 'revisao', mensagem: 'Informe uma data de revisão válida.' });
    } else {
      proximaRevisao = revisaoBruta;
    }
  }

  if (erros.length > 0) {
    return { erros, dados: null };
  }
  return {
    erros: [],
    dados: {
      titulo,
      estimativaMinutos,
      referenciaUrl,
      proximaRevisao,
    },
  };
}

/** Formata duração observada em minutos inteiros; zero é "0 min" e ausência é responsabilidade da UI. */
export function formatarMinutosEstudo(ms: number): string {
  if (!Number.isFinite(ms) || ms <= 0) return '0 min';
  const totalMinutos = Math.floor(ms / 60_000);
  if (totalMinutos === 0) return '< 1 min';
  const horas = Math.floor(totalMinutos / 60);
  const minutos = totalMinutos % 60;
  if (horas === 0) return `${minutos} min`;
  if (minutos === 0) return `${horas} h`;
  return `${horas} h ${minutos} min`;
}

export function minutosInteiros(ms: number): number {
  if (!Number.isFinite(ms) || ms <= 0) return 0;
  return Math.floor(ms / 60_000);
}

export function textoTotalEstudado(totalSessoes: number, totalDuracaoMs: number): string {
  if (totalSessoes === 0) {
    return '0 min estudados · nenhuma sessão';
  }
  return `${formatarMinutosEstudo(totalDuracaoMs)} em ${totalSessoes} ${
    totalSessoes === 1 ? 'sessão' : 'sessões'
  }`;
}

export function formatarDataIso(iso: string): string {
  const partes = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso);
  if (partes === null) return iso;
  return `${partes[3]}/${partes[2]}/${partes[1]}`;
}

export function formatarDataRevisao(iso: string | null): string {
  return iso === null ? 'Sem registro' : formatarDataIso(iso);
}

export function formatarDiaSessao(isoInstant: string): string {
  const data = new Date(isoInstant);
  if (Number.isNaN(data.getTime())) return 'Data inválida';
  return new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit' }).format(data);
}

export function formatarHoraLocal(timestampMs: number): string {
  return new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit' }).format(
    new Date(timestampMs),
  );
}

export function hojeLocalIso(agora: Date = new Date()): string {
  const ano = String(agora.getFullYear()).padStart(4, '0');
  const mes = String(agora.getMonth() + 1).padStart(2, '0');
  const dia = String(agora.getDate()).padStart(2, '0');
  return `${ano}-${mes}-${dia}`;
}

export function sugerirRevisaoMaisSeteDias(agora: Date = new Date()): string {
  const sugestao = new Date(
    agora.getFullYear(),
    agora.getMonth(),
    agora.getDate() + 7,
    agora.getHours(),
    agora.getMinutes(),
    agora.getSeconds(),
  );
  return hojeLocalIso(sugestao);
}

export function revisaoAtrasada(proximaRevisao: string | null, hojeIso: string): boolean {
  return proximaRevisao !== null && proximaRevisao < hojeIso;
}
