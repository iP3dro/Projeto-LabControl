package com.pedro.lab_control.controller;

import com.pedro.lab_control.dto.RelatorioComprasDTO;
import com.pedro.lab_control.service.ProdutoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RelatorioController.class)
@AutoConfigureMockMvc(addFilters = false)
class RelatorioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProdutoService produtoService;

    @Test
    void relatorioComprasRetornaOk() throws Exception {
        when(produtoService.gerarRelatorioCompras()).thenReturn(new RelatorioComprasDTO(List.of()));

        mockMvc.perform(get("/relatorios/compras"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categorias").isArray());
    }
}
