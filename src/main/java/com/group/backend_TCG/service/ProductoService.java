package com.group.backend_TCG.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.group.backend_TCG.dto.ProductoRequest;
import com.group.backend_TCG.dto.ProductoResponse;
import com.group.backend_TCG.entity.Producto;
import com.group.backend_TCG.exception.RecursoNoEncontradoException;
import com.group.backend_TCG.repository.ProductoRepository;

@Service
@Transactional(readOnly = true)
public class ProductoService {

    private final ProductoRepository productoRepository;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    public List<ProductoResponse> listar() {
        return productoRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductoResponse buscarPorId(Long id) {
        return toResponse(obtenerEntidad(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        Producto producto = new Producto();
        aplicarDatos(producto, request);
        return toResponse(productoRepository.save(producto));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto producto = obtenerEntidad(id);
        aplicarDatos(producto, request);
        return toResponse(productoRepository.save(producto));
    }

    @Transactional
    public void desactivar(Long id) {
        Producto producto = obtenerEntidad(id);
        producto.setActivo(false);
        productoRepository.save(producto);
    }

    private Producto obtenerEntidad(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un producto con id " + id));
    }

    private void aplicarDatos(Producto producto, ProductoRequest request) {
        producto.setGame(request.game().trim());
        producto.setName(request.name().trim());
        producto.setDescription(request.description());
        producto.setPrice(request.price());
        producto.setImage(request.image());
        producto.setStock(request.stock() == null ? 0 : request.stock());
        producto.setActivo(request.activo() == null ? true : request.activo());
    }

    private ProductoResponse toResponse(Producto producto) {
        return new ProductoResponse(
                producto.getId(),
                producto.getGame(),
                producto.getName(),
                producto.getDescription(),
                producto.getPrice(),
                producto.getImage(),
                producto.getStock(),
                producto.getActivo());
    }
}
