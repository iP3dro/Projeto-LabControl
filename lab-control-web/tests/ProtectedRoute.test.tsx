import { render, screen } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { describe, it, expect, vi } from 'vitest';
import type { ReactNode } from 'react';
import ProtectedRoute from '../src/components/ProtectedRoute';

const mockUseAuth = vi.fn();

vi.mock('../src/auth/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}));

function renderWithRouter(children: ReactNode) {
  return render(
    <MemoryRouter initialEntries={['/']}>
      <Routes>
        <Route path="/" element={children} />
        <Route path="/login" element={<div>Login</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('ProtectedRoute', () => {
  it('mostra carregando enquanto verifica a sessao', () => {
    mockUseAuth.mockReturnValue({ user: null, loading: true });
    renderWithRouter(
      <ProtectedRoute>
        <div>Conteudo</div>
      </ProtectedRoute>,
    );

    expect(screen.getByText('Carregando...')).toBeInTheDocument();
  });

  it('redireciona para login sem usuario', () => {
    mockUseAuth.mockReturnValue({ user: null, loading: false });
    renderWithRouter(
      <ProtectedRoute>
        <div>Conteudo</div>
      </ProtectedRoute>,
    );

    expect(screen.getByText('Login')).toBeInTheDocument();
  });

  it('renderiza o conteudo com usuario autenticado', () => {
    mockUseAuth.mockReturnValue({ user: { email: 'a@b.com' }, loading: false });
    renderWithRouter(
      <ProtectedRoute>
        <div>Conteudo</div>
      </ProtectedRoute>,
    );

    expect(screen.getByText('Conteudo')).toBeInTheDocument();
  });
});
