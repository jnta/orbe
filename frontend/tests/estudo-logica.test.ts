import { describe, expect, it } from 'vitest';
import {
  formatarDataRevisao,
  formatarDiaSessao,
  formatarMinutosEstudo,
  hojeLocalIso,
  minutosInteiros,
  revisaoAtrasada,
  sugerirRevisaoMaisSeteDias,
  textoTotalEstudado,
  validarFormularioEstudo,
} from '../src/modules/study/formato';

describe('formatação de Estudos', () => {
  it('distingue zero observado de duração positiva e formata horas/minutos', () => {
    expect(formatarMinutosEstudo(0)).toBe('0 min');
    expect(formatarMinutosEstudo(-10)).toBe('0 min');
    expect(formatarMinutosEstudo(59_999)).toBe('< 1 min');
    expect(formatarMinutosEstudo(20 * 60_000)).toBe('20 min');
    expect(formatarMinutosEstudo(65 * 60_000)).toBe('1 h 5 min');
    expect(formatarMinutosEstudo(120 * 60_000)).toBe('2 h');
    expect(minutosInteiros(20 * 60_000 + 59_000)).toBe(20);
    expect(minutosInteiros(-1)).toBe(0);
  });

  it('soma duas sessões de 20 min como 40 min em 2 sessões e nunca confunde ausência com zero', () => {
    expect(textoTotalEstudado(0, 0)).toBe('0 min estudados · nenhuma sessão');
    expect(textoTotalEstudado(1, 20 * 60_000)).toBe('20 min em 1 sessão');
    expect(textoTotalEstudado(2, 40 * 60_000)).toBe('40 min em 2 sessões');
  });

  it('formata revisão ausente como Sem registro, datas locais e sinaliza atraso', () => {
    expect(formatarDataRevisao(null)).toBe('Sem registro');
    expect(formatarDataRevisao('2027-01-06')).toBe('06/01/2027');
    expect(revisaoAtrasada(null, '2026-12-30')).toBe(false);
    expect(revisaoAtrasada('2026-12-30', '2026-12-30')).toBe(false);
    expect(revisaoAtrasada('2026-12-29', '2026-12-30')).toBe(true);
    expect(hojeLocalIso(new Date(2026, 11, 30))).toBe('2026-12-30');
    expect(sugerirRevisaoMaisSeteDias(new Date(2026, 11, 30))).toBe('2027-01-06');
    expect(formatarDiaSessao('2026-12-27T12:00:00Z')).toMatch(/\d{2}\/\d{2}/);
  });
});

describe('validação do formulário de item de estudo', () => {
  it('aceita campos opcionais vazios como ausentes', () => {
    const resultado = validarFormularioEstudo({
      titulo: '  Estatística  ',
      estimativa: '',
      referencia: '  ',
      revisao: '',
    });

    expect(resultado.erros).toEqual([]);
    expect(resultado.dados).toEqual({
      titulo: 'Estatística',
      estimativaMinutos: null,
      referenciaUrl: null,
      proximaRevisao: null,
    });
  });

  it('normaliza título, estimativa, URL http(s) e revisão manual válidos', () => {
    const resultado = validarFormularioEstudo({
      titulo: '  Arquitetura — capítulo 4 ',
      estimativa: '45',
      referencia: ' https://exemplo.org/material ',
      revisao: '2027-01-06',
    });

    expect(resultado.erros).toEqual([]);
    expect(resultado.dados).toEqual({
      titulo: 'Arquitetura — capítulo 4',
      estimativaMinutos: 45,
      referenciaUrl: 'https://exemplo.org/material',
      proximaRevisao: '2027-01-06',
    });
  });

  it('valida título obrigatório/longo, estimativa inteira 1..1440, URL e data', () => {
    const vazio = validarFormularioEstudo({
      titulo: '  ',
      estimativa: '',
      referencia: '',
      revisao: '',
    });
    expect(vazio.dados).toBeNull();
    expect(vazio.erros).toEqual([{ campo: 'titulo', mensagem: 'Informe o título do item.' }]);

    const longo = validarFormularioEstudo({
      titulo: 'a'.repeat(201),
      estimativa: '',
      referencia: '',
      revisao: '',
    });
    expect(longo.erros[0]?.campo).toBe('titulo');

    for (const estimativa of ['0', '1441', '1.5', 'abc']) {
      const resultado = validarFormularioEstudo({
        titulo: 'Estudo',
        estimativa,
        referencia: '',
        revisao: '',
      });
      expect(resultado.dados).toBeNull();
      expect(resultado.erros).toContainEqual({
        campo: 'estimativa',
        mensagem: 'Informe uma duração inteira em minutos entre 1 e 1440.',
      });
    }

    const urlInvalida = validarFormularioEstudo({
      titulo: 'Estudo',
      estimativa: '40',
      referencia: 'ftp://exemplo.org',
      revisao: '',
    });
    expect(urlInvalida.erros).toContainEqual({
      campo: 'referencia',
      mensagem: 'Informe uma URL http(s) válida ou deixe em branco.',
    });

    const dataInvalida = validarFormularioEstudo({
      titulo: 'Estudo',
      estimativa: '40',
      referencia: 'http://exemplo.org',
      revisao: '2027-02-30',
    });
    expect(dataInvalida.erros).toContainEqual({
      campo: 'revisao',
      mensagem: 'Informe uma data de revisão válida.',
    });
  });
});
