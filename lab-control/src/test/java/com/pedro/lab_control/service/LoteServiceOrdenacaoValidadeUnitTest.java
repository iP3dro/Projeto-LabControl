package com.pedro.lab_control.service;

import com.pedro.lab_control.dto.LoteDTO;
import com.pedro.lab_control.model.Lote;
import com.pedro.lab_control.model.Produto;
import com.pedro.lab_control.repository.LoteRepository;
import com.pedro.lab_control.repository.ProdutoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoteServiceOrdenacaoValidadeUnitTest {

    @Mock
    private LoteRepository loteRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private LoteService loteService;

    @Test
    void listarPorProdutoChamaMetodoOrdenadoPelaValidade() {
        Long produtoId = 1L;
        when(produtoRepository.existsById(produtoId)).thenReturn(true);

        Lote loteVencendoDaquiA60Dias = lote(1L, LocalDate.now().plusDays(60));
        Lote loteVencendoDaquiA1Dia = lote(2L, LocalDate.now().plusDays(1));
        Lote loteVencendoDaquiA30Dias = lote(3L, LocalDate.now().plusDays(30));

        // Repositório recebe lista DESORDENADA do banco (simulado)
        when(loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produtoId))
                .thenReturn(List.of(loteVencendoDaquiA60Dias, loteVencendoDaquiA1Dia, loteVencendoDaquiA30Dias));

        List<LoteDTO> resultado = loteService.listarPorProduto(produtoId);

        // Verifica que o serviço chamou exatamente o método ordenado do repositório
        verify(loteRepository).findByProdutoIdOrderByDataValidadeAscIdAsc(produtoId);

        // Verifica que a ordem devolvida segue a do repositório (que já vem ordenada pelo JPA)
        assertEquals(3, resultado.size());
        assertEquals(1L, resultado.get(0).id());
        assertEquals(2L, resultado.get(1).id());
        assertEquals(3L, resultado.get(2).id());
    }

    private Lote lote(Long id, LocalDate validade) {
        Lote lote = new Lote();
        lote.setId(id);
        lote.setDataValidade(validade);
        lote.setQuantidade(10);
        Produto produto = new Produto();
        produto.setId(1L);
        produto.setNome("Produto Teste");
        com.pedro.lab_control.model.Categoria categoria = new com.pedro.lab_control.model.Categoria();
        categoria.setId(1L);
        categoria.setNome("Categoria Teste");
        categoria.setAtivo(true);
        produto.setCategoria(categoria);
        lote.setProduto(produto);
        return lote;
    }
}
