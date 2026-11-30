import { describe, it, expect } from 'vitest';
import { extrairErro, formatDate, formatDateTime, statusOf } from '../src/utils/utils';

describe('utils', () => {
  it('formata data ISO para pt-BR', () => {
    expect(formatDate('2026-01-05T10:00:00')).toBe('05/01/2026');
  });

  it('retorna travessao para data ausente', () => {
    expect(formatDate(null)).toBe('—');
    expect(formatDate(undefined)).toBe('—');
  });

  it('formata data e hora', () => {
    expect(formatDateTime('2026-01-05T10:30:00')).toBe('05/01/2026 10:30');
  });

  it('retorna travessao para data/hora ausente', () => {
    expect(formatDateTime(null)).toBe('—');
  });

  it('classifica status de estoque', () => {
    expect(statusOf(2, 5)).toBe('REPOR');
    expect(statusOf(5, 5)).toBe('OK');
    expect(statusOf(6, 5)).toBe('OK');
  });

  it('extrai mensagem de erro do backend', () => {
    const erro = { isAxiosError: true, response: { data: { erro: 'Falhou' } } };
    expect(extrairErro(erro, 'padrao')).toBe('Falhou');
  });

  it('retorna mensagem padrao para erro desconhecido', () => {
    expect(extrairErro(new Error('x'), 'padrao')).toBe('padrao');
  });
});
