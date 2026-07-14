package com.ecomarket.order.repository;

import com.ecomarket.order.model.Pedido;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    List<Pedido> findAllByUsuarioId(Integer usuarioId);
}
