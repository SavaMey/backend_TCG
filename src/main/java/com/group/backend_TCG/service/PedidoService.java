package com.group.backend_TCG.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.group.backend_TCG.dto.DetallePedidoRequest;
import com.group.backend_TCG.dto.DetallePedidoResponse;
import com.group.backend_TCG.dto.PedidoCreateRequest;
import com.group.backend_TCG.dto.PedidoResponse;
import com.group.backend_TCG.dto.PedidoUpdateRequest;
import com.group.backend_TCG.entity.DetallePedido;
import com.group.backend_TCG.entity.Pedido;
import com.group.backend_TCG.entity.Producto;
import com.group.backend_TCG.entity.Usuario;
import com.group.backend_TCG.exception.RecursoEnConflictoException;
import com.group.backend_TCG.exception.RecursoNoEncontradoException;
import com.group.backend_TCG.exception.SolicitudInvalidaException;
import com.group.backend_TCG.repository.DetallePedidoRepository;
import com.group.backend_TCG.repository.PedidoRepository;
import com.group.backend_TCG.repository.ProductoRepository;
import com.group.backend_TCG.repository.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final EntityManager entityManager;

    public PedidoService(
            PedidoRepository pedidoRepository,
            DetallePedidoRepository detallePedidoRepository,
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository,
            EntityManager entityManager) {
        this.pedidoRepository = pedidoRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.entityManager = entityManager;
    }

    public List<PedidoResponse> listar() {
        return pedidoRepository.findAllByOrderByIdDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    public PedidoResponse buscarPorId(Long id) {
        return toResponse(obtenerPedido(id));
    }

    @Transactional
    public PedidoResponse crear(PedidoCreateRequest request) {
        Usuario usuario = usuarioRepository.findById(request.usuarioId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con id " + request.usuarioId()));
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new RecursoEnConflictoException("No se pueden crear pedidos para un usuario inactivo");
        }

        validarProductosUnicos(request.detalles());
        List<DetallePedidoRequest> lineasOrdenadas = request.detalles().stream()
                .sorted((a, b) -> a.productoId().compareTo(b.productoId()))
                .toList();

        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setEstado("PENDIENTE");
        pedido.setTotal(0);
        pedido = pedidoRepository.saveAndFlush(pedido);

        List<DetallePedido> detalles = new ArrayList<>();
        long total = 0;
        for (DetallePedidoRequest linea : lineasOrdenadas) {
            Producto producto = obtenerProductoBloqueado(linea.productoId());
            if (!Boolean.TRUE.equals(producto.getActivo())) {
                throw new RecursoEnConflictoException(
                        "El producto " + producto.getId() + " está inactivo");
            }
            if (producto.getStock() < linea.cantidad()) {
                throw new RecursoEnConflictoException(
                        "Stock insuficiente para el producto " + producto.getId());
            }

            long subtotal;
            try {
                subtotal = Math.multiplyExact((long) producto.getPrice(), linea.cantidad());
                total = Math.addExact(total, subtotal);
            } catch (ArithmeticException exception) {
                throw new SolicitudInvalidaException("El total del pedido supera el límite permitido");
            }
            if (total > Integer.MAX_VALUE) {
                throw new SolicitudInvalidaException("El total del pedido supera el límite permitido");
            }

            producto.setStock(producto.getStock() - linea.cantidad());
            productoRepository.save(producto);

            DetallePedido detalle = new DetallePedido();
            detalle.setPedido(pedido);
            detalle.setProducto(producto);
            detalle.setCantidad(linea.cantidad());
            detalle.setPrecioUnitario(producto.getPrice());
            detalles.add(detalle);
        }

        pedido.setTotal((int) total);
        pedidoRepository.saveAndFlush(pedido);
        detallePedidoRepository.saveAllAndFlush(detalles);
        entityManager.refresh(pedido);
        return toResponse(pedido);
    }

    @Transactional
    public PedidoResponse actualizarEstado(Long id, PedidoUpdateRequest request) {
        Pedido pedido = obtenerPedidoBloqueado(id);
        String nuevoEstado = request.estado();
        if (pedido.getEstado().equals(nuevoEstado)) {
            return toResponse(pedido);
        }

        if (!esTransicionPermitida(pedido.getEstado(), nuevoEstado)) {
            throw new RecursoEnConflictoException(
                    "No se permite cambiar el estado de " + pedido.getEstado() + " a " + nuevoEstado);
        }
        if ("CANCELADO".equals(nuevoEstado)) {
            restaurarStock(pedido.getId());
        }

        pedido.setEstado(nuevoEstado);
        pedidoRepository.saveAndFlush(pedido);
        entityManager.refresh(pedido);
        return toResponse(pedido);
    }

    @Transactional
    public void cancelar(Long id) {
        Pedido pedido = obtenerPedidoBloqueado(id);
        if ("CANCELADO".equals(pedido.getEstado())) {
            return;
        }
        if (!"PENDIENTE".equals(pedido.getEstado())) {
            throw new RecursoEnConflictoException("Solo se pueden cancelar pedidos pendientes");
        }

        restaurarStock(pedido.getId());
        pedido.setEstado("CANCELADO");
        pedidoRepository.save(pedido);
    }

    private Pedido obtenerPedido(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un pedido con id " + id));
    }

    private Pedido obtenerPedidoBloqueado(Long id) {
        return pedidoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un pedido con id " + id));
    }

    private Producto obtenerProductoBloqueado(Long id) {
        return productoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un producto con id " + id));
    }

    private void validarProductosUnicos(List<DetallePedidoRequest> detalles) {
        Set<Long> ids = new HashSet<>();
        for (DetallePedidoRequest detalle : detalles) {
            if (!ids.add(detalle.productoId())) {
                throw new SolicitudInvalidaException(
                        "No repitas productos en las líneas del pedido; indica una sola cantidad por producto");
            }
        }
    }

    private boolean esTransicionPermitida(String actual, String nuevo) {
        return switch (actual) {
            case "PENDIENTE" -> "PAGADO".equals(nuevo) || "CANCELADO".equals(nuevo);
            case "PAGADO" -> "ENVIADO".equals(nuevo);
            case "ENVIADO" -> "COMPLETADO".equals(nuevo);
            default -> false;
        };
    }

    private void restaurarStock(Long pedidoId) {
        List<DetallePedido> detalles = detallePedidoRepository.findAllByPedidoIdOrderByIdAsc(pedidoId);
        detalles.stream()
                .sorted((a, b) -> a.getProducto().getId().compareTo(b.getProducto().getId()))
                .forEach(detalle -> {
                    Producto producto = obtenerProductoBloqueado(detalle.getProducto().getId());
                    long stockRestaurado = (long) producto.getStock() + detalle.getCantidad();
                    if (stockRestaurado > Integer.MAX_VALUE) {
                        throw new RecursoEnConflictoException(
                                "No se puede restaurar el stock del producto " + producto.getId());
                    }
                    producto.setStock((int) stockRestaurado);
                    productoRepository.save(producto);
                });
    }

    private PedidoResponse toResponse(Pedido pedido) {
        List<DetallePedidoResponse> detalles = detallePedidoRepository
                .findAllByPedidoIdOrderByIdAsc(pedido.getId()).stream()
                .map(detalle -> new DetallePedidoResponse(
                        detalle.getId(),
                        detalle.getProducto().getId(),
                        detalle.getProducto().getName(),
                        detalle.getCantidad(),
                        detalle.getPrecioUnitario()))
                .toList();

        return new PedidoResponse(
                pedido.getId(),
                pedido.getUsuario().getId(),
                pedido.getEstado(),
                pedido.getTotal(),
                pedido.getCreadoEn(),
                detalles);
    }
}
