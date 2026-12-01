package com.group.backend_TCG.dto;

public record LoginResponse(String token, Long id, String nombre, String email, String rol) {
    
}
