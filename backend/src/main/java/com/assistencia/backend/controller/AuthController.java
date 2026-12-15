package com.assistencia.backend.controller;

import com.assistencia.backend.dto.LoginRequest;
import com.assistencia.backend.dto.LoginResponse;
import com.assistencia.backend.dto.UsuarioResponse;
import com.assistencia.backend.model.Usuario;
import com.assistencia.backend.service.TokenService;
import com.assistencia.backend.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UsuarioService usuarioService;
    private final TokenService tokenService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest dados) {
        Usuario usuario = usuarioService.autenticar(dados.getEmail(), dados.getSenha());
        String token = tokenService.gerar(usuario);
        return ResponseEntity.ok(new LoginResponse(token, usuario));
    }
}
