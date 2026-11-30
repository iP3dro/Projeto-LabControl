package com.pedro.lab_control;

import com.pedro.lab_control.model.Categoria;
import com.pedro.lab_control.model.Lote;
import com.pedro.lab_control.model.Produto;
import com.pedro.lab_control.repository.CategoriaRepository;
import com.pedro.lab_control.repository.LoteRepository;
import com.pedro.lab_control.repository.ProdutoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@SpringBootTest
@Transactional
class LoteIntegracaoOrdenacaoValidadeTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private LoteRepository loteRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void lotesDevemSerRetornadosOrdenadosPorDataValidadeCrescente() {
        Categoria categoria = new Categoria();
        categoria.setNome("Resinas");
        categoria.setAtivo(true);
        categoria = categoriaRepository.save(categoria);

        Produto produto = new Produto();
        produto.setNome("Resina Teste");
        produto.setQuantidadeAtual(0);
        produto.setQuantidadeMinima(0);
        produto.setAtivo(true);
        produto.setCategoria(categoria);
        produto = produtoRepository.save(produto);

        LocalDate hoje = LocalDate.now();

        // Insere DESORDENADO: 60 dias, depois 1 dia, depois 30 dias
        loteRepository.save(lote(produto, hoje.plusDays(60), 5));
        loteRepository.save(lote(produto, hoje.plusDays(1), 10));
        loteRepository.save(lote(produto, hoje.plusDays(30), 7));

        List<Lote> resultado = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId());

        assertEquals(3, resultado.size());
        assertEquals(hoje.plusDays(1), resultado.get(0).getDataValidade());
        assertEquals(hoje.plusDays(30), resultado.get(1).getDataValidade());
        assertEquals(hoje.plusDays(60), resultado.get(2).getDataValidade());
    }

    private Lote lote(Produto produto, LocalDate validade, int quantidade) {
        Lote lote = new Lote();
        lote.setProduto(produto);
        lote.setDataValidade(validade);
        lote.setQuantidade(quantidade);
        lote.setDataEntrada(LocalDateTime.now());
        return lote;
    }
}
