package com.ecomarket.order.service;

import com.ecomarket.order.client.CatalogClient;
import com.ecomarket.order.dto.InventarioRequest;
import com.ecomarket.order.dto.PedidoRequest;
import com.ecomarket.order.dto.PedidoResponse;
import com.ecomarket.order.dto.ProductoDTO;
import com.ecomarket.order.exception.RecursoNoEncontradoException;
import com.ecomarket.order.exception.ServicioRemotoException;
import com.ecomarket.order.exception.StockInsuficienteException;
import com.ecomarket.order.model.EstadoPedido;
import com.ecomarket.order.model.Pedido;
import com.ecomarket.order.repository.PedidoRepository;
import com.ecomarket.order.security.UsuarioAutenticado;
import feign.FeignException;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PedidoService {

    private static final String ESTADO_CANCELADO = "CANCELADO";

    private final PedidoRepository pedidoRepository;
    private final CatalogClient catalogClient;

    @Transactional
    public PedidoResponse crearPedido(PedidoRequest request) {
        UsuarioAutenticado usuario = obtenerUsuarioAutenticado();
        log.info("Iniciando creacion de pedido para usuario autenticado {} y producto {}",
                usuario.id(), request.productoId());
        ProductoDTO producto = obtenerProductoRemoto(request.productoId());
        validarStock(producto, request.cantidad());

        ProductoDTO productoActualizado = descontarStockRemoto(request.productoId(), request.cantidad());
        try {
            Double montoTotal = request.cantidad() * producto.precio();
            log.info("Monto calculado para pedido. cantidad={}, precio={}, total={}",
                    request.cantidad(), producto.precio(), montoTotal);

            Pedido pedido = Pedido.builder()
                    .usuarioId(usuario.id())
                    .productoId(request.productoId())
                    .cantidad(request.cantidad())
                    .fecha(LocalDateTime.now())
                    .estado("PENDIENTE")
                    .stockRestaurado(false)
                    .monto(montoTotal)
                    .build();

            Pedido guardado = pedidoRepository.save(pedido);
            log.info("Pedido creado con id {}. Stock restante producto {}={}",
                    guardado.getId(), productoActualizado.id(), productoActualizado.stock());
            return mapearRespuesta(guardado, producto);
        } catch (RuntimeException ex) {
            log.error("Fallo al guardar pedido despues de descontar stock. Se intentara compensar inventario", ex);
            restaurarStockRemoto(request.productoId(), request.cantidad());
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarPedidos() {
        UsuarioAutenticado usuario = obtenerUsuarioAutenticado();
        log.info("Listando pedidos para usuario {} con rol {}", usuario.id(), usuario.rol());
        List<Pedido> pedidosBase = usuario.esAdmin()
                ? pedidoRepository.findAll()
                : pedidoRepository.findAllByUsuarioId(usuario.id());

        List<PedidoResponse> pedidos = pedidosBase
                .stream()
                .map(this::mapearRespuestaConProducto)
                .toList();
        log.info("Listado de pedidos completado. Total={}", pedidos.size());
        return pedidos;
    }

    @Transactional(readOnly = true)
    public PedidoResponse obtenerPedido(Integer id) {
        UsuarioAutenticado usuario = obtenerUsuarioAutenticado();
        log.info("Buscando pedido con id {}", id);
        Pedido pedido = buscarPedido(id);
        validarAccesoPedido(usuario, pedido);
        return mapearRespuestaConProducto(pedido);
    }

    @Transactional
    public void eliminarPedido(Integer id) {
        UsuarioAutenticado usuario = obtenerUsuarioAutenticado();
        log.info("Iniciando eliminacion de pedido con id {}", id);
        Pedido pedido = buscarPedido(id);
        validarAccesoPedido(usuario, pedido);
        log.info("Evaluando eliminacion de pedido {}. producto={}, cantidad={}, estado={}, stockRestaurado={}",
                id, pedido.getProductoId(), pedido.getCantidad(), pedido.getEstado(), pedido.getStockRestaurado());

        if (debeRestaurarStock(pedido)) {
            restaurarStockRemoto(pedido.getProductoId(), pedido.getCantidad());
            marcarStockRestaurado(pedido);
            log.info("Stock restaurado una vez antes de eliminar pedido {}", id);
        } else {
            log.info("Pedido {} no requiere restauracion de stock; estado={}, stockRestaurado={}",
                    id, pedido.getEstado(), pedido.getStockRestaurado());
        }

        pedidoRepository.delete(pedido);
        log.info("Pedido eliminado con id {}", id);
    }

    @Transactional
    public PedidoResponse cambiarEstado(Integer id, EstadoPedido estado) {
        UsuarioAutenticado usuario = obtenerUsuarioAutenticado();
        log.info("Iniciando cambio de estado para pedido {} a {}", id, estado);
        if (estado == null) {
            throw new IllegalArgumentException("El estado es obligatorio");
        }
        Pedido pedido = buscarPedido(id);
        validarAccesoPedido(usuario, pedido);
        log.info("Evaluando cambio de estado de pedido {}. producto={}, cantidad={}, estadoActual={}, stockRestaurado={}",
                id, pedido.getProductoId(), pedido.getCantidad(), pedido.getEstado(), pedido.getStockRestaurado());

        if (!usuario.esAdmin() && estado != EstadoPedido.CANCELADO) {
            log.warn("Cambio de estado rechazado: usuario {} no puede cambiar pedido {} a {}",
                    usuario.id(), id, estado);
            throw new AccessDeniedException("Los clientes solo pueden cancelar sus propios pedidos");
        }

        if (ESTADO_CANCELADO.equals(pedido.getEstado())) {
            log.warn("Cambio de estado rechazado: pedido {} ya esta cancelado", id);
            throw new IllegalArgumentException("El pedido ya esta cancelado y no puede cambiar de estado");
        }

        if (estado == EstadoPedido.CANCELADO) {
            if (debeRestaurarStock(pedido)) {
                restaurarStockRemoto(pedido.getProductoId(), pedido.getCantidad());
                marcarStockRestaurado(pedido);
                log.info("Stock restaurado una vez por cancelacion de pedido {}", id);
            } else {
                log.info("Pedido {} no requiere restauracion al cancelar; stockRestaurado={}",
                        id, pedido.getStockRestaurado());
            }
        }

        pedido.setEstado(estado.name());
        Pedido actualizado = pedidoRepository.save(pedido);
        log.info("Estado de pedido {} cambiado a {}", id, estado);
        return mapearRespuestaConProducto(actualizado);
    }

    private Pedido buscarPedido(Integer id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Pedido no encontrado con id {}", id);
                    return new RecursoNoEncontradoException("Pedido no encontrado");
                });
    }

    private UsuarioAutenticado obtenerUsuarioAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UsuarioAutenticado usuario)) {
            log.warn("Operacion de pedidos rechazada: usuario autenticado no disponible");
            throw new AccessDeniedException("Usuario autenticado no disponible");
        }
        return usuario;
    }

    private void validarAccesoPedido(UsuarioAutenticado usuario, Pedido pedido) {
        if (usuario.esAdmin() || pedido.getUsuarioId().equals(usuario.id())) {
            return;
        }
        log.warn("Acceso denegado: usuario {} intento operar pedido {} del usuario {}",
                usuario.id(), pedido.getId(), pedido.getUsuarioId());
        throw new AccessDeniedException("No puedes operar pedidos de otro usuario");
    }

    private boolean debeRestaurarStock(Pedido pedido) {
        return !ESTADO_CANCELADO.equals(pedido.getEstado()) && !Boolean.TRUE.equals(pedido.getStockRestaurado());
    }

    private void marcarStockRestaurado(Pedido pedido) {
        pedido.setStockRestaurado(true);
        pedidoRepository.saveAndFlush(pedido);
        log.info("Pedido {} marcado con stock restaurado", pedido.getId());
    }

    private ProductoDTO obtenerProductoRemoto(Integer productoId) {
        try {
            log.info("Llamando catalog-service para obtener producto {}", productoId);
            ProductoDTO producto = catalogClient.obtenerProducto(productoId);
            if (producto == null || producto.id() == null) {
                log.warn("catalog-service respondio producto vacio para id {}", productoId);
                throw new RecursoNoEncontradoException("Producto no encontrado");
            }
            log.info("Producto {} obtenido desde catalog-service con stock {}", producto.id(), producto.stock());
            return producto;
        } catch (FeignException.NotFound ex) {
            log.warn("catalog-service no encontro producto {}", productoId);
            throw new RecursoNoEncontradoException("Producto no encontrado");
        } catch (FeignException.BadRequest ex) {
            log.warn("catalog-service rechazo solicitud para producto {}: {}", productoId, ex.getMessage());
            throw new IllegalArgumentException("Solicitud invalida al consultar catalogo");
        } catch (FeignException.Forbidden ex) {
            log.warn("catalog-service rechazo consulta de producto por permisos. producto={}", productoId);
            throw new AccessDeniedException("Acceso denegado al consultar catalogo");
        } catch (FeignException.Unauthorized ex) {
            log.warn("catalog-service rechazo consulta de producto por falta de autenticacion. producto={}", productoId);
            throw new BadCredentialsException("No autenticado para consultar catalogo");
        } catch (FeignException ex) {
            log.error("Error llamando catalog-service para producto {}. status={}", productoId, ex.status(), ex);
            throw new ServicioRemotoException("No fue posible consultar el catalogo de productos");
        }
    }

    private ProductoDTO descontarStockRemoto(Integer productoId, Integer cantidad) {
        try {
            log.info("Solicitando descuento de stock. producto={}, cantidad={}", productoId, cantidad);
            ProductoDTO producto = catalogClient.descontarStock(productoId, new InventarioRequest(cantidad));
            log.info("Descuento confirmado por catalog-service. producto={}, stockActual={}", producto.id(), producto.stock());
            return producto;
        } catch (FeignException.NotFound ex) {
            log.warn("No se pudo descontar stock: producto {} no existe", productoId);
            throw new RecursoNoEncontradoException("Producto no encontrado");
        } catch (FeignException.Conflict ex) {
            log.warn("No se pudo descontar stock por stock insuficiente. producto={}, cantidad={}", productoId, cantidad);
            throw new StockInsuficienteException("Stock insuficiente para el producto solicitado");
        } catch (FeignException.BadRequest ex) {
            log.warn("catalog-service rechazo descuento de stock por solicitud invalida. producto={}, cantidad={}",
                    productoId, cantidad);
            throw new IllegalArgumentException("Solicitud invalida al descontar inventario");
        } catch (FeignException.Forbidden ex) {
            log.warn("catalog-service rechazo descuento de stock por permisos. producto={}", productoId);
            throw new AccessDeniedException("Acceso denegado al modificar inventario");
        } catch (FeignException.Unauthorized ex) {
            log.warn("catalog-service rechazo descuento de stock por falta de autenticacion. producto={}", productoId);
            throw new BadCredentialsException("No autenticado para modificar inventario");
        } catch (FeignException ex) {
            log.error("Error inesperado descontando stock. producto={}, status={}", productoId, ex.status(), ex);
            throw new ServicioRemotoException("No fue posible descontar stock del producto");
        }
    }

    private ProductoDTO restaurarStockRemoto(Integer productoId, Integer cantidad) {
        try {
            log.info("Solicitando restauracion de stock. producto={}, cantidad={}", productoId, cantidad);
            ProductoDTO producto = catalogClient.restaurarStock(productoId, new InventarioRequest(cantidad));
            log.info("Restauracion confirmada por catalog-service. producto={}, cantidad={}, stockActual={}",
                    producto.id(), cantidad, producto.stock());
            return producto;
        } catch (FeignException.NotFound ex) {
            log.warn("No se pudo restaurar stock: producto {} no existe", productoId);
            throw new RecursoNoEncontradoException("Producto no encontrado");
        } catch (FeignException.BadRequest ex) {
            log.warn("catalog-service rechazo restauracion de stock. producto={}, cantidad={}", productoId, cantidad);
            throw new IllegalArgumentException("Solicitud invalida al restaurar inventario");
        } catch (FeignException.Forbidden ex) {
            log.warn("catalog-service rechazo restauracion de stock por permisos. producto={}", productoId);
            throw new AccessDeniedException("Acceso denegado al modificar inventario");
        } catch (FeignException.Unauthorized ex) {
            log.warn("catalog-service rechazo restauracion de stock por falta de autenticacion. producto={}", productoId);
            throw new BadCredentialsException("No autenticado para modificar inventario");
        } catch (FeignException ex) {
            log.error("Error inesperado restaurando stock. producto={}, status={}", productoId, ex.status(), ex);
            throw new ServicioRemotoException("No fue posible restaurar stock del producto");
        }
    }

    private void validarStock(ProductoDTO producto, Integer cantidad) {
        if (producto.stock() == null || producto.stock() < cantidad) {
            log.warn("Stock insuficiente para producto {}. solicitado={}, disponible={}",
                    producto.id(), cantidad, producto.stock());
            throw new StockInsuficienteException("Stock insuficiente para el producto solicitado");
        }
        log.info("Stock validado para producto {}. solicitado={}, disponible={}",
                producto.id(), cantidad, producto.stock());
    }

    private PedidoResponse mapearRespuestaConProducto(Pedido pedido) {
        ProductoDTO producto = obtenerProductoRemoto(pedido.getProductoId());
        return mapearRespuesta(pedido, producto);
    }

    private PedidoResponse mapearRespuesta(Pedido pedido, ProductoDTO producto) {
        return new PedidoResponse(
                pedido.getId(),
                pedido.getUsuarioId(),
                pedido.getProductoId(),
                producto.nombre(),
                pedido.getCantidad(),
                pedido.getFecha(),
                pedido.getEstado(),
                pedido.getMonto()
        );
    }
}
