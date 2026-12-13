package com.pedro.lab_control.controller;

import com.pedro.lab_control.dto.CategoriaDTO;
import com.pedro.lab_control.exception.RegraDeNegocioException;
import com.pedro.lab_control.exception.ResourceNotFoundException;
import com.pedro.lab_control.service.CategoriaService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoriaController.class)
@AutoConfigureMockMvc(addFilters = false)
class CategoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoriaService categoriaService;

    @Test
    void listarRetornaCategorias() throws Exception {
        when(categoriaService.listarTodas(false))
                .thenReturn(List.of(new CategoriaDTO(1L, "Resinas", true)));

        mockMvc.perform(get("/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Resinas"));
    }

    @Test
    void salvarRetornaCriada() throws Exception {
        when(categoriaService.salvar(any())).thenReturn(new CategoriaDTO(1L, "Resinas", true));

        mockMvc.perform(post("/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Resinas\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Resinas"));
    }

    @Test
    void salvarSemNomeRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Informe o nome da categoria."));
    }

    @Test
    void salvarComNomeLongoRetornaBadRequest() throws Exception {
        String nomeLongo = "x".repeat(101);
        mockMvc.perform(post("/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"" + nomeLongo + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("O nome da categoria deve ter no máximo 100 caracteres."));
    }

    @Test
    void atualizarRetornaOk() throws Exception {
        when(categoriaService.atualizar(eq(1L), any())).thenReturn(new CategoriaDTO(1L, "Resinas", true));

        mockMvc.perform(put("/categorias/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Resinas\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void alterarStatusRetornaOk() throws Exception {
        when(categoriaService.alterarStatus(1L, false)).thenReturn(new CategoriaDTO(1L, "Resinas", false));

        mockMvc.perform(patch("/categorias/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ativo\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void alterarStatusSemStatusRetornaBadRequest() throws Exception {
        mockMvc.perform(patch("/categorias/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Informe o status."));
    }

    @Test
    void excluirRetornaNoContent() throws Exception {
        mockMvc.perform(delete("/categorias/1"))
                .andExpect(status().isNoContent());

        verify(categoriaService).excluir(1L);
    }

    @Test
    void categoriaInexistenteRetornaNotFound() throws Exception {
        when(categoriaService.alterarStatus(eq(99L), anyBoolean()))
                .thenThrow(new ResourceNotFoundException("Categoria não encontrada."));

        mockMvc.perform(patch("/categorias/99/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ativo\":false}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Categoria não encontrada."));
    }

    @Test
    void excluirCategoriaComProdutosRetornaBadRequest() throws Exception {
        doThrow(new RegraDeNegocioException("Não é possível excluir esta categoria: existem produtos vinculados a ela."))
                .when(categoriaService).excluir(1L);

        mockMvc.perform(delete("/categorias/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Não é possível excluir esta categoria: existem produtos vinculados a ela."));
    }
}
