package com.ecomarket.order.security;

public record UsuarioAutenticado(
        Integer id,
        String correo,
        String rol
) {
    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }
}
