package com.pedro.lab_control.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FirebaseTokenFilterTest {

    private final FirebaseTokenFilter filter = new FirebaseTokenFilter();

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void semAuthorizationNaoAutentica() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader("Authorization")).thenReturn(null);

        filter.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void tokenInvalidoLimpaContexto() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer token-invalido");

        try (MockedStatic<FirebaseAuth> authStatic = mockStatic(FirebaseAuth.class)) {
            FirebaseAuth firebaseAuth = mock(FirebaseAuth.class);
            authStatic.when(FirebaseAuth::getInstance).thenReturn(firebaseAuth);
            when(firebaseAuth.verifyIdToken("token-invalido")).thenThrow(new RuntimeException("token invalido"));

            filter.doFilterInternal(request, response, chain);
        }

        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void tokenValidoAutenticaComPerfilPadrao() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer token-valido");

        try (MockedStatic<FirebaseAuth> authStatic = mockStatic(FirebaseAuth.class)) {
            FirebaseAuth firebaseAuth = mock(FirebaseAuth.class);
            authStatic.when(FirebaseAuth::getInstance).thenReturn(firebaseAuth);

            FirebaseToken decodedToken = mock(FirebaseToken.class);
            when(decodedToken.getUid()).thenReturn("uid-1");
            when(decodedToken.getEmail()).thenReturn("usuario@teste.com");
            when(decodedToken.getClaims()).thenReturn(Map.of());
            when(firebaseAuth.verifyIdToken("token-valido")).thenReturn(decodedToken);

            filter.doFilterInternal(request, response, chain);
        }

        verify(chain).doFilter(request, response);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("uid-1", ((UsuarioAutenticado) auth.getPrincipal()).uid());
        assertEquals("ROLE_ADMIN", auth.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void perfilDoTokenEhUsadoComoAuthority() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer token-valido");

        try (MockedStatic<FirebaseAuth> authStatic = mockStatic(FirebaseAuth.class)) {
            FirebaseAuth firebaseAuth = mock(FirebaseAuth.class);
            authStatic.when(FirebaseAuth::getInstance).thenReturn(firebaseAuth);

            FirebaseToken decodedToken = mock(FirebaseToken.class);
            when(decodedToken.getUid()).thenReturn("uid-1");
            when(decodedToken.getEmail()).thenReturn("usuario@teste.com");
            when(decodedToken.getClaims()).thenReturn(Map.of("perfil", "operador"));
            when(firebaseAuth.verifyIdToken("token-valido")).thenReturn(decodedToken);

            filter.doFilterInternal(request, response, chain);
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("ROLE_OPERADOR", auth.getAuthorities().iterator().next().getAuthority());
    }
}
