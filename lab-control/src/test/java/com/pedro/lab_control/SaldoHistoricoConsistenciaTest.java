package com.pedro.lab_control;

import com.pedro.lab_control.dto.DescarteRequest;
import com.pedro.lab_control.dto.EntradaRequest;
import com.pedro.lab_control.dto.SaidaRequest;
import com.pedro.lab_control.exception.RegraDeNegocioException;
import com.pedro.lab_control.model.Categoria;
import com.pedro.lab_control.model.Lote;
import com.pedro.lab_control.model.Movimentacao;
import com.pedro.lab_control.model.Produto;
import com.pedro.lab_control.model.TipoMovimentacao;
import com.pedro.lab_control.repository.CategoriaRepository;
import com.pedro.lab_control.repository.LoteRepository;
import com.pedro.lab_control.repository.MovimentacaoRepository;
import com.pedro.lab_control.repository.ProdutoRepository;
import com.pedro.lab_control.security.UsuarioAutenticado;
import com.pedro.lab_control.service.MovimentacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringBootTest
@Transactional
class SaldoHistoricoConsistenciaTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MovimentacaoService service;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private MovimentacaoRepository movimentacaoRepository;

    @Autowired
    private LoteRepository loteRepository;

    private final UsuarioAutenticado usuario = new UsuarioAutenticado("uid-1", "usuario@teste.com");

    @Test
    void saldoIgualASomaDosLotesEHistoricoCoerente() {
        Produto produto = criarProduto(0);

        service.registrarEntrada(new EntradaRequest(produto.getId(), 10, LocalDate.now().plusDays(30)), usuario);
        service.registrarEntrada(new EntradaRequest(produto.getId(), 5, LocalDate.now().plusDays(60)), usuario);
        Long loteId = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId()).stream()
                .filter(l -> l.getQuantidade() > 0)
                .findFirst()
                .orElseThrow()
                .getId();
        service.registrarSaida(new SaidaRequest(produto.getId(), loteId, 3), usuario);

        Produto atualizado = produtoRepository.findById(produto.getId()).orElseThrow();

        // Soma líquida das movimentações no banco
        List<com.pedro.lab_control.model.Movimentacao> historico =
                movimentacaoRepository.filtrar(produto.getId(), null);

        Integer somaMovimentacoes = 0;
        for (com.pedro.lab_control.model.Movimentacao m : historico) {
            if (m.getTipo().name().equals("ENTRADA")) {
                somaMovimentacoes += m.getQuantidade();
            } else {
                somaMovimentacoes -= m.getQuantidade();
            }
        }

        assertEquals(12, atualizado.getQuantidadeAtual());
        assertEquals(12, somaMovimentacoes);
    }

    @Test
    void loteVencidoNaoContaNoSaldoDoProduto() {
        Produto produto = criarProduto(0);
        service.registrarEntrada(new EntradaRequest(produto.getId(), 10, LocalDate.now().minusDays(1)), usuario);

        Produto atualizado = produtoRepository.findById(produto.getId()).orElseThrow();

        assertEquals(0, atualizado.getQuantidadeAtual());
    }

    @Test
    void saidaDeLoteVencidoEhBloqueada() {
        Produto produto = criarProduto(0);
        service.registrarEntrada(new EntradaRequest(produto.getId(), 10, LocalDate.now().minusDays(1)), usuario);
        Long loteId = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId()).get(0).getId();

        RegraDeNegocioException ex = assertThrows(RegraDeNegocioException.class,
                () -> service.registrarSaida(new SaidaRequest(produto.getId(), loteId, 1), usuario));

        assertTrue(ex.getMessage().contains("vencido"));
    }

    @Test
    void produtoComApenasLoteVencidoApareceParaReposicao() {
        Produto produto = criarProduto(5);
        service.registrarEntrada(new EntradaRequest(produto.getId(), 10, LocalDate.now().minusDays(1)), usuario);

        boolean aparece = produtoRepository.findRepor().stream()
                .anyMatch(p -> p.getId().equals(produto.getId()));

        assertTrue(aparece);
    }

    @Test
    void descarteDeLoteVencidoRegistraMovimentacaoEZeraLote() {
        Produto produto = criarProduto(0);
        service.registrarEntrada(new EntradaRequest(produto.getId(), 10, LocalDate.now().minusDays(1)), usuario);
        Long loteId = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId()).get(0).getId();

        service.registrarDescarte(new DescarteRequest(produto.getId(), loteId, null, "vencido"), usuario);

        Lote loteFinal = loteRepository.findById(loteId).orElseThrow();
        assertEquals(0, loteFinal.getQuantidade());

        Movimentacao descarte = movimentacaoRepository.filtrar(produto.getId(), null).stream()
                .filter(m -> m.getTipo() == TipoMovimentacao.DESCARTE)
                .findFirst()
                .orElseThrow();
        assertEquals(10, descarte.getQuantidade());
        assertEquals("vencido", descarte.getMotivo());
        assertEquals("uid-1", descarte.getUsuarioUid());
    }

    private Produto criarProduto(int quantidadeMinima) {
        Categoria categoria = new Categoria();
        categoria.setNome("Resinas");
        categoria.setAtivo(true);
        categoria = categoriaRepository.save(categoria);

        Produto produto = new Produto();
        produto.setNome("Produto Teste");
        produto.setQuantidadeAtual(0);
        produto.setQuantidadeMinima(quantidadeMinima);
        produto.setAtivo(true);
        produto.setCategoria(categoria);
        return produtoRepository.save(produto);
    }
}
