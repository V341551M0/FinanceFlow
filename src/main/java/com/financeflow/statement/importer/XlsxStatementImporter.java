package com.financeflow.statement.importer;

import com.financeflow.statement.ParsedStatement;
import com.financeflow.statement.ParsedTransaction;
import com.financeflow.statement.StatementFormat;
import com.financeflow.statement.StatementImporter;
import com.financeflow.transaction.TransactionDirection;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Component
public class XlsxStatementImporter implements StatementImporter {

    private static final Set<String> DATE_KEYS = Set.of("date", "data", "dt", "transaction_date");
    private static final Set<String> DESC_KEYS = Set.of("description", "descricao", "descrição", "memo", "historico", "histórico");
    private static final Set<String> AMOUNT_KEYS = Set.of("amount", "valor", "value", "montante");
    private static final Set<String> BALANCE_KEYS = Set.of("balance", "saldo");

    private static final DateTimeFormatter[] DATE_FORMATS = {
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yy")
    };

    @Override
    public StatementFormat format() {
        return StatementFormat.XLSX;
    }

    @Override
    public ParsedStatement parse(InputStream in, Long accountId) throws IOException {
        List<ParsedTransaction> rows = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        BigDecimal declaredFinalBalance = null;
        DataFormatter formatter = new DataFormatter(new Locale("pt", "BR"));

        try (Workbook workbook = new XSSFWorkbook(in)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new IOException("Planilha XLSX sem abas.");
            }
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rowIt = sheet.iterator();
            if (!rowIt.hasNext()) {
                throw new IOException("Planilha XLSX vazia.");
            }

            Row headerRow = rowIt.next();
            Map<String, Integer> headerMap = new LinkedHashMap<>();
            for (Cell cell : headerRow) {
                String name = formatter.formatCellValue(cell).trim().toLowerCase(Locale.ROOT);
                if (!name.isBlank()) {
                    headerMap.put(name, cell.getColumnIndex());
                }
            }

            Integer dateIdx = findIndex(headerMap, DATE_KEYS);
            Integer descIdx = findIndex(headerMap, DESC_KEYS);
            Integer amountIdx = findIndex(headerMap, AMOUNT_KEYS);
            Integer balanceIdx = findIndex(headerMap, BALANCE_KEYS);

            if (dateIdx == null || descIdx == null || amountIdx == null) {
                throw new IOException("Cabeçalho inválido. Colunas obrigatórias: data, descrição, valor.");
            }

            while (rowIt.hasNext()) {
                Row row = rowIt.next();
                Cell dateCell = row.getCell(dateIdx);
                Cell descCell = row.getCell(descIdx);
                Cell amountCell = row.getCell(amountIdx);

                String descRaw = descCell != null ? formatter.formatCellValue(descCell).trim() : "";
                if (dateCell == null && amountCell == null && descRaw.isBlank()) {
                    continue;
                }

                try {
                    LocalDate date = readDate(dateCell, formatter);
                    BigDecimal signed = readAmount(amountCell, formatter);
                    TransactionDirection direction = signed.signum() < 0
                            ? TransactionDirection.DEBIT
                            : TransactionDirection.CREDIT;
                    BigDecimal amount = signed.abs();
                    String ext = hashExternal(accountId, date, descRaw, amount, direction);
                    rows.add(new ParsedTransaction(date, descRaw, amount, direction, ext, null));
                } catch (Exception e) {
                    rows.add(new ParsedTransaction(null, descRaw, null, null, null, e.getMessage()));
                }

                if (balanceIdx != null) {
                    Cell balCell = row.getCell(balanceIdx);
                    if (balCell != null) {
                        try {
                            declaredFinalBalance = readAmount(balCell, formatter);
                        } catch (Exception ignored) {}
                    }
                }
            }
        }

        return new ParsedStatement(format(), rows, declaredFinalBalance, warnings);
    }

    private LocalDate readDate(Cell cell, DataFormatter formatter) {
        if (cell == null) throw new IllegalArgumentException("Data vazia");
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        String raw = formatter.formatCellValue(cell).trim();
        for (DateTimeFormatter f : DATE_FORMATS) {
            try {
                return LocalDate.parse(raw, f);
            } catch (DateTimeParseException ignored) {}
        }
        throw new IllegalArgumentException("Data inválida: " + raw);
    }

    private BigDecimal readAmount(Cell cell, DataFormatter formatter) {
        if (cell == null) throw new IllegalArgumentException("Valor vazio");
        if (cell.getCellType() == CellType.NUMERIC) {
            return BigDecimal.valueOf(cell.getNumericCellValue());
        }
        String clean = formatter.formatCellValue(cell).replaceAll("[R$\\s]", "").trim();
        if (clean.isEmpty()) throw new IllegalArgumentException("Valor vazio");
        if (clean.contains(",")) {
            clean = clean.replace(".", "").replace(",", ".");
        }
        return new BigDecimal(clean);
    }

    private Integer findIndex(Map<String, Integer> headers, Set<String> keys) {
        for (Map.Entry<String, Integer> entry : headers.entrySet()) {
            if (keys.contains(entry.getKey())) return entry.getValue();
        }
        return null;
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
