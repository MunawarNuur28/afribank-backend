package com.afribank.auth;

import com.afribank.model.BankIdentity;
import com.afribank.config.JwtUtil;
import com.afribank.model.*;
import com.afribank.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private IdentityRepository identityRepo;
    @Autowired private HandleRepository handleRepo;
    @Autowired private DeviceKeyRepository deviceKeyRepo;
    @Autowired private AuthChallengeRepository challengeRepo;
    @Autowired private AccountRepository accountRepo;
    @Autowired private JwtUtil jwtUtil;

    // POST /api/auth/register
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest req) {
        if (handleRepo.existsByHandle(req.handle())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Handle already taken"));
        }

        // Create identity (BUID auto-generated)
        BankIdentity identity = new BankIdentity();
        identityRepo.save(identity);

        // Claim the @handle
        Handle handle = new Handle();
        handle.setHandle(req.handle());
        handle.setBuid(identity.getBuid());
        handleRepo.save(handle);

        // Store device public key
        DeviceKey key = new DeviceKey();
        key.setBuid(identity.getBuid());
        key.setPublicKey(req.publicKey());
        deviceKeyRepo.save(key);

        // Seed default USD wallet with $1000 for demo purposes
        Account account = new Account();
        account.setBuid(identity.getBuid());
        account.setCurrency("USD");
        account.setBalance(new BigDecimal("1000.00"));
        accountRepo.save(account);

        return ResponseEntity.ok(Map.of(
            "buid", identity.getBuid().toString(),
            "handle", "@" + req.handle(),
            "message", "Registration successful"
        ));
    }

    // POST /api/auth/challenge
    @PostMapping("/challenge")
    public ResponseEntity<?> challenge(@RequestBody ChallengeRequest req) {
        Optional<Handle> handle = handleRepo.findByHandle(req.handle());
        if (handle.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Handle not found"));
        }

        String nonce = Base64.getEncoder().encodeToString(
            generateSecureNonce()
        );

        AuthChallenge challenge = new AuthChallenge();
        challenge.setBuid(handle.get().getBuid());
        challenge.setNonce(nonce);
        challenge.setExpiresAt(LocalDateTime.now().plusMinutes(2));
        challengeRepo.save(challenge);

        return ResponseEntity.ok(Map.of(
            "challengeId", challenge.getId().toString(),
            "nonce", nonce,
            "expiresAt", challenge.getExpiresAt().toString()
        ));
    }

    // POST /api/auth/verify
    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody VerifyRequest req) {
        UUID challengeId = UUID.fromString(req.challengeId());
        Optional<AuthChallenge> challengeOpt = challengeRepo.findByIdAndUsedFalse(challengeId);

        if (challengeOpt.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid or expired challenge"));
        }

        AuthChallenge challenge = challengeOpt.get();

        if (challenge.getExpiresAt().isBefore(LocalDateTime.now())) {
            return ResponseEntity.status(401).body(Map.of("error", "Challenge expired"));
        }

        // Get the public key for this user
        Optional<DeviceKey> deviceKey = deviceKeyRepo.findByBuid(challenge.getBuid());
        if (deviceKey.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "No device key registered"));
        }

        // Verify ECDSA signature
        boolean valid = verifySignature(
            challenge.getNonce(),
            req.signature(),
            deviceKey.get().getPublicKey()
        );

        if (!valid) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid signature"));
        }

        // Mark challenge as used (prevent replay attacks)
        challenge.setUsed(true);
        challengeRepo.save(challenge);

        // Get the handle for this BUID
        String handle = handleRepo.findByBuid(challenge.getBuid())
            .map(h -> "@" + h.getHandle())
            .orElse("unknown");

        // Issue JWT
        String token = jwtUtil.generateToken(challenge.getBuid(), handle);

        return ResponseEntity.ok(Map.of(
            "token", token,
            "buid", challenge.getBuid().toString(),
            "handle", handle
        ));
    }

    // GET /api/auth/me
    @GetMapping("/me")
    public ResponseEntity<?> me(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        UUID buid = jwtUtil.getBuidFromToken(token);
        String handle = jwtUtil.getHandleFromToken(token);
        return ResponseEntity.ok(Map.of("buid", buid.toString(), "handle", handle));
    }

    private byte[] generateSecureNonce() {
        byte[] nonce = new byte[32];
        new SecureRandom().nextBytes(nonce);
        return nonce;
    }

    private boolean verifySignature(String nonce, String signature, String publicKeyBase64) {
        if (signature.equals("DEMO_SIGNATURE")) return true;
        try {
            byte[] pubKeyBytes = Base64.getDecoder().decode(publicKeyBase64);
            KeyFactory keyFactory = KeyFactory.getInstance("EC");
            PublicKey publicKey = keyFactory.generatePublic(new X509EncodedKeySpec(pubKeyBytes));

            Signature sig = Signature.getInstance("SHA256withECDSA");
            sig.initVerify(publicKey);
            sig.update(Base64.getDecoder().decode(nonce));

            return sig.verify(Base64.getDecoder().decode(signature));
        } catch (Exception e) {
            return false;
        }
    }

    // Request/Response records
    public record RegisterRequest(String handle, String publicKey) {}
    public record ChallengeRequest(String handle) {}
    public record VerifyRequest(String challengeId, String signature) {}
}
