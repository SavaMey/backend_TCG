package com.group.backend_TCG.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.group.backend_TCG.entity.DetallePedido;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Long> {

    List<DetallePedido> findAllByPedidoIdOrderByIdAsc(Long pedidoId);
}
