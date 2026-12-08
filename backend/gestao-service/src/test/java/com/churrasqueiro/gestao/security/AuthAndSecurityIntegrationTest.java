package com.churrasqueiro.gestao.security;

import com.churrasqueiro.gestao.config.SecurityConfig;
import com.churrasqueiro.gestao.controller.AuthController;
import com.churrasqueiro.gestao.controller.FuncionarioController;
import com.churrasqueiro.gestao.dto.FuncionarioResponseDTO;
import com.churrasqueiro.gestao.dto.LoginResponseDTO;
import com.churrasqueiro.gestao.model.Cargo;
import com.churrasqueiro.gestao.model.Funcionario;
import com.churrasqueiro.gestao.repository.FuncionarioRepository;
import com.churrasqueiro.gestao.service.FuncionarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, FuncionarioController.class})
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
        "jwt.secret=churrasqueiro-web2-secret-key-ads-ifpe-paulista-2026-segura",
        "jwt.expiration=86400000"
})
class AuthAndSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private FuncionarioService funcionarioService;

    @MockitoBean
    private FuncionarioRepository funcionarioRepository;

    @Test
    void deveBloquearAcessoSemTokenEmRotaProtegida() throws Exception {
        mockMvc.perform(get("/api/funcionarios"))
                .andExpect(status().isForbidden());
    }

    @Test
    void devePermitirLoginSemTokenERetornarJwt() throws Exception {
        LoginResponseDTO resposta = LoginResponseDTO.builder()
                .id(1L)
                .nome("Administrador Chefe")
                .email("admin@hamburgueria.com")
                .cargo(Cargo.ADMIN)
                .token("jwt-simulado")
                .mensagem("Login realizado com sucesso!")
                .build();

        when(funcionarioService.autenticar(any())).thenReturn(resposta);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@hamburgueria.com\",\"senha\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-simulado"))
                .andExpect(jsonPath("$.cargo").value("ADMIN"));
    }

    @Test
    void devePermitirAcessoEmRotaProtegidaComTokenJwtValido() throws Exception {
        Funcionario admin = Funcionario.builder()
                .id(1L)
                .nome("Administrador Chefe")
                .email("admin@hamburgueria.com")
                .cargo(Cargo.ADMIN)
                .ativo(true)
                .build();

        String tokenReal = jwtService.gerarToken(admin);

        when(funcionarioRepository.findByEmail("admin@hamburgueria.com"))
                .thenReturn(Optional.of(admin));
        when(funcionarioService.listarTodos())
                .thenReturn(List.of(FuncionarioResponseDTO.builder()
                        .id(1L)
                        .nome("Administrador Chefe")
                        .email("admin@hamburgueria.com")
                        .cargo(Cargo.ADMIN)
                        .ativo(true)
                        .build()));

        mockMvc.perform(get("/api/funcionarios")
                        .header("Authorization", "Bearer " + tokenReal))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("admin@hamburgueria.com"));
    }
}
