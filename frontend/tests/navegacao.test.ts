import { describe, expect, it } from 'vitest';
import { tituloDocumento } from '../src/app/titulo';

describe('títulos de documento por rota', () => {
  it('compõe o título no padrão Página · Orbe', () => {
    expect(tituloDocumento('Hoje')).toBe('Hoje · Orbe');
    expect(tituloDocumento('Tasks')).toBe('Tasks · Orbe');
    expect(tituloDocumento('Entrar')).toBe('Entrar · Orbe');
    expect(tituloDocumento('Página não encontrada')).toBe('Página não encontrada · Orbe');
  });
});
