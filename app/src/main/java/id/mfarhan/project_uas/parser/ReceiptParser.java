package id.mfarhan.project_uas.parser;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReceiptParser {

    private static final Pattern PATTERN_TOTAL = Pattern.compile(
            "(?i)(?:grand\\s+total|total\\s+belanja|total\\s+bayar|total\\s+pembayaran|total|jumlah)[\\s:=]*(?:rp\\.?\\s*)?(\\d[\\d.,]*)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PATTERN_DATE = Pattern.compile(
            "(\\d{2})[/\\-](\\d{2})[/\\-](\\d{2,4})" +
            "|(\\d{4})[/\\-](\\d{2})[/\\-](\\d{2})"
    );

    private static final Pattern PATTERN_STORE = Pattern.compile(
            "^([A-Z][A-Z\\s&.'-]{2,30})$",
            Pattern.MULTILINE
    );

    private ReceiptParser() {}

    public static long parseTotal(String ocrText) {
        if (ocrText == null) return 0;

        Matcher matcher = PATTERN_TOTAL.matcher(ocrText);
        long bestTotal = 0;

        while (matcher.find()) {
            String numStr = matcher.group(1);
            if (numStr == null) continue;
            numStr = numStr.replaceAll("[.,]", "");
            try {
                long val = Long.parseLong(numStr);
                if (val > bestTotal) bestTotal = val;
            } catch (NumberFormatException ignored) {}
        }

        if (bestTotal == 0) {
            Pattern anyRp = Pattern.compile("(?i)rp\\.?\\s*(\\d[\\d.,]*)");
            Matcher rpMatcher = anyRp.matcher(ocrText);
            while (rpMatcher.find()) {
                String numStr = rpMatcher.group(1).replaceAll("[.,]", "");
                try {
                    long val = Long.parseLong(numStr);
                    if (val > bestTotal) bestTotal = val;
                } catch (NumberFormatException ignored) {}
            }
        }

        return bestTotal;
    }

    public static String parseStoreName(String ocrText) {
        if (ocrText == null) return "";

        Matcher matcher = PATTERN_STORE.matcher(ocrText.trim());
        if (matcher.find()) {
            return matcher.group(1).trim();
        }

        String[] lines = ocrText.split("\\n");
        for (String line : lines) {
            line = line.trim();
            if (!line.isEmpty() && line.length() >= 3) {
                return line;
            }
        }
        return "";
    }

    public static String parseDate(String ocrText) {
        if (ocrText == null) return "";

        Matcher matcher = PATTERN_DATE.matcher(ocrText);
        if (matcher.find()) {
            
            if (matcher.group(1) != null) {
                String day   = matcher.group(1);
                String month = matcher.group(2);
                String year  = matcher.group(3);
                if (year.length() == 2) year = "20" + year;
                return year + "-" + month + "-" + day;
            }
            
            if (matcher.group(4) != null) {
                return matcher.group(4) + "-" + matcher.group(5) + "-" + matcher.group(6);
            }
        }
        return "";
    }

    public static String buildDescription(String storeName) {
        if (storeName != null && !storeName.isEmpty()) {
            return "Belanja di " + storeName;
        }
        return "Struk belanja";
    }
}
