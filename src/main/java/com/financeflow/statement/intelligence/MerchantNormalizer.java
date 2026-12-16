package com.financeflow.statement.intelligence;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class MerchantNormalizer {

    private static final Pattern NOISE_PREFIX = Pattern.compile("^(PAG\\*|MP\\*|PIX\\s+ENVIADO\\s+-?\\s*|PIX\\s+RECEBIDO\\s+-?\\s*|COMPRA\\s+CARTAO\\s+|DEB\\s+AUTOMATICO\\s+|PGTO\\s+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern NOISE_SUFFIX = Pattern.compile("\\s+\\d{2}/\\d{2}(\\s+.*)?$");

    private static final Map<String, String> KNOWN_MERCHANTS = Map.ofEntries(
            Map.entry("netflix", "Netflix"),
            Map.entry("spotify", "Spotify"),
            Map.entry("uber", "Uber"),
            Map.entry("ifood", "iFood"),
            Map.entry("amazon", "Amazon"),
            Map.entry("mercado pago", "Mercado Pago"),
            Map.entry("mercadolivre", "Mercado Livre"),
            Map.entry("google", "Google"),
            Map.entry("apple", "Apple"),
            Map.entry("github", "GitHub")
    );

    public String normalize(String rawDescription) {
        if (rawDescription == null || rawDescription.isBlank()) {
            return "Não identificado";
        }
        String cleaned = NOISE_PREFIX.matcher(rawDescription.trim()).replaceFirst("");
        cleaned = NOISE_SUFFIX.matcher(cleaned).replaceFirst("");
        cleaned = cleaned.replaceAll("\\s+", " ").trim();

        String lower = cleaned.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> entry : KNOWN_MERCHANTS.entrySet()) {
            if (lower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return cleaned;
    }
}
