import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import Movimentacoes from '../src/pages/Movimentacoes';
import api from '../src/services/api';
import type { LoteDTO, MovimentacaoDTO, ProdutoDTO } from '../src/types/types';

vi.mock('../src/services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
  },
}));

const produtos: ProdutoDTO[] = [
  {
    id: 1,
    nome: 'Resina A',
    quantidadeAtual: 10,
    quantidadeMinima: 2,
    categoria: { id: 1, nome: 'Resinas', ativo: true },
    status: 'OK',
    dataValidade: '2026-12-31',
    diasParaVencimento: 10,
    vencido: false,
    ativo: true,
  },
];

const lotes: LoteDTO[] = [
  {
    id: 10,
    produtoId: 1,
    produtoNome: 'Resina A',
    categoria: { id: 1, nome: 'Resinas', ativo: true },
    quantidade: 5,
    dataValidade: '2026-12-31',
    dataEntrada: '2026-01-01T10:00:00',
    diasParaVencimento: 10,
    vencido: false,
  },
];

const movimentacoes: MovimentacaoDTO[] = [
  {
    id: 1,
    tipo: 'ENTRADA',
    quantidade: 10,
    data: '2026-01-01T10:00:00',
    produtoId: 1,
    produtoNome: 'Resina A',
    loteId: 10,
    usuarioEmail: 'a@b.com',
  },
];

describe('Movimentacoes', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    (api.get as ReturnType<typeof vi.fn>).mockImplementation((url: string) => {
      if (url === '/movimentacoes') return Promise.resolve({ data: movimentacoes });
      if (url === '/produtos') return Promise.resolve({ data: produtos });
      if (url === '/lotes') return Promise.resolve({ data: lotes });
      return Promise.resolve({ data: [] });
    });
    (api.post as ReturnType<typeof vi.fn>).mockResolvedValue({ data: {} });
  });

  it('lista o historico de movimentacoes', async () => {
    render(<Movimentacoes />);

    await waitFor(() => expect(screen.getByText('a@b.com')).toBeInTheDocument());
    expect(screen.getByText('ENTRADA')).toBeInTheDocument();
  });

  it('valida produto nao selecionado', async () => {
    render(<Movimentacoes />);
    await waitFor(() => expect(screen.getByText('a@b.com')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Registrar' }));

    expect(screen.getByText('Selecione o produto.')).toBeInTheDocument();
  });

  it('valida quantidade invalida', async () => {
    render(<Movimentacoes />);
    await waitFor(() => expect(screen.getByText('a@b.com')).toBeInTheDocument());

    fireEvent.change(screen.getByLabelText('Produto'), { target: { value: '1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Registrar' }));

    expect(screen.getByText('Informe uma quantidade válida.')).toBeInTheDocument();
  });

  it('registra uma entrada', async () => {
    render(<Movimentacoes />);
    await waitFor(() => expect(screen.getByText('a@b.com')).toBeInTheDocument());

    fireEvent.change(screen.getByLabelText('Produto'), { target: { value: '1' } });
    fireEvent.change(screen.getByLabelText('Quantidade'), { target: { value: '5' } });
    fireEvent.click(screen.getByRole('button', { name: 'Registrar' }));

    await waitFor(() =>
      expect(api.post).toHaveBeenCalledWith('/movimentacoes/entrada', {
        produtoId: 1,
        quantidade: 5,
        dataValidade: null,
      }),
    );
  });

  it('registra uma saida de lote', async () => {
    render(<Movimentacoes />);
    await waitFor(() => expect(screen.getByText('a@b.com')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Saída' }));
    fireEvent.change(screen.getByLabelText('Produto'), { target: { value: '1' } });

    await waitFor(() => expect(screen.getByLabelText('Lote')).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText('Lote'), { target: { value: '10' } });
    fireEvent.change(screen.getByLabelText('Quantidade'), { target: { value: '2' } });
    fireEvent.click(screen.getByRole('button', { name: 'Registrar' }));

    await waitFor(() =>
      expect(api.post).toHaveBeenCalledWith('/movimentacoes/saida', {
        produtoId: 1,
        loteId: 10,
        quantidade: 2,
      }),
    );
  });

  it('registra um descarte de lote', async () => {
    render(<Movimentacoes />);
    await waitFor(() => expect(screen.getByText('a@b.com')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Descarte' }));
    fireEvent.change(screen.getByLabelText('Produto'), { target: { value: '1' } });

    await waitFor(() => expect(screen.getByLabelText('Lote')).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText('Lote'), { target: { value: '10' } });
    fireEvent.change(screen.getByLabelText('Quantidade'), { target: { value: '2' } });
    fireEvent.click(screen.getByRole('button', { name: 'Registrar' }));

    await waitFor(() =>
      expect(api.post).toHaveBeenCalledWith('/movimentacoes/descarte', {
        produtoId: 1,
        loteId: 10,
        quantidade: 2,
      }),
    );
  });
});
