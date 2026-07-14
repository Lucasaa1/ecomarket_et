package com.ecomarket.order.model;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum EstadoPedido {
    PENDIENTE,
    PAGADO,
    ENTREGADO,
    CANCELADO;

    @JsonCreator
    public static EstadoPedido desdeJson(String value) {
        if (value == null) {
            return null;
        }
        return EstadoPedido.valueOf(value);
    }
}
