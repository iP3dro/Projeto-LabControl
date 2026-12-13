package com.pedro.lab_control.controller;

import com.pedro.lab_control.dto.MovimentacaoDTO;
import com.pedro.lab_control.exception.ResourceNotFoundException;
import com.pedro.lab_control.model.TipoMovimentacao;
import com.pedro.lab_control.service.MovimentacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MovimentacaoController.class)
@AutoConfigureMockMvc(addFilters = false)
class MovimentacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovimentacaoService movimentacaoService;

    private static MovimentacaoDTO movimentacaoDTO(TipoMovimentacao tipo, Integer quantidade) {
        return new MovimentacaoDTO(1L, tipo, quantidade, null, 1L, "Resina A", 10L, "usuario@teste.com", null);
    }

    @Test
    void listarRetornaMovimentacoes() throws Exception {
        when(movimentacaoService.listar(isNull(), isNull())).thenReturn(List.of(movimentacaoDTO(TipoMovimentacao.ENTRADA, 8)));

        mockMvc.perform(get("/movimentacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("ENTRADA"));
    }

    @Test
    void registrarEntradaRetornaCriada() throws Exception {
        when(movimentacaoService.registrarEntrada(any(), any()))
                .thenReturn(movimentacaoDTO(TipoMovimentacao.ENTRADA, 8));

        mockMvc.perform(post("/movimentacoes/entrada")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produtoId\":1,\"quantidade\":8}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("ENTRADA"));
    }

    @Test
    void registrarEntradaSemProdutoRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/movimentacoes/entrada")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantidade\":8}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Selecione o produto."));
    }

    @Test
    void registrarEntradaComQuantidadeZeroRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/movimentacoes/entrada")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produtoId\":1,\"quantidade\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("A quantidade deve ser maior que zero."));
    }

    @Test
    void registrarSaidaRetornaCriada() throws Exception {
        when(movimentacaoService.registrarSaida(any(), any()))
                .thenReturn(movimentacaoDTO(TipoMovimentacao.SAIDA, 3));

        mockMvc.perform(post("/movimentacoes/saida")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produtoId\":1,\"loteId\":10,\"quantidade\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("SAIDA"));
    }

    @Test
    void registrarSaidaSemLoteRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/movimentacoes/saida")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produtoId\":1,\"quantidade\":3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Selecione o lote."));
    }

    @Test
    void registrarDescarteRetornaCriada() throws Exception {
        when(movimentacaoService.registrarDescarte(any(), any()))
                .thenReturn(movimentacaoDTO(TipoMovimentacao.DESCARTE, 5));

        mockMvc.perform(post("/movimentacoes/descarte")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produtoId\":1,\"loteId\":10,\"quantidade\":5,\"motivo\":\"vencido\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("DESCARTE"));
    }

    @Test
    void registrarDescarteComQuantidadeNegativaRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/movimentacoes/descarte")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produtoId\":1,\"loteId\":10,\"quantidade\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("A quantidade deve ser maior que zero."));
    }

    @Test
    void registrarEntradaDeProdutoInexistenteRetornaNotFound() throws Exception {
        when(movimentacaoService.registrarEntrada(any(), any()))
                .thenThrow(new ResourceNotFoundException("Produto não encontrado."));

        mockMvc.perform(post("/movimentacoes/entrada")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produtoId\":99,\"quantidade\":8}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Produto não encontrado."));
    }
}
