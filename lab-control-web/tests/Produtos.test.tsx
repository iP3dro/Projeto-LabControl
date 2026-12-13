import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import Produtos from '../src/pages/Produtos';
import api from '../src/services/api';
import type { LoteDTO, ProdutoDTO } from '../src/types/types';

vi.mock('../src/services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    patch: vi.fn(),
    delete: vi.fn(),
  },
}));

const produtos: ProdutoDTO[] = [
  {
    id: 1,
    nome: 'Resina A',
    quantidadeAtual: 2,
    quantidadeMinima: 5,
    categoria: { id: 1, nome: 'Resinas', ativo: true },
    status: 'REPOR',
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
    quantidade: 2,
    dataValidade: '2026-12-31',
    dataEntrada: '2026-01-01T10:00:00',
    diasParaVencimento: 10,
    vencido: false,
  },
];

describe('Produtos', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    (api.get as ReturnType<typeof vi.fn>).mockImplementation((url: string) => {
      if (url === '/produtos') return Promise.resolve({ data: produtos });
      if (url === '/categorias') return Promise.resolve({ data: [{ id: 1, nome: 'Resinas', ativo: true }] });
      if (url === '/lotes') return Promise.resolve({ data: lotes });
      return Promise.resolve({ data: [] });
    });
    (api.post as ReturnType<typeof vi.fn>).mockResolvedValue({ data: {} });
    (api.put as ReturnType<typeof vi.fn>).mockResolvedValue({ data: {} });
    (api.patch as ReturnType<typeof vi.fn>).mockResolvedValue({ data: {} });
    (api.delete as ReturnType<typeof vi.fn>).mockResolvedValue({ data: {} });
  });

  it('lista os produtos', async () => {
    render(<Produtos />);

    await waitFor(() => expect(screen.getByText('Resina A')).toBeInTheDocument());
    expect(screen.getByText('REPOR')).toBeInTheDocument();
  });

  it('valida campos ao salvar novo produto', async () => {
    render(<Produtos />);
    await waitFor(() => expect(screen.getByText('Resina A')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Novo Produto' }));
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(screen.getByText('Informe o nome do produto.')).toBeInTheDocument();
  });

  it('cria um novo produto', async () => {
    render(<Produtos />);
    await waitFor(() => expect(screen.getByText('Resina A')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Novo Produto' }));
    fireEvent.change(screen.getByLabelText('Nome'), { target: { value: 'Resina B' } });
    fireEvent.change(screen.getByLabelText('Quantidade Mínima'), { target: { value: '3' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    await waitFor(() =>
      expect(api.post).toHaveBeenCalledWith('/produtos', {
        nome: 'Resina B',
        quantidadeMinima: 3,
        categoriaId: 1,
      }),
    );
  });

  it('abre o modal de lotes do produto', async () => {
    render(<Produtos />);
    await waitFor(() => expect(screen.getByText('Resina A')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Lotes' }));

    await waitFor(() => expect(screen.getByText('Lotes — Resina A')).toBeInTheDocument());
    expect(screen.getByText('Disponível')).toBeInTheDocument();
  });

  it('desativa o produto', async () => {
    render(<Produtos />);
    await waitFor(() => expect(screen.getByText('Resina A')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Desativar' }));

    await waitFor(() => expect(api.patch).toHaveBeenCalledWith('/produtos/1/status', { ativo: false }));
  });

  it('exclui o produto apos confirmacao', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    render(<Produtos />);
    await waitFor(() => expect(screen.getByText('Resina A')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Excluir' }));

    await waitFor(() => expect(api.delete).toHaveBeenCalledWith('/produtos/1'));
  });

  it('descartar lote apos confirmacao', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    render(<Produtos />);
    await waitFor(() => expect(screen.getByText('Resina A')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Lotes' }));
    await waitFor(() => expect(screen.getByText('Lotes — Resina A')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Descartar' }));

    await waitFor(() =>
      expect(api.post).toHaveBeenCalledWith('/movimentacoes/descarte', { produtoId: 1, loteId: 10 }),
    );
  });
});
