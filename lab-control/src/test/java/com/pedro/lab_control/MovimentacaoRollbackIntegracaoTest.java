package com.pedro.lab_control;

import com.pedro.lab_control.dto.EntradaRequest;
import com.pedro.lab_control.dto.SaidaRequest;
import com.pedro.lab_control.model.Categoria;
import com.pedro.lab_control.model.Lote;
import com.pedro.lab_control.model.Movimentacao;
import com.pedro.lab_control.model.Produto;
import com.pedro.lab_control.repository.CategoriaRepository;
import com.pedro.lab_control.repository.LoteRepository;
import com.pedro.lab_control.repository.MovimentacaoRepository;
import com.pedro.lab_control.repository.ProdutoRepository;
import com.pedro.lab_control.security.UsuarioAutenticado;
import com.pedro.lab_control.service.MovimentacaoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@Testcontainers
@SpringBootTest
class MovimentacaoRollbackIntegracaoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MovimentacaoService service;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private LoteRepository loteRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private MovimentacaoRepository movimentacaoRepository;

    private final UsuarioAutenticado usuario = new UsuarioAutenticado("uid-1", "usuario@teste.com");

    @AfterEach
    void limparBanco() {
        jdbcTemplate.update("DELETE FROM tb_movimentacoes");
        jdbcTemplate.update("DELETE FROM tb_lotes");
        jdbcTemplate.update("DELETE FROM tb_produtos");
        jdbcTemplate.update("DELETE FROM tb_categorias");
    }

    @Test
    void falhaAoSalvarEntradaReverteLoteEEstoque() {
        Produto produto = criarProduto();

        when(movimentacaoRepository.save(any(Movimentacao.class)))
                .thenThrow(new RuntimeException("falha simulada ao salvar movimentacao"));

        assertThrows(RuntimeException.class,
                () -> service.registrarEntrada(new EntradaRequest(produto.getId(), 10, null), usuario));

        // Rollback: nem o lote nem o saldo devem ter sido persistidos
        assertTrue(loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId()).isEmpty());
        assertEquals(0, produtoRepository.findById(produto.getId()).orElseThrow().getQuantidadeAtual());
    }

    @Test
    void falhaAoSalvarSaidaReverteQuantidadeDoLoteEEstoque() {
        Produto produto = criarProduto();

        when(movimentacaoRepository.save(any(Movimentacao.class)))
                .thenAnswer(inv -> inv.getArgument(0))
                .thenThrow(new RuntimeException("falha simulada ao salvar movimentacao"));

        // Entrada valida (primeira chamada do save)
        service.registrarEntrada(new EntradaRequest(produto.getId(), 10, null), usuario);
        Lote lote = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId()).get(0);

        // Saida falha no salvamento da movimentacao e deve sofrer rollback
        assertThrows(RuntimeException.class,
                () -> service.registrarSaida(new SaidaRequest(produto.getId(), lote.getId(), 4), usuario));

        Lote loteFinal = loteRepository.findById(lote.getId()).orElseThrow();
        assertEquals(10, loteFinal.getQuantidade());
        assertEquals(10, produtoRepository.findById(produto.getId()).orElseThrow().getQuantidadeAtual());
    }

    private Produto criarProduto() {
        Categoria categoria = new Categoria();
        categoria.setNome("Resinas");
        categoria.setAtivo(true);
        categoria = categoriaRepository.save(categoria);

        Produto produto = new Produto();
        produto.setNome("Produto Teste");
        produto.setQuantidadeAtual(0);
        produto.setQuantidadeMinima(0);
        produto.setAtivo(true);
        produto.setCategoria(categoria);
        return produtoRepository.save(produto);
    }
}
