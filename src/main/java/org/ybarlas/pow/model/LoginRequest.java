package org.ybarlas.pow.model;

public record LoginRequest(
    String username,
    String password,
    String challenge,
    long nonce
) {
}
