package org.ybarlas.pow.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Component
public class JWTUtils {

    @Value("${jwt.secret}")
    private String jwtSecretString;

    private JwtParser jwtParser;
    private SecretKey secretKey;

    public JWTUtils() {
        // Constructor is intentionally empty
        // Initialization happens in @PostConstruct method
    }

    @PostConstruct
    private void init() {
        this.secretKey = Keys.hmacShaKeyFor(jwtSecretString.getBytes(StandardCharsets.UTF_8));
        this.jwtParser = Jwts.parserBuilder()
                .setSigningKey(this.secretKey)
                .build();
    }

    /**
     * Generates a JWT token with the provided data and expiration
     */
    public String generateJWT(String data, long now, long expiresAt, int difficulty) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("data", data);
        claims.put("iat", now);
        claims.put("exp", expiresAt);
        claims.put("difficulty", difficulty);

        return Jwts.builder()
                .setClaims(claims)
                .signWith(secretKey)
                .compact();
    }

    /**
     * Parses and validates a JWT token, returning the claims
     */
    public Claims parseJWT(String jwt) throws JwtException {
        return jwtParser.parseClaimsJws(jwt).getBody();
    }
}

