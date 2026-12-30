import { describe, expect, it } from 'vitest';
import {
  badgeDoRascunho,
  classeBadgeStatus,
  contarPendentesDeItens,
  contarProntos,
  dicaConfirmar,
  erroDoCampo,
  novaChaveIdempotencia,
  rotuloStatus,
  rotuloTipo,
  textoBotaoConfirmar,
} from '../src/modules/capture/logica';

describe('lógica de exibição da captura', () => {
  it('rotula todos os status e tipos com texto além de cor', () => {
    expect(rotuloStatus('pronto')).toBe('Pronto para confirmar');
    expect(rotuloStatus('pendente_duplicata')).toBe('Pendente · possível duplicata');
    expect(rotuloStatus('pendente_revisao')).toBe('Pendente · revisar interpretação');
    expect(rotuloStatus('pendente_estudo')).toBe('Pendente · estudos no próximo recorte');
    expect(rotuloStatus('invalido')).toBe('Inválido');
    expect(rotuloTipo('tarefa')).toBe('Tarefa');
    expect(rotuloTipo('estudo')).toBe('Estudo');
    expect(classeBadgeStatus('pronto')).toBe('orbe-badge--sucesso');
    expect(classeBadgeStatus('invalido')).toBe('orbe-badge--perigo');
    expect(classeBadgeStatus('pendente_duplicata')).toBe('orbe-badge--atencao');
  });

  it('conta prontos e pendentes considerando que estudo ainda não confirma', () => {
    const itens = [
      { tipo: 'tarefa' as const, status: 'pronto' as const },
      { tipo: 'tarefa' as const, status: 'pendente_duplicata' as const },
      { tipo: 'estudo' as const, status: 'pendente_estudo' as const },
      { tipo: 'estudo' as const, status: 'pronto' as const },
    ];

    expect(contarProntos(itens)).toBe(1);
    expect(contarPendentesDeItens(itens)).toBe(3);
    expect(badgeDoRascunho({ itens })).toBe('3 pendentes');
    expect(badgeDoRascunho({ itens: [itens[0]!] })).toBe('Rascunho');
    expect(badgeDoRascunho({ itens: [itens[1]!] })).toBe('1 pendente');
    expect(badgeDoRascunho(null)).toBe('');
  });

  it('monta textos de confirmação, dica e erro por campo', () => {
    expect(textoBotaoConfirmar(0)).toBe('Nenhum item pronto');
    expect(textoBotaoConfirmar(1)).toBe('Confirmar 1 item pronto');
    expect(textoBotaoConfirmar(3)).toBe('Confirmar 3 itens prontos');
    expect(dicaConfirmar(0, 2)).toContain('Nenhum item pronto para confirmar');
    expect(dicaConfirmar(2, 1)).toContain('1 item pendente não bloqueia');
    expect(dicaConfirmar(2, 3)).toContain('3 itens pendentes não bloqueiam');
    expect(dicaConfirmar(1, 0)).toContain('Ao confirmar, os itens prontos são criados');
    expect(
      erroDoCampo(
        { erros: [{ campo: 'titulo', mensagem: 'Informe um título para o item.' }] },
        'titulo',
      ),
    ).toBe('Informe um título para o item.');
    expect(erroDoCampo({ erros: [] }, 'titulo')).toBeNull();
  });

  it('gera chave de idempotência não vazia e distinta', () => {
    const primeira = novaChaveIdempotencia();
    const segunda = novaChaveIdempotencia();

    expect(primeira.length).toBeGreaterThan(8);
    expect(segunda).not.toBe(primeira);
  });
});
