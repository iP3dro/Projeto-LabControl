package com.pedro.lab_control.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void trataNaoEncontrado() {
        ResponseEntity<Map<String, String>> resp = handler.tratarNaoEncontrado(new ResourceNotFoundException("X não encontrado."));

        assertEquals(HttpStatus.NOT_FOUND, resp.getStatusCode());
        assertEquals("X não encontrado.", resp.getBody().get("erro"));
    }

    @Test
    void trataRegraDeNegocio() {
        ResponseEntity<Map<String, String>> resp = handler.tratarRegraDeNegocio(new RegraDeNegocioException("Erro de negócio"));

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        assertEquals("Erro de negócio", resp.getBody().get("erro"));
    }

    @Test
    void trataValidacaoComErroDeCampo() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(new FieldError("obj", "campo", "mensagem de validacao")));

        ResponseEntity<Map<String, String>> resp = handler.tratarValidacao(ex);

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        assertEquals("mensagem de validacao", resp.getBody().get("erro"));
    }

    @Test
    void trataValidacaoSemErroDeCampoRetornaPadrao() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of());

        ResponseEntity<Map<String, String>> resp = handler.tratarValidacao(ex);

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        assertEquals("Dados inválidos.", resp.getBody().get("erro"));
    }

    @Test
    void trataViolacaoDeIntegridade() {
        DataIntegrityViolationException ex = mock(DataIntegrityViolationException.class);

        ResponseEntity<Map<String, String>> resp = handler.tratarViolacaoDeIntegridade(ex);

        assertEquals(HttpStatus.CONFLICT, resp.getStatusCode());
        assertEquals("Não é possível excluir este registro, pois ele está vinculado a outros itens no sistema.",
                resp.getBody().get("erro"));
    }
}
