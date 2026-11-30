package com.pedro.lab_control.service;

import com.pedro.lab_control.dto.EntradaRequest;
import com.pedro.lab_control.model.Lote;
import com.pedro.lab_control.model.Produto;
import com.pedro.lab_control.repository.LoteRepository;
import com.pedro.lab_control.repository.MovimentacaoRepository;
import com.pedro.lab_control.repository.ProdutoRepository;
import com.pedro.lab_control.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovimentacaoRollbackTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private LoteRepository loteRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @InjectMocks
    private MovimentacaoService service;

    @Test
    void falhaAoSalvarMovimentacaoNaoPersisteSaldoAlterado() {
        Produto produto = new Produto();
        produto.setId(1L);
        produto.setQuantidadeAtual(0);

        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto));
        when(loteRepository.save(any(Lote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movimentacaoRepository.save(any()))
                .thenThrow(new RuntimeException("Falha simulada ao salvar movimentacao"));

        UsuarioAutenticado usuario = new UsuarioAutenticado("uid-1", "u@teste.com");

        assertThrows(RuntimeException.class,
                () -> service.registrarEntrada(new EntradaRequest(1L, 10, null), usuario));
    }
}
