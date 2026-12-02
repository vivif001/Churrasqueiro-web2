package com.churrasqueiro.gestao.security;

import com.churrasqueiro.gestao.model.Cargo;
import com.churrasqueiro.gestao.model.Funcionario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "churrasqueiro-web2-secret-key-ads-ifpe-paulista-2026-segura",
            86400000L
    );

    @Test
    void deveGerarEValidarTokenJwtCorretamente() {
        Funcionario funcionario = Funcionario.builder()
                .id(1L)
                .nome("Administrador Chefe")
                .email("admin@hamburgueria.com")
                .cargo(Cargo.ADMIN)
                .ativo(true)
                .build();

        String token = jwtService.gerarToken(funcionario);

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertTrue(jwtService.isTokenValido(token));
        assertEquals("admin@hamburgueria.com", jwtService.extrairEmail(token));
    }

    @Test
    void deveRejeitarTokenInvalido() {
        assertFalse(jwtService.isTokenValido("token.invalido.aqui"));
    }
}
