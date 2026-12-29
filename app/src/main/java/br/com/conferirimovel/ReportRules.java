package br.com.conferirimovel;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** Regras determinísticas, sem acesso à plataforma, a relógios ou à rede. */
public final class ReportRules {
    private ReportRules() {}
    private static final DateTimeFormatter DATE = DateTimeFormatter
        .ofPattern("dd/MM/uuuu", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);

    public static boolean validDate(String value) {
        if (value.isEmpty()) return true;
        if (!value.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) return false;
        try {
            return LocalDate.parse(value, DATE).getYear() > 0;
        } catch (DateTimeParseException invalid) {
            return false;
        }
    }

    public static String deadline(String value, LocalDate today) {
        if (value.isEmpty()) return "Prazo não informado";
        if (!validDate(value)) return "Confira a data";
        long days = ChronoUnit.DAYS.between(today, LocalDate.parse(value, DATE));
        if (days < 0) return "Prazo vencido";
        if (days == 0) return "Vence hoje";
        if (days == 1) return "Vence amanhã";
        return "Faltam " + days + " dias";
    }

    public static boolean acceptable(boolean disputed, String note) {
        return !disputed || note.codePoints().anyMatch(c ->
            !Character.isWhitespace(c) && !Character.isSpaceChar(c));
    }

    public static boolean include(boolean onlyDisputes, boolean disputed) {
        return !onlyDisputes || disputed;
    }

    public static String statement(String room, String name, String page,
                                   String declared, String note) {
        String header = room + " · " + name;
        if (!page.trim().isEmpty()) header += " · Página " + page.trim();
        if (!declared.trim().isEmpty()) header += "\nNo laudo consta “" + declared.trim() + "”";
        return header + "\nMinha observação — " + note.trim();
    }

    public static String sha256(InputStream source) throws IOException {
        final MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
        byte[] buffer = new byte[32768];
        int size;
        while ((size = source.read(buffer)) != -1) {
            digest.update(buffer, 0, size);
        }
        StringBuilder hex = new StringBuilder(64);
        for (byte b : digest.digest()) {
            hex.append(Character.forDigit((b >>> 4) & 15, 16));
            hex.append(Character.forDigit(b & 15, 16));
        }
        return hex.toString();
    }

    /** Quebra por largura real, mantendo parágrafos, palavras longas e caracteres compostos por dois chars. */
    public static List<String> wrap(String text, float width, Function<String, Float> measure) {
        if (!(width > 0)) throw new IllegalArgumentException("Largura inválida");
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            if (paragraph.isEmpty()) lines.add("");
            int start = 0;
            while (start < paragraph.length()) {
                int end = start, space = -1;
                while (end < paragraph.length()) {
                    int ch = paragraph.codePointAt(end);
                    int next = end + Character.charCount(ch);
                    if (end > start && measure.apply(paragraph.substring(start, next)) > width) break;
                    end = next;
                    if (Character.isWhitespace(ch)) space = end;
                }
                if (end < paragraph.length() && space > start) end = space;
                lines.add(paragraph.substring(start, end));
                start = end;
            }
        }
        return lines;
    }
}
