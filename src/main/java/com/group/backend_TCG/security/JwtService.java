package com.group.backend_TCG.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.group.backend_TCG.entity.Usuario;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {
    private final SecretKey key;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalArgumentException("app.jwt.secret debe tener al menos 32 bytes");
        this.key = new SecretKeySpec(bytes, "HmacSHA256");
    }

    public String create(Usuario usuario) {
        Instant now = Instant.now();
        return Jwts.builder().subject(usuario.getEmail()).claim("uid", usuario.getId())
                .claim("role", usuario.getRol().getNombre()).issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(60 * 60 * 8))).signWith(key).compact();
    }

    public String subject(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
    }
}
