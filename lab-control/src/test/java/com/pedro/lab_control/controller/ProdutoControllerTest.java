package com.pedro.lab_control.controller;

import com.pedro.lab_control.dto.CategoriaDTO;
import com.pedro.lab_control.dto.ProdutoDTO;
import com.pedro.lab_control.exception.RegraDeNegocioException;
import com.pedro.lab_control.exception.ResourceNotFoundException;
import com.pedro.lab_control.service.ProdutoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProdutoController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProdutoService produtoService;

    private static ProdutoDTO produtoDTO() {
        return new ProdutoDTO(1L, "Resina A", 0, 5, new CategoriaDTO(1L, "Resinas", true),
                "REPOR", null, null, null, true);
    }

    @Test
    void listarRetornaProdutos() throws Exception {
        when(produtoService.listar(null, null, false)).thenReturn(List.of(produtoDTO()));

        mockMvc.perform(get("/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Resina A"));
    }

    @Test
    void listarReporRetornaProdutos() throws Exception {
        when(produtoService.listarRepor()).thenReturn(List.of(produtoDTO()));

        mockMvc.perform(get("/produtos/repor"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("REPOR"));
    }

    @Test
    void buscarPorIdRetornaProduto() throws Exception {
        when(produtoService.buscarPorId(1L)).thenReturn(produtoDTO());

        mockMvc.perform(get("/produtos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void buscarProdutoInexistenteRetornaNotFound() throws Exception {
        when(produtoService.buscarPorId(99L))
                .thenThrow(new ResourceNotFoundException("Produto não encontrado."));

        mockMvc.perform(get("/produtos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Produto não encontrado."));
    }

    @Test
    void salvarRetornaCriado() throws Exception {
        when(produtoService.salvar(any())).thenReturn(produtoDTO());

        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Resina A\",\"quantidadeMinima\":5,\"categoriaId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Resina A"));
    }

    @Test
    void salvarSemNomeRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"quantidadeMinima\":5,\"categoriaId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Informe o nome do produto."));
    }

    @Test
    void salvarComMinimoNegativoRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Resina A\",\"quantidadeMinima\":-1,\"categoriaId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("A quantidade mínima não pode ser negativa."));
    }

    @Test
    void salvarSemCategoriaRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Resina A\",\"quantidadeMinima\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Selecione uma categoria."));
    }

    @Test
    void atualizarRetornaOk() throws Exception {
        when(produtoService.atualizar(eq(1L), any())).thenReturn(produtoDTO());

        mockMvc.perform(put("/produtos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Resina A\",\"quantidadeMinima\":5,\"categoriaId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Resina A"));
    }

    @Test
    void alterarStatusRetornaOk() throws Exception {
        when(produtoService.alterarStatus(1L, false)).thenReturn(produtoDTO());

        mockMvc.perform(patch("/produtos/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ativo\":false}"))
                .andExpect(status().isOk());
    }

    @Test
    void excluirRetornaNoContent() throws Exception {
        mockMvc.perform(delete("/produtos/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void excluirProdutoComHistoricoRetornaBadRequest() throws Exception {
        doThrow(new RegraDeNegocioException("Não é possível excluir este produto: existem lotes ou movimentações vinculados a ele."))
                .when(produtoService).excluir(1L);

        mockMvc.perform(delete("/produtos/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Não é possível excluir este produto: existem lotes ou movimentações vinculados a ele."));
    }
}
