package com.pedro.lab_control.service;

import com.pedro.lab_control.dto.ProdutoDTO;
import com.pedro.lab_control.dto.ProdutoRequest;
import com.pedro.lab_control.dto.RelatorioComprasDTO;
import com.pedro.lab_control.exception.RegraDeNegocioException;
import com.pedro.lab_control.exception.ResourceNotFoundException;
import com.pedro.lab_control.model.Categoria;
import com.pedro.lab_control.model.Lote;
import com.pedro.lab_control.model.Produto;
import com.pedro.lab_control.repository.CategoriaRepository;
import com.pedro.lab_control.repository.LoteRepository;
import com.pedro.lab_control.repository.MovimentacaoRepository;
import com.pedro.lab_control.repository.ProdutoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private LoteRepository loteRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    private ProdutoService service;

    @BeforeEach
    void setUp() {
        service = new ProdutoService(produtoRepository, categoriaRepository, loteRepository, movimentacaoRepository);
    }

    @Test
    void salvarCriaProdutoAtivoComEstoqueZero() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria(1L, "Resinas")));
        when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProdutoDTO dto = service.salvar(new ProdutoRequest("Resina A2", 5, 1L));

        assertTrue(dto.ativo());
        assertEquals(0, dto.quantidadeAtual());
        assertEquals("Resina A2", dto.nome());
    }

    @Test
    void alterarStatusDesativaProduto() {
        Produto produto = produto(1L, "Resina A", 0, 5, categoria(1L, "Resinas"));
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto));
        when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loteRepository.findByQuantidadeGreaterThanOrderByDataValidadeAsc(0)).thenReturn(List.of());

        ProdutoDTO dto = service.alterarStatus(1L, false);

        assertFalse(dto.ativo());
    }

    @Test
    void listarSemInativosFiltraApenasAtivos() {
        when(produtoRepository.buscar(null, null, true)).thenReturn(List.of());
        when(loteRepository.findByQuantidadeGreaterThanOrderByDataValidadeAsc(0)).thenReturn(List.of());

        service.listar(null, null, false);

        verify(produtoRepository).buscar(null, null, true);
    }

    @Test
    void listarComBuscaPassaTermoMinusculoComCuringa() {
        when(produtoRepository.buscar("%resina%", null, true)).thenReturn(List.of());
        when(loteRepository.findByQuantidadeGreaterThanOrderByDataValidadeAsc(0)).thenReturn(List.of());

        service.listar("  Resina ", null, false);

        verify(produtoRepository).buscar("%resina%", null, true);
    }

    @Test
    void listarComCategoriaFiltraPorCategoria() {
        when(produtoRepository.buscar(null, 3L, true)).thenReturn(List.of());
        when(loteRepository.findByQuantidadeGreaterThanOrderByDataValidadeAsc(0)).thenReturn(List.of());

        service.listar(null, 3L, false);

        verify(produtoRepository).buscar(null, 3L, true);
    }

    @Test
    void listarIncluindoInativosPassaAtivoNulo() {
        when(produtoRepository.buscar(null, null, null)).thenReturn(List.of());
        when(loteRepository.findByQuantidadeGreaterThanOrderByDataValidadeAsc(0)).thenReturn(List.of());

        service.listar(null, null, true);

        verify(produtoRepository).buscar(null, null, null);
    }

    @Test
    void gerarRelatorioAgrupaPorCategoria() {
        Categoria resinas = categoria(1L, "Resinas");
        Categoria porcelanas = categoria(2L, "Porcelanas");

        Produto p1 = produto(1L, "Resina A", 2, 5, resinas);
        Produto p2 = produto(2L, "Resina B", 1, 3, resinas);
        Produto p3 = produto(3L, "Porcelana X", 0, 2, porcelanas);

        when(produtoRepository.findRepor()).thenReturn(List.of(p1, p2, p3));
        when(loteRepository.findByQuantidadeGreaterThanOrderByDataValidadeAsc(0)).thenReturn(List.of());

        RelatorioComprasDTO relatorio = service.gerarRelatorioCompras();

        assertEquals(2, relatorio.categorias().size());
        assertEquals("Resinas", relatorio.categorias().get(0).categoria().nome());
        assertEquals(2, relatorio.categorias().get(0).produtos().size());
        assertEquals("Porcelanas", relatorio.categorias().get(1).categoria().nome());
        assertEquals(1, relatorio.categorias().get(1).produtos().size());
    }

    @Test
    void excluirProdutoSemHistoricoDeleta() {
        Produto produto = produto(1L, "Resina A", 0, 5, categoria(1L, "Resinas"));
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto));
        when(loteRepository.existsByProdutoId(1L)).thenReturn(false);
        when(movimentacaoRepository.existsByProdutoId(1L)).thenReturn(false);

        service.excluir(1L);

        verify(produtoRepository).delete(produto);
    }

    @Test
    void excluirProdutoComLotesLancaErro() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L, "Resina A", 0, 5, categoria(1L, "Resinas"))));
        when(loteRepository.existsByProdutoId(1L)).thenReturn(true);

        assertThrows(RegraDeNegocioException.class, () -> service.excluir(1L));
    }

    @Test
    void excluirProdutoComMovimentacoesLancaErro() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L, "Resina A", 0, 5, categoria(1L, "Resinas"))));
        when(loteRepository.existsByProdutoId(1L)).thenReturn(false);
        when(movimentacaoRepository.existsByProdutoId(1L)).thenReturn(true);

        assertThrows(RegraDeNegocioException.class, () -> service.excluir(1L));
    }

    @Test
    void buscarPorIdRetornaProduto() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L, "Resina A", 0, 5, categoria(1L, "Resinas"))));
        when(loteRepository.findByProdutoIdOrderByDataValidadeAscIdAsc(1L)).thenReturn(List.of());

        ProdutoDTO dto = service.buscarPorId(1L);

        assertEquals("Resina A", dto.nome());
    }

    @Test
    void buscarPorIdInexistenteLancaErro() {
        when(produtoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.buscarPorId(99L));
    }

    @Test
    void atualizarAlteraNome() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L, "Resina A", 0, 5, categoria(1L, "Resinas"))));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria(1L, "Resinas")));
        when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loteRepository.findByQuantidadeGreaterThanOrderByDataValidadeAsc(0)).thenReturn(List.of());

        ProdutoDTO dto = service.atualizar(1L, new ProdutoRequest("Resina B", 5, 1L));

        assertEquals("Resina B", dto.nome());
    }

    @Test
    void atualizarProdutoInexistenteLancaErro() {
        when(produtoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.atualizar(99L, new ProdutoRequest("Resina B", 5, 1L)));
    }

    @Test
    void salvarComCategoriaInexistenteLancaErro() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.salvar(new ProdutoRequest("Resina A", 5, 99L)));
    }

    @Test
    void listarComBuscaEmBrancoPassaTermoNulo() {
        when(produtoRepository.buscar(null, null, true)).thenReturn(List.of());
        when(loteRepository.findByQuantidadeGreaterThanOrderByDataValidadeAsc(0)).thenReturn(List.of());

        service.listar("   ", null, false);

        verify(produtoRepository).buscar(null, null, true);
    }

    @Test
    void listarSomaApenasLotesValidosNoSaldo() {
        Produto p = produto(1L, "Resina A", 0, 5, categoria(1L, "Resinas"));
        when(produtoRepository.buscar(null, null, true)).thenReturn(List.of(p));
        when(loteRepository.findByQuantidadeGreaterThanOrderByDataValidadeAsc(0))
                .thenReturn(List.of(
                        lote(1L, 10, LocalDate.now().plusDays(30)),
                        lote(1L, 5, null),
                        lote(1L, 7, LocalDate.now().minusDays(1))));

        List<ProdutoDTO> dtos = service.listar(null, null, false);

        assertEquals(1, dtos.size());
        assertEquals(15, dtos.get(0).quantidadeAtual());
    }

    private Categoria categoria(Long id, String nome) {
        Categoria categoria = new Categoria();
        categoria.setId(id);
        categoria.setNome(nome);
        categoria.setAtivo(true);
        return categoria;
    }

    private Produto produto(Long id, String nome, int atual, int minima, Categoria categoria) {
        Produto produto = new Produto();
        produto.setId(id);
        produto.setNome(nome);
        produto.setQuantidadeAtual(atual);
        produto.setQuantidadeMinima(minima);
        produto.setAtivo(true);
        produto.setCategoria(categoria);
        return produto;
    }

    private Lote lote(Long produtoId, int quantidade, LocalDate validade) {
        Lote lote = new Lote();
        lote.setProduto(produto(produtoId, "Resina", 0, 5, categoria(1L, "Resinas")));
        lote.setQuantidade(quantidade);
        lote.setDataValidade(validade);
        return lote;
    }
}
