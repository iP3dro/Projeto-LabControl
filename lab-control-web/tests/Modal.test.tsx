import { render, screen, fireEvent } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import Modal from '../src/components/Modal';

describe('Modal', () => {
  it('renderiza titulo e conteudo', () => {
    render(
      <Modal title="Novo" onClose={() => {}}>
        <p>Conteudo</p>
      </Modal>,
    );

    expect(screen.getByText('Novo')).toBeInTheDocument();
    expect(screen.getByText('Conteudo')).toBeInTheDocument();
  });

  it('chama onClose ao clicar no botao fechar', () => {
    const onClose = vi.fn();
    render(
      <Modal title="X" onClose={onClose}>
        <p>c</p>
      </Modal>,
    );

    fireEvent.click(screen.getByLabelText('Fechar'));

    expect(onClose).toHaveBeenCalled();
  });

  it('chama onClose ao clicar no overlay', () => {
    const onClose = vi.fn();
    const { container } = render(
      <Modal title="X" onClose={onClose}>
        <p>c</p>
      </Modal>,
    );

    fireEvent.click(container.querySelector('.modal-overlay')!);

    expect(onClose).toHaveBeenCalled();
  });
});
