package br.com.conferirimovel;

import static org.junit.Assert.*;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.Test;

public class ReportRulesTest {
    @Test public void unknownDeadlineIsExplicit() {
        assertEquals("Prazo não informado", ReportRules.deadline("", LocalDate.of(2026, 1, 1)));
    }
    @Test public void invalidDatesRejected() {
        assertFalse(ReportRules.validDate("29/02/2026"));
        assertFalse(ReportRules.validDate("01/04/2026abc"));
        assertFalse(ReportRules.validDate("31/04/2026"));
        assertFalse(ReportRules.validDate("20/10/0000"));
        assertTrue(ReportRules.validDate(""));
        assertTrue(ReportRules.validDate("29/02/2028"));
    }
    @Test public void deadlineUsesCalendarDay() {
        LocalDate day = LocalDate.of(2026, 12, 28);
        assertEquals("Vence hoje", ReportRules.deadline("28/12/2026", day));
        assertEquals("Vence amanhã", ReportRules.deadline("29/12/2026", day));
        assertEquals("Faltam 4 dias", ReportRules.deadline("01/01/2027", day));
        assertEquals("Prazo vencido", ReportRules.deadline("27/12/2026", day));
    }
    @Test public void disputedItemNeedsNote() {
        assertFalse(ReportRules.acceptable(true, " \n "));
        assertTrue(ReportRules.acceptable(true, "Trinca"));
        assertTrue(ReportRules.acceptable(false, ""));
    }
    @Test public void exactSelection() {
        assertFalse(ReportRules.include(true, false));
        assertTrue(ReportRules.include(true, true));
        assertTrue(ReportRules.include(false, false));
        assertTrue(ReportRules.include(false, true));
    }
    @Test public void omittedConditionIsNotInvented() {
        String text = ReportRules.statement("Cozinha", "Janela", "", "", "Trava solta.");
        assertTrue(text.contains("Cozinha"));
        assertTrue(text.contains("Janela"));
        assertTrue(text.contains("Trava solta."));
        assertFalse(text.contains("Página"));
        assertFalse(text.contains("No laudo"));
        assertFalse(text.contains("não consta"));
    }
    @Test public void declarationAndObservationStaySeparate() {
        String text = ReportRules.statement("Quarto", "Piso", "3", "Bom", "Risco na entrada");
        assertTrue(text.contains("Página 3"));
        assertTrue(text.contains("No laudo"));
        assertTrue(text.contains("Bom"));
        assertTrue(text.contains("Risco na entrada"));
        assertFalse(text.contains("indenização"));
    }
    @Test public void officialSha256Vector() throws Exception {
        byte[] bytes = "abc".getBytes(StandardCharsets.UTF_8);
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            ReportRules.sha256(new ByteArrayInputStream(bytes)));
    }
    @Test public void largeFileAndAlteration() throws Exception {
        byte[] bytes = new byte[81001];
        String original = ReportRules.sha256(new ByteArrayInputStream(bytes));
        bytes[81000] = 42;
        assertFalse(original.equals(ReportRules.sha256(new ByteArrayInputStream(bytes))));
    }
    @Test public void wrappedTextKeepsAllCharacters() {
        String raw = "Pintura. Trinca\nUmaPalavraComprida\nAção \ud83d\udcf7";
        java.util.List<String> lines = ReportRules.wrap(raw, 5, s -> (float)s.codePointCount(0, s.length()));
        assertEquals(raw.replace("\n", ""), String.join("", lines));
        for (String line: lines) {
            assertTrue(line.codePointCount(0, line.length()) <= 5);
            if (!line.isEmpty()) assertFalse(Character.isLowSurrogate(line.charAt(0)));
        }
    }
}
