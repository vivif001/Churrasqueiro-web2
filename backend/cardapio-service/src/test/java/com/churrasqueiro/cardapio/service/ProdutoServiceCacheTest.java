package com.churrasqueiro.cardapio.service;

import com.churrasqueiro.cardapio.dto.ProdutoRequestDTO;
import com.churrasqueiro.cardapio.dto.ProdutoResponseDTO;
import com.churrasqueiro.cardapio.model.CategoriaProduto;
import com.churrasqueiro.cardapio.model.Produto;
import com.churrasqueiro.cardapio.repository.ProdutoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(classes = ProdutoServiceCacheTest.TestConfig.class)
class ProdutoServiceCacheTest {

    @Configuration
    @EnableCaching
    static class TestConfig {
        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("produtos", "cardapio_estatisticas");
        }

        @Bean
        ProdutoRepository produtoRepository() {
            return mock(ProdutoRepository.class);
        }

        @Bean
        ProdutoService produtoService(ProdutoRepository repository) {
            return new ProdutoService(repository);
        }
    }

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private ProdutoRepository repository;

    @Autowired
    private CacheManager cacheManager;

    private Produto produtoExemplo;

    @BeforeEach
    void setUp() {
        reset(repository);
        cacheManager.getCacheNames().forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) cache.clear();
        });

        produtoExemplo = Produto.builder()
                .id(1L)
                .nome("Picanha Burger")
                .categoria(CategoriaProduto.BURGERS)
                .preco(new BigDecimal("42.00"))
                .descricao("Hambúrguer artesanal de picanha")
                .disponivel(true)
                .destaque(true)
                .tempoPreparoMinutos(15)
                .build();
    }

    @Test
    void deveRetornarDoCacheSemConsultarBancoNaSegundaChamada() {
        when(repository.findAll()).thenReturn(List.of(produtoExemplo));

        List<ProdutoResponseDTO> primeiraChamada = produtoService.listarTodos(null, null, null);
        List<ProdutoResponseDTO> segundaChamada = produtoService.listarTodos(null, null, null);

        assertEquals(1, primeiraChamada.size());
        assertEquals(1, segundaChamada.size());
        assertEquals("Picanha Burger", segundaChamada.get(0).getNome());

        // Garante que o repositório (banco) foi consultado APENAS 1 vez
        verify(repository, times(1)).findAll();
    }

    @Test
    void deveInvalidarCacheQuandoNovoProdutoForSalvo() {
        when(repository.findAll()).thenReturn(List.of(produtoExemplo));
        when(repository.save(any(Produto.class))).thenReturn(produtoExemplo);

        // 1ª leitura -> vai ao banco e popula o cache
        produtoService.listarTodos(null, null, null);

        // Escrita -> deve invalidar o cache (@CacheEvict)
        ProdutoRequestDTO novoProduto = new ProdutoRequestDTO();
        novoProduto.setNome("Costela Smash");
        novoProduto.setCategoria(CategoriaProduto.SMASHES);
        novoProduto.setPreco(new BigDecimal("35.00"));
        novoProduto.setDescricao("Smash de costela");
        produtoService.salvar(novoProduto);

        // 2ª leitura -> como o cache foi limpo, precisa ir ao banco novamente
        produtoService.listarTodos(null, null, null);

        verify(repository, times(2)).findAll();
    }
}
