import type { ItemCaptura, StatusItemCaptura, TipoItemCaptura } from '../../api/modelos';

export function rotuloStatus(status: StatusItemCaptura): string {
  switch (status) {
    case 'pronto':
      return 'Pronto para confirmar';
    case 'pendente_duplicata':
      return 'Pendente · possível duplicata';
    case 'pendente_revisao':
      return 'Pendente · revisar interpretação';
    case 'pendente_estudo':
      return 'Pendente · estudos no próximo recorte';
    case 'invalido':
      return 'Inválido';
  }
}

export function rotuloTipo(tipo: TipoItemCaptura): string {
  return tipo === 'estudo' ? 'Estudo' : 'Tarefa';
}

export function classeBadgeStatus(status: StatusItemCaptura): string {
  if (status === 'pronto') return 'orbe-badge--sucesso';
  if (status === 'invalido') return 'orbe-badge--perigo';
  return 'orbe-badge--atencao';
}

function itemPronto(item: Pick<ItemCaptura, 'tipo' | 'status'>): boolean {
  return item.tipo === 'tarefa' && item.status === 'pronto';
}

export function contarProntos(itens: Array<Pick<ItemCaptura, 'tipo' | 'status'>>): number {
  return itens.filter(itemPronto).length;
}

export function contarPendentesDeItens(itens: Array<Pick<ItemCaptura, 'tipo' | 'status'>>): number {
  return itens.filter((item) => !itemPronto(item)).length;
}

type CapturaComItens = { itens: Array<Pick<ItemCaptura, 'tipo' | 'status'>> };

function contarPendentes(captura: CapturaComItens | null): number {
  return captura === null ? 0 : contarPendentesDeItens(captura.itens);
}

export function badgeDoRascunho(captura: CapturaComItens | null): string {
  if (captura === null) return '';
  const pendentes = contarPendentes(captura);
  if (pendentes > 0) {
    return `${pendentes} ${pendentes === 1 ? 'pendente' : 'pendentes'}`;
  }
  return 'Rascunho';
}

export function textoBotaoConfirmar(prontos: number): string {
  if (prontos === 0) return 'Nenhum item pronto';
  if (prontos === 1) return 'Confirmar 1 item pronto';
  return `Confirmar ${prontos} itens prontos`;
}

export function dicaConfirmar(prontos: number, pendentes: number): string {
  if (prontos === 0) {
    return 'Nenhum item pronto para confirmar. Corrija itens inválidos, resolva pendências ou descarte a captura.';
  }
  if (pendentes > 0) {
    return pendentes === 1
      ? '1 item pendente não bloqueia os prontos e continua no rascunho.'
      : `${pendentes} itens pendentes não bloqueiam os prontos e continuam no rascunho.`;
  }
  return 'Ao confirmar, os itens prontos são criados; o texto original permanece no histórico da captura.';
}

export function erroDoCampo(item: Pick<ItemCaptura, 'erros'>, campo: string): string | null {
  return item.erros.find((erro) => erro.campo === campo)?.mensagem ?? null;
}

export function novaChaveIdempotencia(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `cap-${Date.now()}-${Math.random().toString(36).slice(2)}`;
}
