package com.churrasqueiro.cardapio.service;

import com.churrasqueiro.cardapio.dto.CardapioEstatisticasDTO;
import com.churrasqueiro.cardapio.dto.ProdutoRequestDTO;
import com.churrasqueiro.cardapio.dto.ProdutoResponseDTO;
import com.churrasqueiro.cardapio.model.CategoriaProduto;
import com.churrasqueiro.cardapio.model.Produto;
import com.churrasqueiro.cardapio.repository.ProdutoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class ProdutoService {

    private final ProdutoRepository repository;

    public ProdutoService(ProdutoRepository repository) {
        this.repository = repository;
    }

    @Cacheable(value = "produtos", key = "{#categoria, #disponivel, #busca}")
    @Transactional(readOnly = true)
    public List<ProdutoResponseDTO> listarTodos(CategoriaProduto categoria, Boolean disponivel, String busca) {
        log.info("[CACHE MISS] Buscando catálogo de produtos no PostgreSQL (categoria={}, disponivel={}, busca='{}')",
                categoria, disponivel, busca);
        String termo = (busca != null && !busca.trim().isEmpty()) ? busca.trim().toLowerCase() : null;
        List<Produto> produtos = repository.findAll();
        return produtos.stream()
                .filter(p -> categoria == null || p.getCategoria() == categoria)
                .filter(p -> disponivel == null || p.getDisponivel().equals(disponivel))
                .filter(p -> termo == null ||
                        (p.getNome() != null && p.getNome().toLowerCase().contains(termo)) ||
                        (p.getDescricao() != null && p.getDescricao().toLowerCase().contains(termo)))
                .map(ProdutoResponseDTO::fromEntity)
                .toList();
    }

    @Cacheable(value = "produtos", key = "#id")
    @Transactional(readOnly = true)
    public ProdutoResponseDTO buscarPorId(Long id) {
        log.info("[CACHE MISS] Buscando produto ID {} no PostgreSQL", id);
        Produto produto = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produto não encontrado com id: " + id));
        return ProdutoResponseDTO.fromEntity(produto);
    }

    @Caching(evict = {
            @CacheEvict(value = "produtos", allEntries = true),
            @CacheEvict(value = "cardapio_estatisticas", allEntries = true)
    })
    @Transactional
    public ProdutoResponseDTO salvar(ProdutoRequestDTO dto) {
        log.info("[CACHE EVICT] Novo produto cadastrado ('{}'). Invalidando cache de produtos.", dto.getNome());
        Produto produto = Produto.builder()
                .nome(dto.getNome().trim())
                .categoria(dto.getCategoria())
                .preco(dto.getPreco())
                .descricao(dto.getDescricao().trim())
                .imagem(dto.getImagem())
                .disponivel(dto.getDisponivel() != null ? dto.getDisponivel() : true)
                .destaque(dto.getDestaque() != null ? dto.getDestaque() : false)
                .tempoPreparoMinutos(dto.getTempoPreparoMinutos() != null ? dto.getTempoPreparoMinutos() : 12)
                .build();

        Produto salvo = repository.save(produto);
        return ProdutoResponseDTO.fromEntity(salvo);
    }

    @Caching(evict = {
            @CacheEvict(value = "produtos", allEntries = true),
            @CacheEvict(value = "cardapio_estatisticas", allEntries = true)
    })
    @Transactional
    public ProdutoResponseDTO atualizar(Long id, ProdutoRequestDTO dto) {
        log.info("[CACHE EVICT] Produto ID {} atualizado. Invalidando cache de produtos.", id);
        Produto produto = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produto não encontrado com id: " + id));

        produto.setNome(dto.getNome().trim());
        produto.setCategoria(dto.getCategoria());
        produto.setPreco(dto.getPreco());
        produto.setDescricao(dto.getDescricao().trim());
        produto.setImagem(dto.getImagem());
        if (dto.getDisponivel() != null) produto.setDisponivel(dto.getDisponivel());
        if (dto.getDestaque() != null) produto.setDestaque(dto.getDestaque());
        if (dto.getTempoPreparoMinutos() != null) produto.setTempoPreparoMinutos(dto.getTempoPreparoMinutos());

        Produto atualizado = repository.save(produto);
        return ProdutoResponseDTO.fromEntity(atualizado);
    }

    @Caching(evict = {
            @CacheEvict(value = "produtos", allEntries = true),
            @CacheEvict(value = "cardapio_estatisticas", allEntries = true)
    })
    @Transactional
    public ProdutoResponseDTO atualizarStatus(Long id, Boolean disponivel) {
        log.info("[CACHE EVICT] Status do produto ID {} alterado para {}. Invalidando cache de produtos.", id, disponivel);
        Produto produto = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produto não encontrado com id: " + id));

        produto.setDisponivel(disponivel);
        Produto atualizado = repository.save(produto);
        return ProdutoResponseDTO.fromEntity(atualizado);
    }

    @Caching(evict = {
            @CacheEvict(value = "produtos", allEntries = true),
            @CacheEvict(value = "cardapio_estatisticas", allEntries = true)
    })
    @Transactional
    public ProdutoResponseDTO alternarStatus(Long id) {
        log.info("[CACHE EVICT] Status do produto ID {} alternado. Invalidando cache de produtos.", id);
        Produto produto = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produto não encontrado com id: " + id));

        produto.setDisponivel(!produto.getDisponivel());
        Produto atualizado = repository.save(produto);
        return ProdutoResponseDTO.fromEntity(atualizado);
    }

    @Caching(evict = {
            @CacheEvict(value = "produtos", allEntries = true),
            @CacheEvict(value = "cardapio_estatisticas", allEntries = true)
    })
    @Transactional
    public void deletar(Long id) {
        log.info("[CACHE EVICT] Produto ID {} removido. Invalidando cache de produtos.", id);
        if (!repository.existsById(id)) {
            throw new RuntimeException("Produto não encontrado com id: " + id);
        }
        repository.deleteById(id);
    }

    @Cacheable(value = "cardapio_estatisticas")
    @Transactional(readOnly = true)
    public CardapioEstatisticasDTO obterEstatisticas() {
        log.info("[CACHE MISS] Calculando estatísticas do cardápio no PostgreSQL");
        long total = repository.count();
        long burgers = repository.countByCategoriaIn(List.of(CategoriaProduto.BURGERS, CategoriaProduto.SMASHES));
        long disponiveis = repository.countByDisponivel(true);
        long esgotados = repository.countByDisponivel(false);

        return CardapioEstatisticasDTO.builder()
                .total(total)
                .burgers(burgers)
                .disponiveis(disponiveis)
                .esgotados(esgotados)
                .build();
    }
}
