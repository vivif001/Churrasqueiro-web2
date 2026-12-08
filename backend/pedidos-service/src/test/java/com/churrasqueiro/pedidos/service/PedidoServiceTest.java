package com.churrasqueiro.pedidos.service;

import com.churrasqueiro.pedidos.dto.ItemPedidoRequestDTO;
import com.churrasqueiro.pedidos.dto.PedidoRequestDTO;
import com.churrasqueiro.pedidos.dto.PedidoResponseDTO;
import com.churrasqueiro.pedidos.model.Pedido;
import com.churrasqueiro.pedidos.model.StatusPedido;
import com.churrasqueiro.pedidos.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PedidoServiceTest {

    private PedidoRepository repository;
    private PedidoService service;

    @BeforeEach
    void setUp() {
        repository = mock(PedidoRepository.class);
        service = new PedidoService(repository);
    }

    @Test
    void deveRejeitarPedidoSemItens() {
        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setMesa("Mesa 02");
        dto.setItens(List.of());

        assertThrows(IllegalArgumentException.class, () -> service.criarPedido(dto));
        verify(repository, never()).save(any());
    }

    @Test
    void deveCalcularTotalNoBackendIgnorandoValorDoCliente() {
        ItemPedidoRequestDTO item = new ItemPedidoRequestDTO();
        item.setNome("Picanha Burger");
        item.setQuantidade(2);
        item.setPreco(new BigDecimal("40.00"));

        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setMesa("Mesa 05");
        dto.setTotal(new BigDecimal("1.00"));
        dto.setItens(List.of(item));

        when(repository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoResponseDTO salvo = service.criarPedido(dto);

        assertEquals(new BigDecimal("80.00"), salvo.getTotal());
        assertEquals(StatusPedido.RECEBIDO, salvo.getStatus());
    }

    @Test
    void deveImpedirAlteracaoDePedidoJaEntregue() {
        Pedido pedido = new Pedido();
        pedido.setId(10L);
        pedido.setStatus(StatusPedido.ENTREGUE);

        when(repository.findById(10L)).thenReturn(Optional.of(pedido));

        assertThrows(IllegalStateException.class, () -> service.atualizarStatus(10L, StatusPedido.RECEBIDO));
    }
}
