package org.ybarlas.pow.service;

import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Service;
import org.ybarlas.pow.model.Challenge;
import org.ybarlas.pow.util.JWTUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class ProofOfWorkService {

    private final JWTUtils jwtUtils;

    private static final int DEFAULT_DIFFICULTY = 4; //Number of leading zeros required in hash
    private static final long CHALLENGE_VALIDITY_MS = 5L * 60 * 1000; // 5 minutes
    private static final SecureRandom RANDOM = new SecureRandom();

    public ProofOfWorkService(JWTUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    public Challenge generateChallenge() {
        byte[] randomBytes = new byte[32];
        RANDOM.nextBytes(randomBytes);

        String data = generateRandomData();
        long now = System.currentTimeMillis();
        long expiresAt = now + CHALLENGE_VALIDITY_MS;

        String jwt = jwtUtils.generateJWT(data, now, expiresAt, DEFAULT_DIFFICULTY);

        return new Challenge(jwt, data, DEFAULT_DIFFICULTY, expiresAt);
    }

    public boolean verifyProof(String jwt, long nonce) {
        try {
            Claims claims = jwtUtils.parseJWT(jwt);

            String data = claims.get("data", String.class);
            int difficulty = claims.get("difficulty", Integer.class);

            String hash = sha256(data + nonce);
            return meetsDigitalDifficulty(hash, difficulty);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Checks if hash meets the difficulty requirement (leading zeros)
     */
    private boolean meetsDigitalDifficulty(String hash, int difficulty) {
        if (hash.length() < difficulty) {
            return false;
        }
        
        for (int i = 0; i < difficulty; i++) {
            if (hash.charAt(i) != '0') {
                return false;
            }
        }
        
        return true;
    }

    /**
     * Computes SHA-256 hash of input string
     */
    private String sha256(String input) throws Exception {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    input.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new Exception("SHA-256 algorithm not available", e);
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }

    private String generateRandomData() {
        byte[] randomBytes = new byte[16];
        RANDOM.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }
}
