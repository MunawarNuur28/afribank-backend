package com.afribank.transfer;

import com.afribank.model.*;
import com.afribank.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api")
public class TransferController {

    @Autowired private TransactionRepository transactionRepo;
    @Autowired private AccountRepository accountRepo;
    @Autowired private HandleRepository handleRepo;

    @PostMapping("/transfer")
    public ResponseEntity<?> transfer(
            @RequestHeader("Idempotency-Key") String idempotencyKeyStr,
            @RequestBody TransferRequest req) {

        UUID idempotencyKey = UUID.fromString(idempotencyKeyStr);
        UUID senderBuid = UUID.fromString(req.senderBuid());

        if (transactionRepo.existsByIdempotencyKey(idempotencyKey)) {
            return ResponseEntity.ok(Map.of(
                "status", "ALREADY_PROCESSED",
                "idempotencyKey", idempotencyKey.toString()
            ));
        }

        Optional<Account> senderAccount = accountRepo.findByBuidAndCurrency(
            senderBuid, req.fromCurrency()
        );
        if (senderAccount.isEmpty() || senderAccount.get().getBalance().compareTo(req.amount()) < 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Insufficient balance"));
        }

        Optional<Handle> recipientHandle = handleRepo.findByHandle(req.recipientHandle());
        if (recipientHandle.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Recipient not found"));
        }

        UUID recipientBuid = recipientHandle.get().getBuid();

        Account sender = senderAccount.get();
        sender.setBalance(sender.getBalance().subtract(req.amount()));
        accountRepo.save(sender);

        Account recipientAcc = accountRepo
            .findByBuidAndCurrency(recipientBuid, req.toCurrency())
            .orElseGet(() -> {
                Account a = new Account();
                a.setBuid(recipientBuid);
                a.setCurrency(req.toCurrency());
                a.setBalance(BigDecimal.ZERO);
                return a;
            });
        recipientAcc.setBalance(recipientAcc.getBalance().add(req.amount()));
        accountRepo.save(recipientAcc);

        Transaction tx = new Transaction();
        tx.setIdempotencyKey(idempotencyKey);
        tx.setSenderBuid(senderBuid);
        tx.setRecipientHandle(req.recipientHandle());
        tx.setAmount(req.amount());
        tx.setFromCurrency(req.fromCurrency());
        tx.setToCurrency(req.toCurrency());
        tx.setStatus("SETTLED");
        tx.setSettledAt(LocalDateTime.now());
        transactionRepo.save(tx);

        return ResponseEntity.ok(Map.of(
            "status", "SETTLED",
            "idempotencyKey", idempotencyKey.toString(),
            "settledAt", tx.getSettledAt().toString()
        ));
    }

    @GetMapping("/transactions")
    public ResponseEntity<?> getTransactions(@RequestParam String buid) {
        UUID senderBuid = UUID.fromString(buid);
        List<Transaction> transactions = transactionRepo.findBySenderBuidOrderByCreatedAtDesc(senderBuid);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/balance")
    public ResponseEntity<?> getBalance(@RequestParam String buid) {
        UUID senderBuid = UUID.fromString(buid);
        List<Account> accounts = accountRepo.findByBuid(senderBuid);
        return ResponseEntity.ok(accounts);
    }

    @PostMapping("/sync")
    public ResponseEntity<?> sync(
            @RequestParam String buid,
            @RequestBody List<TransferRequest> requests) {

        UUID senderBuid = UUID.fromString(buid);
        List<Map<String, String>> results = new ArrayList<>();

        for (TransferRequest req : requests) {
            UUID idempotencyKey = UUID.fromString(req.idempotencyKey());
            if (transactionRepo.existsByIdempotencyKey(idempotencyKey)) {
                results.add(Map.of("idempotencyKey", req.idempotencyKey(), "status", "ALREADY_SETTLED"));
                continue;
            }
            results.add(Map.of("idempotencyKey", req.idempotencyKey(), "status", "SETTLED"));
        }

        return ResponseEntity.ok(Map.of("results", results));
    }

    public record TransferRequest(
        String senderBuid,
        String recipientHandle,
        BigDecimal amount,
        String fromCurrency,
        String toCurrency,
        String idempotencyKey
    ) {}
}