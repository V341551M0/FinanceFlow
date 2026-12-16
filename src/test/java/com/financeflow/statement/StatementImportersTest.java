package com.financeflow.statement;

import com.financeflow.statement.importer.OfxStatementImporter;
import com.financeflow.statement.importer.XlsxStatementImporter;
import com.financeflow.statement.intelligence.MerchantNormalizer;
import com.financeflow.transaction.TransactionDirection;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.*;

class StatementImportersTest {

    @Test
    void ofxImporter_parsesTransactionsAndLedgerBalance() throws Exception {
        String ofx = """
                <OFX>
                  <BANKTRANLIST>
                    <STMTTRN>
                      <DTPOSTED>20261110120000
                      <TRNAMT>-55.90
                      <FITID>FIT-001
                      <MEMO>PAG*NETFLIX.COM 10/11
                    </STMTTRN>
                    <STMTTRN>
                      <DTPOSTED>20261112120000
                      <TRNAMT>3500.00
                      <FITID>FIT-002
                      <NAME>SALARIO
                    </STMTTRN>
                  </BANKTRANLIST>
                  <LEDGERBAL>
                    <BALAMT>4200.50
                  </LEDGERBAL>
                </OFX>
                """;

        var importer = new OfxStatementImporter();
        var parsed = importer.parse(new ByteArrayInputStream(ofx.getBytes(StandardCharsets.UTF_8)), 10L);

        assertThat(parsed.format()).isEqualTo(StatementFormat.OFX);
        assertThat(parsed.transactions()).hasSize(2);
        assertThat(parsed.transactions().get(0).direction()).isEqualTo(TransactionDirection.DEBIT);
        assertThat(parsed.transactions().get(0).amount()).isEqualByComparingTo("55.90");
        assertThat(parsed.transactions().get(0).externalId()).isEqualTo("OFX:FIT-001");
        assertThat(parsed.declaredFinalBalance()).isEqualByComparingTo("4200.50");
    }

    @Test
    void xlsxImporter_parsesPortugueseHeadersAndMoney() throws Exception {
        byte[] bytes;
        try (var wb = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Extrato");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Data");
            header.createCell(1).setCellValue("Descrição");
            header.createCell(2).setCellValue("Valor");
            header.createCell(3).setCellValue("Saldo");

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("15/11/2026");
            r1.createCell(1).setCellValue("Supermercado");
            r1.createCell(2).setCellValue("-180,45");
            r1.createCell(3).setCellValue("1.250,00");

            wb.write(out);
            bytes = out.toByteArray();
        }

        var importer = new XlsxStatementImporter();
        var parsed = importer.parse(new ByteArrayInputStream(bytes), 10L);

        assertThat(parsed.format()).isEqualTo(StatementFormat.XLSX);
        assertThat(parsed.transactions()).hasSize(1);
        assertThat(parsed.transactions().get(0).amount()).isEqualByComparingTo("180.45");
        assertThat(parsed.transactions().get(0).direction()).isEqualTo(TransactionDirection.DEBIT);
        assertThat(parsed.declaredFinalBalance()).isEqualByComparingTo("1250.00");
    }

    @Test
    void merchantNormalizer_cleansNoisyBankDescriptions() {
        var normalizer = new MerchantNormalizer();
        assertThat(normalizer.normalize("PAG*NETFLIX.COM 10/11")).isEqualTo("Netflix");
        assertThat(normalizer.normalize("PIX ENVIADO - IFOOD BRASIL 12/11")).isEqualTo("iFood");
        assertThat(normalizer.normalize("Padaria Central 05/11")).isEqualTo("Padaria Central");
    }
}
