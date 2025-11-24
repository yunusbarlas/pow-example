package org.ybarlas.pow.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.ybarlas.pow.model.ChallengeResponse;
import org.ybarlas.pow.model.LoginRequest;
import org.ybarlas.pow.service.ProofOfWorkService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class IamControllerIntegrationTest {

    @Autowired
    private IamController iamController;

    @Autowired
    private ProofOfWorkService proofOfWorkService;

    @Test
    void testGetChallenge() {
        ChallengeResponse response = iamController.getChallenge().getBody();

        assertNotNull(response, "Challenge response should not be null");
        assertNotNull(response.jwt(), "JWT should not be null");
        assertNotNull(response.challenge(), "Challenge data should not be null");
        assertEquals(4, response.difficulty(), "Default difficulty should be 4");
    }

    @Test
    void testFullLoginFlowWithValidCredentials() throws Exception {
        ChallengeResponse challengeResponse = iamController.getChallenge().getBody();
        assertNotNull(challengeResponse, "Challenge response should not be null");

        long validNonce = findValidNonce(challengeResponse.challenge(), challengeResponse.difficulty());

        LoginRequest loginRequest = new LoginRequest(
            "demo",
            "password123",
            challengeResponse.jwt(),
            validNonce
        );

        var loginResponse = iamController.login(loginRequest).getBody();

        assertNotNull(loginResponse, "Login response should not be null");
        assertTrue(loginResponse.success(), "Login should be successful");
        assertNotNull(loginResponse.token(), "Token should be provided");
        assertEquals("Login successful", loginResponse.message());
    }

    @Test
    void testLoginWithInvalidProof() {
        ChallengeResponse challengeResponse = iamController.getChallenge().getBody();
        assertNotNull(challengeResponse, "Challenge response should not be null");

        LoginRequest loginRequest = new LoginRequest(
            "demo",
            "password123",
            challengeResponse.jwt(),
            0
        );

        var loginResponse = iamController.login(loginRequest).getBody();

        assertNotNull(loginResponse, "Login response should not be null");
        assertFalse(loginResponse.success(), "Login should fail with invalid proof");
        assertEquals("Invalid proof of work", loginResponse.message());
        assertNull(loginResponse.token(), "No token should be provided");
    }

    @Test
    void testLoginWithInvalidChallengeFormat() {
        LoginRequest loginRequest = new LoginRequest(
            "demo",
            "password123",
            "invalid.jwt.token",  // Invalid JWT format
            12345
        );

        var loginResponse = iamController.login(loginRequest).getBody();

        assertNotNull(loginResponse, "Login response should not be null");
        assertFalse(loginResponse.success(), "Login should fail with invalid challenge");
        assertEquals("Invalid proof of work", loginResponse.message());
        assertNull(loginResponse.token(), "No token should be provided");
    }

    /**
     * Helper method to find a valid nonce for testing
     */
    private long findValidNonce(String data, int difficulty) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        for (long nonce = 0; nonce < 1_000_000; nonce++) {
            String input = data + nonce;
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            String hexHash = bytesToHex(hash);

            if (meetsDigitalDifficulty(hexHash, difficulty)) {
                return nonce;
            }
        }

        throw new RuntimeException("Could not find valid nonce");
    }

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

    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }
}
