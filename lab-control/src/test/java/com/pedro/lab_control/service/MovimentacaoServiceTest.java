package com.pedro.lab_control.service;

import com.pedro.lab_control.dto.DescarteRequest;
import com.pedro.lab_control.dto.EntradaRequest;
import com.pedro.lab_control.dto.MovimentacaoDTO;
import com.pedro.lab_control.dto.SaidaRequest;
import com.pedro.lab_control.exception.RegraDeNegocioException;
import com.pedro.lab_control.exception.ResourceNotFoundException;
import com.pedro.lab_control.model.Lote;
import com.pedro.lab_control.model.Movimentacao;
import com.pedro.lab_control.model.Produto;
import com.pedro.lab_control.model.TipoMovimentacao;
import com.pedro.lab_control.repository.LoteRepository;
import com.pedro.lab_control.repository.MovimentacaoRepository;
import com.pedro.lab_control.repository.ProdutoRepository;
import com.pedro.lab_control.security.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovimentacaoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private LoteRepository loteRepository;

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    private MovimentacaoService service;
    private final UsuarioAutenticado usuario = new UsuarioAutenticado("uid-1", "usuario@teste.com");

    @BeforeEach
    void setUp() {
        service = new MovimentacaoService(movimentacaoRepository, produtoRepository, loteRepository);
    }

    @Test
    void entradaCriaLoteERegistraAutoria() {
        Produto produto = produto(1L);
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto));
        when(loteRepository.somarQuantidadePorProduto(1L)).thenReturn(8);
        when(loteRepository.save(any(Lote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movimentacaoRepository.save(any(Movimentacao.class))).thenAnswer(inv -> inv.getArgument(0));

        MovimentacaoDTO dto = service.registrarEntrada(new EntradaRequest(1L, 8, null), usuario);

        assertEquals(TipoMovimentacao.ENTRADA, dto.tipo());
        assertEquals(8, dto.quantidade());
        assertEquals("usuario@teste.com", dto.usuarioEmail());
    }

    @Test
    void saidaConsomeQuantidadeDoLote() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(1L, 10L, 5)));
        when(loteRepository.somarQuantidadePorProduto(1L)).thenReturn(2);
        when(movimentacaoRepository.save(any(Movimentacao.class))).thenAnswer(inv -> inv.getArgument(0));

        service.registrarSaida(new SaidaRequest(1L, 10L, 3), usuario);

        verify(loteRepository).saveAndFlush(argThat(lote -> lote.getQuantidade() == 2));
    }

    @Test
    void saidaAcimaDoEstoqueLancaRegraDeNegocio() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(1L, 10L, 2)));

        assertThrows(RegraDeNegocioException.class,
                () -> service.registrarSaida(new SaidaRequest(1L, 10L, 5), usuario));
    }

    @Test
    void saidaDeLoteDeOutroProdutoLancaRegraDeNegocio() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(2L, 10L, 5)));

        assertThrows(RegraDeNegocioException.class,
                () -> service.registrarSaida(new SaidaRequest(1L, 10L, 1), usuario));
    }

    @Test
    void produtoInexistenteLancaResourceNotFound() {
        when(produtoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.registrarEntrada(new EntradaRequest(999L, 1, null), usuario));
    }

    @Test
    void conflitoDeVersaoNaSaidaLancaRegraDeNegocioComMensagemDeRecarga() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(1L, 10L, 10)));
        when(loteRepository.saveAndFlush(any(Lote.class)))
                .thenThrow(new OptimisticLockingFailureException("conflito de versao simulado"));

        RegraDeNegocioException ex = assertThrows(RegraDeNegocioException.class,
                () -> service.registrarSaida(new SaidaRequest(1L, 10L, 8), usuario));

        assertTrue(ex.getMessage().contains("alterado por outra operação"));
    }

    @Test
    void descarteTotalZeraLoteERegistraMotivo() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(1L, 10L, 5)));
        when(loteRepository.somarQuantidadePorProduto(1L)).thenReturn(0);
        when(movimentacaoRepository.save(any(Movimentacao.class))).thenAnswer(inv -> inv.getArgument(0));

        MovimentacaoDTO dto = service.registrarDescarte(new DescarteRequest(1L, 10L, null, "vencido"), usuario);

        assertEquals(TipoMovimentacao.DESCARTE, dto.tipo());
        assertEquals(5, dto.quantidade());
        assertEquals("vencido", dto.motivo());
        verify(loteRepository).saveAndFlush(argThat(lote -> lote.getQuantidade() == 0));
    }

    @Test
    void descarteParcialDecrementaQuantidadeDoLote() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(1L, 10L, 5)));
        when(loteRepository.somarQuantidadePorProduto(1L)).thenReturn(2);
        when(movimentacaoRepository.save(any(Movimentacao.class))).thenAnswer(inv -> inv.getArgument(0));

        service.registrarDescarte(new DescarteRequest(1L, 10L, 3, null), usuario);

        verify(loteRepository).saveAndFlush(argThat(lote -> lote.getQuantidade() == 2));
    }

    @Test
    void descarteDeLoteDeOutroProdutoLancaRegraDeNegocio() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(2L, 10L, 5)));

        assertThrows(RegraDeNegocioException.class,
                () -> service.registrarDescarte(new DescarteRequest(1L, 10L, null, null), usuario));
    }

    @Test
    void descarteDeLoteInexistenteLancaResourceNotFound() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.registrarDescarte(new DescarteRequest(1L, 99L, null, null), usuario));
    }

    @Test
    void descarteAcimaDoEstoqueLancaRegraDeNegocio() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(1L, 10L, 2)));

        assertThrows(RegraDeNegocioException.class,
                () -> service.registrarDescarte(new DescarteRequest(1L, 10L, 5, null), usuario));
    }

    @Test
    void descarteDeLoteZeradoLancaRegraDeNegocio() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(1L, 10L, 0)));

        assertThrows(RegraDeNegocioException.class,
                () -> service.registrarDescarte(new DescarteRequest(1L, 10L, null, null), usuario));
    }

    @Test
    void conflitoDeVersaoNoDescarteLancaRegraDeNegocioComMensagemDeRecarga() {
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto(1L)));
        when(loteRepository.findById(10L)).thenReturn(Optional.of(lote(1L, 10L, 10)));
        when(loteRepository.saveAndFlush(any(Lote.class)))
                .thenThrow(new OptimisticLockingFailureException("conflito de versao simulado"));

        RegraDeNegocioException ex = assertThrows(RegraDeNegocioException.class,
                () -> service.registrarDescarte(new DescarteRequest(1L, 10L, 5, null), usuario));

        assertTrue(ex.getMessage().contains("alterado por outra operação"));
    }

    @Test
    void listarMapeiaMovimentacoes() {
        Movimentacao mov = new Movimentacao();
        mov.setId(1L);
        mov.setTipo(TipoMovimentacao.ENTRADA);
        mov.setQuantidade(8);
        mov.setData(LocalDateTime.now());
        mov.setProduto(produto(1L));

        when(movimentacaoRepository.filtrar(1L, TipoMovimentacao.ENTRADA)).thenReturn(List.of(mov));

        List<MovimentacaoDTO> dtos = service.listar(1L, TipoMovimentacao.ENTRADA);

        assertEquals(1, dtos.size());
        assertEquals(TipoMovimentacao.ENTRADA, dtos.get(0).tipo());
    }

    private Produto produto(Long id) {
        Produto produto = new Produto();
        produto.setId(id);
        produto.setQuantidadeAtual(0);
        return produto;
    }

    private Lote lote(Long produtoId, Long loteId, int quantidade) {
        Lote lote = new Lote();
        lote.setId(loteId);
        lote.setProduto(produto(produtoId));
        lote.setQuantidade(quantidade);
        return lote;
    }
}
