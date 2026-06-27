package id.mfarhan.project_uas.parser;

import id.mfarhan.project_uas.model.Transaction;
import id.mfarhan.project_uas.util.CurrencyUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import android.util.Log;

public class TransactionParser {

    private static final Pattern PATTERN_FULL =
            Pattern.compile(
                "(pengeluaran|pemasukan)" +        
                "\\s+" +
                "(.+?)" +                          
                "\\s+" +
                "(untuk\\s+|beli\\s+|bayar\\s+)?" + 
                "(.+)",                             
                Pattern.CASE_INSENSITIVE
            );

    private static final Pattern PATTERN_DIGIT_NOMINAL =
            Pattern.compile("(?:rp\\s*\\.?\\s*)?(\\d[\\d.,]*)\\s*(ribu|rb|juta|k)?\\b", Pattern.CASE_INSENSITIVE);

    private static final String NUMBER_WORDS = "nol|satu|dua|tiga|empat|lima|enam|tujuh|delapan|sembilan|sepuluh|sebelas|belas|puluh|ratus|ribu|juta|seratus|seribu|sejuta";
    private static final Pattern PATTERN_WORD_NOMINAL =
            Pattern.compile("\\b(?:(?:" + NUMBER_WORDS + ")\\s+)*(?:" + NUMBER_WORDS + ")\\b", Pattern.CASE_INSENSITIVE);

    private TransactionParser() {}

    public static Transaction parse(String text) {
        if (text == null || text.trim().isEmpty()) return null;

        Log.d("TransactionParser", "Raw input text: '" + text + "'");
        text = text.toLowerCase().trim();

        int catatIdx = text.indexOf("catat");
        if (catatIdx != -1) {
            text = text.substring(catatIdx + 5).trim();
        }
        Log.d("TransactionParser", "Text after isolating 'catat': '" + text + "'");

        String jenis = null;
        if (text.startsWith("pengeluaran")) {
            jenis = Transaction.JENIS_PENGELUARAN;
            text = text.replaceFirst("^pengeluaran\\s*", "").trim();
        } else if (text.startsWith("pemasukan")) {
            jenis = Transaction.JENIS_PEMASUKAN;
            text = text.replaceFirst("^pemasukan\\s*", "").trim();
        } else {
            return null; 
        }

        long nominal = 0;
        String deskripsi = text;

        Matcher digitMatcher = PATTERN_DIGIT_NOMINAL.matcher(text);
        long maxDigitNominal = 0;
        int bestDigitStart = -1;
        int bestDigitEnd = -1;

        while (digitMatcher.find()) {
            String numStr = digitMatcher.group(1).replaceAll("[.,]", "");
            try {
                long val = Long.parseLong(numStr);
                String suffix = digitMatcher.group(2);
                if (suffix != null) {
                    suffix = suffix.toLowerCase();
                    if (suffix.equals("juta")) val *= 1_000_000;
                    else if (suffix.equals("ribu") || suffix.equals("rb") || suffix.equals("k")) val *= 1_000;
                }

                if (val > maxDigitNominal) {
                    maxDigitNominal = val;
                    bestDigitStart = digitMatcher.start();
                    bestDigitEnd = digitMatcher.end();
                }
            } catch (NumberFormatException ignored) {}
        }

        if (maxDigitNominal > 0) {
            nominal = maxDigitNominal;
            Log.d("TransactionParser", "Parsed base number from digit: " + nominal);
            
            deskripsi = text.substring(0, bestDigitStart) + " " + text.substring(bestDigitEnd);
            deskripsi = deskripsi.replaceAll("\\s+", " ").trim();
            deskripsi = deskripsi.replaceFirst("^(untuk|beli|bayar)\\s+", "").trim();
            Log.d("TransactionParser", "Final nominal from digit: " + nominal + ", Sisa deskripsi: '" + deskripsi + "'");
        }

        if (nominal == 0) {
            Log.d("TransactionParser", "Nominal 0, trying word extraction...");
            String[] extracted = extractNominalFromWords(text);
            if (extracted != null) {
                Log.d("TransactionParser", "Word extracted: nominalStr='" + extracted[0] + "', deskripsiStr='" + extracted[1] + "'");
                nominal = CurrencyUtils.parseNominal(extracted[0]);
                deskripsi = extracted[1].replaceAll("\\s+", " ").trim();
                deskripsi = deskripsi.replaceFirst("^(untuk|beli|bayar)\\s+", "").trim();
                Log.d("TransactionParser", "Final nominal from words: " + nominal + ", Sisa deskripsi: '" + deskripsi + "'");
            }
        }

        Log.d("TransactionParser", "Resulting transaction -> Jenis: " + jenis + ", Nominal: " + nominal + ", Deskripsi: '" + deskripsi + "'");
        if (nominal <= 0) return null;

        if (!deskripsi.isEmpty()) {
            deskripsi = deskripsi.substring(0, 1).toUpperCase() + deskripsi.substring(1);
        }

        Transaction t = new Transaction();
        t.setJenis(jenis);
        t.setNominal(nominal);
        t.setDeskripsi(deskripsi.isEmpty() ? jenis : deskripsi);

        return t;
    }

    private static String[] extractNominalFromWords(String text) {
        Matcher m = PATTERN_WORD_NOMINAL.matcher(text);
        long maxNominal = 0;
        String bestMatchStr = null;
        int bestStart = -1;
        int bestEnd = -1;

        while (m.find()) {
            String matchStr = m.group();
            long val = CurrencyUtils.parseNominal(matchStr);
            if (val > maxNominal) {
                maxNominal = val;
                bestMatchStr = matchStr;
                bestStart = m.start();
                bestEnd = m.end();
            }
        }

        if (bestMatchStr != null && maxNominal > 0) {
            String deskripsi = text.substring(0, bestStart) + " " + text.substring(bestEnd);
            return new String[]{bestMatchStr, deskripsi};
        }

        return null;
    }
}
