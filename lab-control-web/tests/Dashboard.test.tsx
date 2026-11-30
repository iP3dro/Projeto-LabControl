import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import Dashboard from '../src/pages/Dashboard';
import api from '../src/services/api';
import type { LoteDTO, ProdutoDTO } from '../src/types/types';

vi.mock('../src/services/api', () => ({
  default: { get: vi.fn() },
}));

function produto(id: number, nome: string, atual: number, minima: number): ProdutoDTO {
  return {
    id,
    nome,
    quantidadeAtual: atual,
    quantidadeMinima: minima,
    categoria: { id: 1, nome: 'Resinas', ativo: true },
    status: atual < minima ? 'REPOR' : 'OK',
    dataValidade: '2026-12-31',
    diasParaVencimento: 10,
    vencido: false,
    ativo: true,
  };
}

const lotes: LoteDTO[] = [
  {
    id: 1,
    produtoId: 1,
    produtoNome: 'Resina A',
    categoria: { id: 1, nome: 'Resinas', ativo: true },
    quantidade: 5,
    dataValidade: '2026-12-01',
    dataEntrada: '2026-01-01T10:00:00',
    diasParaVencimento: 2,
    vencido: false,
  },
];

describe('Dashboard', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    (api.get as ReturnType<typeof vi.fn>).mockImplementation((url: string) => {
      if (url === '/produtos') return Promise.resolve({ data: [produto(1, 'Resina A', 2, 5)] });
      if (url === '/produtos/repor') return Promise.resolve({ data: [produto(1, 'Resina A', 2, 5)] });
      if (url === '/lotes/vencimento') return Promise.resolve({ data: lotes });
      return Promise.resolve({ data: [] });
    });
  });

  it('exibe os cards de resumo e as tabelas', async () => {
    render(<Dashboard />);

    await waitFor(() => expect(screen.getAllByText('Resina A').length).toBeGreaterThan(0));
    expect(screen.getByText('Produtos cadastrados')).toBeInTheDocument();
    expect(screen.getByText('Produtos para repor')).toBeInTheDocument();
    expect(screen.getByText('Lotes vencendo em 30 dias')).toBeInTheDocument();
    expect(screen.getByText('A vencer')).toBeInTheDocument();
  });

  it('exibe estado vazio quando nao ha produtos', async () => {
    (api.get as ReturnType<typeof vi.fn>).mockResolvedValue({ data: [] });
    render(<Dashboard />);

    await waitFor(() => expect(screen.getByText('Nenhum produto cadastrado.')).toBeInTheDocument());
    expect(screen.getByText('Nenhum lote próximo do vencimento.')).toBeInTheDocument();
  });

  it('exibe erro de conexao', async () => {
    (api.get as ReturnType<typeof vi.fn>).mockRejectedValue(new Error('falha'));
    render(<Dashboard />);

    await waitFor(() =>
      expect(screen.getByText('Não foi possível conectar com o servidor.')).toBeInTheDocument(),
    );
  });

  it('recarrega ao clicar em Atualizar', async () => {
    render(<Dashboard />);
    await waitFor(() => expect(screen.getAllByText('Resina A').length).toBeGreaterThan(0));

    fireEvent.click(screen.getByRole('button', { name: 'Atualizar' }));

    await waitFor(() => expect(api.get).toHaveBeenCalledTimes(6));
  });
});
