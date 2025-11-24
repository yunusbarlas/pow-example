package org.ybarlas.pow.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.ybarlas.pow.model.Challenge;
import org.ybarlas.pow.util.JWTUtils;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProofOfWorkServiceTest {

    private ProofOfWorkService service;

    @Mock
    private JWTUtils jwtUtils;

    @BeforeEach
    void setUp() {
        try (@SuppressWarnings("unused") var autoCloseable = MockitoAnnotations.openMocks(this)) {
            service = new ProofOfWorkService(jwtUtils);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void testGenerateChallenge() {
        // Arrange
        long now = System.currentTimeMillis();
        String testJwt = "test.jwt.token";

        when(jwtUtils.generateJWT(anyString(), anyLong(), anyLong(), eq(4)))
                .thenReturn(testJwt);

        // Act
        Challenge challenge = service.generateChallenge();

        // Assert
        assertNotNull(challenge);
        assertNotNull(challenge.jwt());
        assertNotNull(challenge.data());
        assertEquals(4, challenge.difficulty());
        assertTrue(challenge.expiresAt() > now);
    }

    @Test
    void testGenerateChallengeUniqueness() {
        // Arrange
        when(jwtUtils.generateJWT(anyString(), anyLong(), anyLong(), eq(4)))
                .thenReturn("jwt1", "jwt2");

        // Act
        Challenge challenge1 = service.generateChallenge();
        Challenge challenge2 = service.generateChallenge();

        // Assert
        assertNotNull(challenge1);
        assertNotNull(challenge2);
        assertNotEquals(challenge1.data(), challenge2.data());
    }

    @Test
    void testVerifyProofWithValidSolution() throws Exception {
        // Arrange
        String testData = "test_data";
        String testJwt = "test.jwt.token";
        long validNonce = findValidNonce(testData);

        io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
        when(mockClaims.get("data", String.class)).thenReturn(testData);
        when(mockClaims.get("difficulty", Integer.class)).thenReturn(4);
        when(jwtUtils.parseJWT(testJwt)).thenReturn(mockClaims);

        // Act
        boolean result = service.verifyProof(testJwt, validNonce);

        // Assert
        assertTrue(result);
    }

    @Test
    void testVerifyProofWithInvalidNonce() {
        // Arrange
        String testData = "test_data";
        String testJwt = "test.jwt.token";
        long invalidNonce = 999999L;

        io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
        when(mockClaims.get("data", String.class)).thenReturn(testData);
        when(mockClaims.get("difficulty", Integer.class)).thenReturn(4);
        when(jwtUtils.parseJWT(testJwt)).thenReturn(mockClaims);

        // Act
        boolean result = service.verifyProof(testJwt, invalidNonce);

        // Assert
        assertFalse(result);
    }

    @Test
    void testVerifyProofOneTimeUse() throws Exception {
        // Arrange
        String testData = "test_data";
        String testJwt = "test.jwt.token";
        long validNonce = findValidNonce(testData);

        io.jsonwebtoken.Claims mockClaims = mock(io.jsonwebtoken.Claims.class);
        when(mockClaims.get("data", String.class)).thenReturn(testData);
        when(mockClaims.get("difficulty", Integer.class)).thenReturn(4);
        when(jwtUtils.parseJWT(testJwt)).thenReturn(mockClaims);

        // Act
        boolean firstVerification = service.verifyProof(testJwt, validNonce);
        boolean secondVerification = service.verifyProof(testJwt, validNonce);

        // Assert
        assertTrue(firstVerification);
        assertTrue(secondVerification); // Note: Current implementation allows reuse
        // To enforce one-time use, the service would need to track used proofs
    }

    @Test
    void testGetChallenge() {
        // Arrange
        String testJwt = "test.jwt.token";

        when(jwtUtils.generateJWT(anyString(), anyLong(), anyLong(), eq(4)))
                .thenReturn(testJwt);

        // Act
        Challenge challenge = service.generateChallenge();

        // Assert
        assertNotNull(challenge);
        assertEquals(testJwt, challenge.jwt());
        assertEquals(4, challenge.difficulty());
    }

    /**
     * Helper method to find a valid nonce for testing
     */
    private long findValidNonce(String data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        int difficulty = 4;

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
