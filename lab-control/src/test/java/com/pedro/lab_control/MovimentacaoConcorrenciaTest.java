package com.pedro.lab_control;

import com.pedro.lab_control.dto.EntradaRequest;
import com.pedro.lab_control.dto.SaidaRequest;
import com.pedro.lab_control.exception.RegraDeNegocioException;
import com.pedro.lab_control.model.Categoria;
import com.pedro.lab_control.model.Lote;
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
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringBootTest
class MovimentacaoConcorrenciaTest {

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
    private MovimentacaoRepository movimentacaoRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final UsuarioAutenticado usuario = new UsuarioAutenticado("uid-1", "usuario@teste.com");

    @AfterEach
    void limparBanco() {
        movimentacaoRepository.deleteAll();
        loteRepository.deleteAll();
        produtoRepository.deleteAll();
        categoriaRepository.deleteAll();
    }

    @Test
    void duasSaidasConcorrentesNoMesmoLoteApenasUmaSucedeESaldoNaoFicaNegativo() throws Exception {
        Produto produto = criarProduto();
        service.registrarEntrada(new EntradaRequest(produto.getId(), 10, null), usuario);
        Long loteId = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId()).get(0).getId();

        List<Future<Boolean>> resultados = executarConcorrentemente(2, indice -> {
            try {
                service.registrarSaida(new SaidaRequest(produto.getId(), loteId, 8), usuario);
                return true;
            } catch (RegraDeNegocioException | OptimisticLockingFailureException e) {
                return false;
            }
        });

        int sucessos = 0;
        int falhas = 0;
        for (Future<Boolean> resultado : resultados) {
            if (resultado.get(30, TimeUnit.SECONDS)) {
                sucessos++;
            } else {
                falhas++;
            }
        }

        assertEquals(1, sucessos, "Apenas uma saída deveria ter sucesso");
        assertEquals(1, falhas, "A segunda saída deveria falhar");

        Lote loteFinal = loteRepository.findById(loteId).orElseThrow();
        Produto produtoFinal = produtoRepository.findById(produto.getId()).orElseThrow();

        assertEquals(2, loteFinal.getQuantidade());
        assertEquals(2, produtoFinal.getQuantidadeAtual());
        assertTrue(loteFinal.getQuantidade() >= 0);
        assertTrue(produtoFinal.getQuantidadeAtual() >= 0);
    }

    @Test
    void duasSaidasConcorrentesEmLotesDiferentesDoMesmoProdutoMantemSaldoCorreto() throws Exception {
        Produto produto = criarProduto();
        service.registrarEntrada(new EntradaRequest(produto.getId(), 10, LocalDate.now().plusDays(30)), usuario);
        service.registrarEntrada(new EntradaRequest(produto.getId(), 5, LocalDate.now().plusDays(60)), usuario);

        List<Lote> lotes = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId());
        Long loteA = lotes.get(0).getId();
        Long loteB = lotes.get(1).getId();

        List<Future<Boolean>> resultados = executarConcorrentemente(2, indice -> {
            try {
                Long lote = indice == 0 ? loteA : loteB;
                int quantidade = indice == 0 ? 3 : 2;
                service.registrarSaida(new SaidaRequest(produto.getId(), lote, quantidade), usuario);
                return true;
            } catch (Exception e) {
                return false;
            }
        });

        boolean sucessoA = resultados.get(0).get(30, TimeUnit.SECONDS);
        boolean sucessoB = resultados.get(1).get(30, TimeUnit.SECONDS);

        int saidaA = sucessoA ? 3 : 0;
        int saidaB = sucessoB ? 2 : 0;
        int saldoEsperado = 15 - saidaA - saidaB;

        Produto produtoFinal = produtoRepository.findById(produto.getId()).orElseThrow();
        List<Lote> lotesFinais = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId());
        int somaLotes = lotesFinais.stream().mapToInt(Lote::getQuantidade).sum();

        assertEquals(somaLotes, produtoFinal.getQuantidadeAtual(),
                "O saldo do produto deve ser igual à soma das quantidades dos lotes");
        assertEquals(saldoEsperado, produtoFinal.getQuantidadeAtual());
        assertTrue(somaLotes >= 0);
    }

    @Test
    void entradasConcorrentesNoMesmoProdutoNaoCausamLostUpdateNoSaldo() throws Exception {
        Produto produto = criarProduto();
        int quantidadePorEntrada = 10;

        List<Future<Boolean>> resultados = executarConcorrentemente(2, indice -> {
            try {
                service.registrarEntrada(new EntradaRequest(produto.getId(), quantidadePorEntrada, null), usuario);
                return true;
            } catch (RegraDeNegocioException | OptimisticLockingFailureException e) {
                return false;
            }
        });

        int sucessos = 0;
        for (Future<Boolean> resultado : resultados) {
            if (resultado.get(30, TimeUnit.SECONDS)) {
                sucessos++;
            }
        }

        assertTrue(sucessos >= 1, "Pelo menos uma entrada concorrente deveria ter sucesso");

        Produto produtoFinal = produtoRepository.findById(produto.getId()).orElseThrow();
        List<Lote> lotesPersistidos = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId());
        int somaLotes = lotesPersistidos.stream().mapToInt(Lote::getQuantidade).sum();

        assertEquals(sucessos * quantidadePorEntrada, somaLotes,
                "Apenas as entradas com sucesso devem deixar lotes persistidos (as demais sofrem rollback)");
        assertEquals(somaLotes, produtoFinal.getQuantidadeAtual(),
                "O saldo não pode sofrer lost update: deve ser igual à soma dos lotes persistidos");
    }

    @Test
    void salvarVersaoDesatualizadaLancaConflitoDeVersao() {
        Produto produto = criarProduto();
        service.registrarEntrada(new EntradaRequest(produto.getId(), 10, null), usuario);
        Long loteId = loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(produto.getId()).get(0).getId();

        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        // Duas leituras independentes da MESMA versão do lote
        Lote versaoA = tx.execute(status -> loteRepository.findById(loteId).orElseThrow());
        Lote versaoB = tx.execute(status -> loteRepository.findById(loteId).orElseThrow());
        assertEquals(versaoA.getVersion(), versaoB.getVersion());

        // Primeira transação atualiza e commita (incrementa a versão)
        tx.execute(status -> {
            Lote lote = loteRepository.findById(loteId).orElseThrow();
            lote.setQuantidade(2);
            loteRepository.saveAndFlush(lote);
            return null;
        });

        // Segunda transação tenta gravar a versão antiga -> conflito determinístico
        assertThrows(OptimisticLockingFailureException.class, () -> {
            tx.execute(status -> {
                versaoB.setQuantidade(0);
                loteRepository.saveAndFlush(versaoB);
                return null;
            });
        });
    }

    private List<Future<Boolean>> executarConcorrentemente(int totalThreads, TarefaConcorrente tarefa) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch pronto = new CountDownLatch(totalThreads);
        CountDownLatch inicio = new CountDownLatch(1);
        List<Future<Boolean>> resultados = new ArrayList<>();

        for (int i = 0; i < totalThreads; i++) {
            int indice = i;
            resultados.add(executor.submit(() -> {
                pronto.countDown();
                inicio.await();
                return tarefa.executar(indice);
            }));
        }

        pronto.await(30, TimeUnit.SECONDS);
        inicio.countDown();
        executor.shutdown();
        return resultados;
    }

    private Produto criarProduto() {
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
        return produtoRepository.save(produto);
    }

    @FunctionalInterface
    private interface TarefaConcorrente {
        boolean executar(int indice) throws Exception;
    }
}
