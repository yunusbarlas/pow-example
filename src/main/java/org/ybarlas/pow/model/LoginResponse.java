package org.ybarlas.pow.model;

public record LoginResponse(
    boolean success,
    String message,
    String token
) {
}
