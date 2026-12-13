package com.pedro.lab_control.dto;

import com.pedro.lab_control.model.Categoria;
import com.pedro.lab_control.model.Lote;
import com.pedro.lab_control.model.Produto;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProdutoDTOTest {

    private Produto produto(int atual, int minima) {
        Categoria categoria = new Categoria();
        categoria.setId(1L);
        categoria.setNome("Categoria");
        categoria.setAtivo(true);

        Produto produto = new Produto();
        produto.setId(1L);
        produto.setNome("Produto");
        produto.setQuantidadeAtual(atual);
        produto.setQuantidadeMinima(minima);
        produto.setAtivo(true);
        produto.setCategoria(categoria);
        return produto;
    }

    @Test
    void saldoIgualAoMinimoDeveResultarEmOk() {
        assertEquals("OK", ProdutoDTO.from(produto(5, 5), null).status());
    }

    @Test
    void saldoAbaixoDoMinimoDeveResultarEmRepor() {
        assertEquals("REPOR", ProdutoDTO.from(produto(4, 5), null).status());
    }

    @Test
    void saldoAcimaDoMinimoDeveResultarEmOk() {
        assertEquals("OK", ProdutoDTO.from(produto(6, 5), null).status());
    }

    @Test
    void produtoComLoteVencidoMarcaVencido() {
        Lote lote = new Lote();
        lote.setDataValidade(LocalDate.now().minusDays(1));

        ProdutoDTO dto = ProdutoDTO.from(produto(0, 5), lote);

        assertTrue(dto.vencido());
        assertEquals(-1L, dto.diasParaVencimento());
    }

    @Test
    void produtoComLoteFuturoNaoMarcaVencido() {
        Lote lote = new Lote();
        lote.setDataValidade(LocalDate.now().plusDays(10));

        ProdutoDTO dto = ProdutoDTO.from(produto(0, 5), lote);

        assertFalse(dto.vencido());
        assertEquals(10L, dto.diasParaVencimento());
    }

    @Test
    void quantidadeUtilizavelNulaResultaSaldoZero() {
        ProdutoDTO dto = ProdutoDTO.from(produto(3, 5), null, null);

        assertEquals(0, dto.quantidadeAtual());
    }
}
