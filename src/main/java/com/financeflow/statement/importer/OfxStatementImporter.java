package com.financeflow.statement.importer;

import com.financeflow.statement.ParsedStatement;
import com.financeflow.statement.ParsedTransaction;
import com.financeflow.statement.StatementFormat;
import com.financeflow.statement.StatementImporter;
import com.financeflow.transaction.TransactionDirection;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class OfxStatementImporter implements StatementImporter {

    private static final Pattern STMTTRN_BLOCK = Pattern.compile("<STMTTRN>(.*?)(?=</STMTTRN>|<STMTTRN>|</BANKTRANLIST>)", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern LEDGER_BAL = Pattern.compile("<LEDGERBAL>.*?<BALAMT>\\s*([-+]?[0-9.,]+)", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final DateTimeFormatter OFX_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    public StatementFormat format() {
        return StatementFormat.OFX;
    }

    @Override
    public ParsedStatement parse(InputStream in, Long accountId) throws IOException {
        String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        if (content.isBlank()) {
            throw new IOException("Arquivo OFX vazio.");
        }

        List<ParsedTransaction> rows = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        Matcher matcher = STMTTRN_BLOCK.matcher(content);
        while (matcher.find()) {
            String block = matcher.group(1);
            try {
                String dtPosted = extractTag(block, "DTPOSTED");
                String trnAmt = extractTag(block, "TRNAMT");
                String fitId = extractTag(block, "FITID");
                String memo = extractTag(block, "MEMO");
                String name = extractTag(block, "NAME");

                String description = firstNonBlank(memo, name, "Lançamento OFX");
                LocalDate date = parseOfxDate(dtPosted);
                BigDecimal signed = parseAmount(trnAmt);
                TransactionDirection direction = signed.signum() < 0
                        ? TransactionDirection.DEBIT
                        : TransactionDirection.CREDIT;
                BigDecimal amount = signed.abs();
                String externalId = (fitId != null && !fitId.isBlank())
                        ? "OFX:" + fitId.trim()
                        : hashExternal(accountId, date, description, amount, direction);

                rows.add(new ParsedTransaction(date, description.trim(), amount, direction, externalId, null));
            } catch (Exception e) {
                rows.add(new ParsedTransaction(null, "Registro OFX inválido", null, null, null, e.getMessage()));
            }
        }

        if (rows.isEmpty()) {
            warnings.add("Nenhuma transação <STMTTRN> encontrada no arquivo OFX.");
        }

        BigDecimal declaredBalance = null;
        Matcher balMatcher = LEDGER_BAL.matcher(content);
        if (balMatcher.find()) {
            try {
                declaredBalance = parseAmount(balMatcher.group(1));
            } catch (Exception ignored) {
                warnings.add("Saldo final <LEDGERBAL> presente, mas em formato não reconhecido.");
            }
        }

        return new ParsedStatement(format(), rows, declaredBalance, warnings);
    }

    private String extractTag(String block, String tag) {
        Pattern p = Pattern.compile("<" + tag + ">\\s*([^<\\r\\n]+)", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(block);
        return m.find() ? m.group(1).trim() : null;
    }

    private LocalDate parseOfxDate(String raw) {
        if (raw == null || raw.length() < 8) {
            throw new IllegalArgumentException("Data OFX inválida: " + raw);
        }
        return LocalDate.parse(raw.substring(0, 8), OFX_DATE);
    }

    private BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Valor OFX vazio");
        }
        String clean = raw.trim().replace(" ", "");
        if (clean.contains(",") && clean.contains(".")) {
            clean = clean.replace(".", "").replace(",", ".");
        } else if (clean.contains(",")) {
            clean = clean.replace(",", ".");
        }
        return new BigDecimal(clean);
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return "Lançamento OFX";
    }

    private String hashExternal(Long accountId, LocalDate date, String desc, BigDecimal amt, TransactionDirection dir) {
        try {
            String raw = accountId + "|" + date + "|" + desc.trim().toLowerCase(Locale.ROOT)
                    + "|" + amt.toPlainString() + "|" + dir;
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.substring(0, 32);
        } catch (Exception e) {
            return null;
        }
    }
}
