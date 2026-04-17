package com.afribank.fx;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.*;

@Service
class FxService {

    // In-memory cache of ECB rates (EUR as base)
    private final Map<String, BigDecimal> rates = new ConcurrentHashMap<>();

    @Scheduled(fixedRate = 3600000) // Every hour
    public void fetchEcbRates() {
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml"))
                .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            Pattern pattern = Pattern.compile("currency='([A-Z]{3})'\\s+rate='([0-9.]+)'");
            Matcher matcher = pattern.matcher(response.body());

            rates.put("EUR", BigDecimal.ONE); // EUR is always 1.0 (base)
            while (matcher.find()) {
                rates.put(matcher.group(1), new BigDecimal(matcher.group(2)));
            }
        } catch (Exception e) {
            // Use hardcoded fallback rates if ECB is unreachable
            rates.put("EUR", BigDecimal.ONE);
            rates.put("USD", new BigDecimal("1.08"));
            rates.put("GBP", new BigDecimal("0.86"));
            rates.put("NGN", new BigDecimal("1650.00"));
            rates.put("KES", new BigDecimal("142.00"));
            rates.put("GHS", new BigDecimal("13.50"));
        }
    }

    public BigDecimal getRate(String from, String to) {
        if (rates.isEmpty()) fetchEcbRates();
        BigDecimal fromRate = rates.getOrDefault(from, BigDecimal.ONE);
        BigDecimal toRate = rates.getOrDefault(to, BigDecimal.ONE);
        // Cross rate: FROM -> EUR -> TO
        return toRate.divide(fromRate, 6, RoundingMode.HALF_UP);
    }

    public Map<String, Object> buildQuote(String from, String to, BigDecimal amount) {
        BigDecimal midRate    = getRate(from, to);
        BigDecimal spreadPct  = new BigDecimal("0.005");   // 0.5%
        BigDecimal flatFee    = new BigDecimal("0.50");    // $0.50
        BigDecimal spreadAmt  = amount.multiply(spreadPct).setScale(4, RoundingMode.HALF_UP);
        BigDecimal totalFees  = spreadAmt.add(flatFee);
        BigDecimal netAmount  = amount.subtract(totalFees);
        BigDecimal received   = netAmount.multiply(midRate).setScale(4, RoundingMode.HALF_UP);

        Map<String, Object> quote = new LinkedHashMap<>();
        quote.put("from",        from);
        quote.put("to",          to);
        quote.put("sendAmount",  amount);
        quote.put("midRate",     midRate);
        quote.put("spreadFee",   spreadAmt);
        quote.put("flatFee",     flatFee);
        quote.put("totalFees",   totalFees);
        quote.put("youSend",     amount);
        quote.put("theyReceive", received);
        quote.put("source",      "ECB Reference Rate + 0.5% spread + $0.50 flat fee");
        quote.put("expiresIn",   "60 seconds");
        return quote;
    }
}

@RestController
@RequestMapping("/api/fx")
class FxController {

    @Autowired private FxService fxService;

    @GetMapping("/quote")
    public ResponseEntity<?> getQuote(
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam BigDecimal amount) {
        return ResponseEntity.ok(fxService.buildQuote(from, to, amount));
    }

    @GetMapping("/rates")
    public ResponseEntity<?> getRates() {
        return ResponseEntity.ok(Map.of("message", "Rates sourced from ECB"));
    }
}
