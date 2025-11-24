package org.ybarlas.pow.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.ybarlas.pow.model.Challenge;
import org.ybarlas.pow.model.ChallengeResponse;
import org.ybarlas.pow.model.LoginRequest;
import org.ybarlas.pow.model.LoginResponse;
import org.ybarlas.pow.service.ProofOfWorkService;

import java.util.UUID;

@RestController
@RequestMapping("/api/iam")
public class IamController {

    private final ProofOfWorkService proofOfWorkService;

    public IamController(ProofOfWorkService proofOfWorkService) {
        this.proofOfWorkService = proofOfWorkService;
    }

    @GetMapping("/challenge")
    public ResponseEntity<ChallengeResponse> getChallenge() {
        Challenge challenge = proofOfWorkService.generateChallenge();
        
        ChallengeResponse response = new ChallengeResponse(
                challenge.jwt(),
                challenge.data(),
                challenge.difficulty()
        );
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {

        boolean proofVerified = proofOfWorkService.verifyProof(request.challenge(), request.nonce());

        if (!proofVerified) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new LoginResponse(false, "Invalid proof of work", null));
        }

        boolean authenticated = performCostlyAuthentication(request.username(), request.password());
        
        if (authenticated) {
            String token = generateToken();
            return ResponseEntity.ok(new LoginResponse(true, "Login successful", token));
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new LoginResponse(false, "Invalid credentials", null));
        }
    }

    private boolean performCostlyAuthentication(String username, String password) {
        // Simulate costly operations
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // Simple user/pass: "demo"/"password123"
        return "demo".equals(username) && "password123".equals(password);
    }

    private String generateToken() {
        return "token_" + UUID.randomUUID();
    }
}
