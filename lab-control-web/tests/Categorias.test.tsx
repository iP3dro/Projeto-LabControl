import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import Categorias from '../src/pages/Categorias';
import api from '../src/services/api';

vi.mock('../src/services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    patch: vi.fn(),
    delete: vi.fn(),
  },
}));

const categorias = [
  { id: 1, nome: 'Resinas', ativo: true },
  { id: 2, nome: 'Porcelanas', ativo: false },
];

describe('Categorias', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    (api.get as ReturnType<typeof vi.fn>).mockResolvedValue({ data: categorias });
    (api.post as ReturnType<typeof vi.fn>).mockResolvedValue({ data: {} });
    (api.put as ReturnType<typeof vi.fn>).mockResolvedValue({ data: {} });
    (api.patch as ReturnType<typeof vi.fn>).mockResolvedValue({ data: {} });
    (api.delete as ReturnType<typeof vi.fn>).mockResolvedValue({ data: {} });
  });

  it('lista as categorias', async () => {
    render(<Categorias />);

    await waitFor(() => expect(screen.getByText('Resinas')).toBeInTheDocument());
    expect(screen.getByText('Porcelanas')).toBeInTheDocument();
  });

  it('valida nome vazio ao salvar', async () => {
    render(<Categorias />);
    await waitFor(() => expect(screen.getByText('Resinas')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Nova Categoria' }));
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(screen.getByText('Informe o nome da categoria.')).toBeInTheDocument();
  });

  it('cria uma nova categoria', async () => {
    render(<Categorias />);
    await waitFor(() => expect(screen.getByText('Resinas')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Nova Categoria' }));
    fireEvent.change(screen.getByLabelText('Nome'), { target: { value: 'Cimentos' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    await waitFor(() => expect(api.post).toHaveBeenCalledWith('/categorias', { nome: 'Cimentos' }));
  });

  it('edita uma categoria existente', async () => {
    render(<Categorias />);
    await waitFor(() => expect(screen.getByText('Resinas')).toBeInTheDocument());

    fireEvent.click(screen.getAllByRole('button', { name: 'Editar' })[0]);
    fireEvent.change(screen.getByLabelText('Nome'), { target: { value: 'Resinas Novas' } });
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/categorias/1', { nome: 'Resinas Novas' }));
  });

  it('alterna o status da categoria', async () => {
    render(<Categorias />);
    await waitFor(() => expect(screen.getByText('Resinas')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: 'Desativar' }));

    await waitFor(() => expect(api.patch).toHaveBeenCalledWith('/categorias/1/status', { ativo: false }));
  });

  it('exclui a categoria apos confirmacao', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    render(<Categorias />);
    await waitFor(() => expect(screen.getByText('Resinas')).toBeInTheDocument());

    fireEvent.click(screen.getAllByRole('button', { name: 'Excluir' })[0]);

    await waitFor(() => expect(api.delete).toHaveBeenCalledWith('/categorias/1'));
  });

  it('mostra inativas ao marcar a opcao', async () => {
    render(<Categorias />);
    await waitFor(() => expect(screen.getByText('Resinas')).toBeInTheDocument());

    fireEvent.click(screen.getByLabelText('Mostrar inativas'));

    await waitFor(() =>
      expect(api.get).toHaveBeenCalledWith('/categorias', { params: { incluirInativos: true } }),
    );
  });
});
