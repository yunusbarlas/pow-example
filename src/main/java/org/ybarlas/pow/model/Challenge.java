package org.ybarlas.pow.model;

public record Challenge(
    String jwt,
    String data,
    int difficulty,
    long expiresAt
) {
}
