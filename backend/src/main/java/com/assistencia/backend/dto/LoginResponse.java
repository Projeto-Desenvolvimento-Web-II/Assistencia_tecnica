package com.assistencia.backend.dto;

import com.assistencia.backend.model.Usuario;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LoginResponse {
    private final String token;
    private final UsuarioResponse usuario;

    public LoginResponse(String token, Usuario usuario) {
        this.token = token;
        this.usuario = new UsuarioResponse(usuario);
    }
}
