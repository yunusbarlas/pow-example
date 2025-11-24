package org.ybarlas.pow.model;

public record ChallengeResponse(
    String jwt,
    String challenge,
    int difficulty
) {
}
