package com.pedro.lab_control.controller;

import com.pedro.lab_control.dto.CategoriaDTO;
import com.pedro.lab_control.dto.LoteDTO;
import com.pedro.lab_control.exception.ResourceNotFoundException;
import com.pedro.lab_control.service.LoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LoteController.class)
@AutoConfigureMockMvc(addFilters = false)
class LoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoteService loteService;

    private static LoteDTO loteDTO() {
        return new LoteDTO(10L, 1L, "Resina A", new CategoriaDTO(1L, "Resinas", true),
                5, LocalDate.now().plusDays(30), LocalDateTime.now(), 30L, false);
    }

    @Test
    void listarPorProdutoRetornaLotes() throws Exception {
        when(loteService.listarPorProduto(1L)).thenReturn(List.of(loteDTO()));

        mockMvc.perform(get("/lotes").param("produtoId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void listarPorProdutoInexistenteRetornaNotFound() throws Exception {
        when(loteService.listarPorProduto(99L))
                .thenThrow(new ResourceNotFoundException("Produto não encontrado."));

        mockMvc.perform(get("/lotes").param("produtoId", "99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Produto não encontrado."));
    }

    @Test
    void listarVencimentosRetornaLotes() throws Exception {
        when(loteService.listarVencimentos(30)).thenReturn(List.of(loteDTO()));

        mockMvc.perform(get("/lotes/vencimento"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void listarVencimentosRespeitaParametroDias() throws Exception {
        when(loteService.listarVencimentos(60)).thenReturn(List.of(loteDTO()));

        mockMvc.perform(get("/lotes/vencimento").param("dias", "60"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }
}
