package id.mfarhan.project_uas.util;

import java.text.NumberFormat;
import java.util.Locale;
import android.util.Log;

public class CurrencyUtils {

    private static final Locale LOCALE_ID = new Locale("id", "ID");
    private static final NumberFormat FORMAT = NumberFormat.getCurrencyInstance(LOCALE_ID);

    private CurrencyUtils() {}

    public static String format(long amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(LOCALE_ID);
        format.setMaximumFractionDigits(0);
        String finalResult = format.format(amount);
        Log.d("CurrencyUtils", "format(" + amount + ") -> '" + finalResult + "'");
        return finalResult;
    }

    public static String formatSigned(long amount, boolean isIncome) {
        String prefix = isIncome ? "+" : "-";
        return prefix + format(amount);
    }

    public static long parseNominal(String text) {
        if (text == null || text.isEmpty()) return 0;
        text = text.toLowerCase().trim();
        Log.d("CurrencyUtils", "parseNominal() input: '" + text + "'");

        try {
            String digitsOnly = text.replaceAll("[^0-9]", "");
            if (!digitsOnly.isEmpty()) {
                long base = Long.parseLong(digitsOnly);
                Log.d("CurrencyUtils", "parseNominal() digitsOnly: '" + digitsOnly + "', base: " + base);
                
                if (text.contains("juta")) base *= 1_000_000;
                else if (text.contains("ratus ribu")) base *= 100_000;
                else if (text.contains("puluh ribu")) base *= 10_000;
                else if (text.contains("ribu") || text.contains("rb") || text.contains("k")) base *= 1_000;
                Log.d("CurrencyUtils", "parseNominal() final parsed from digits: " + base);
                return base;
            }
        } catch (NumberFormatException e) {
            Log.e("CurrencyUtils", "parseNominal() failed parsing digits", e);
        }

        return parseIndonesianNumber(text);
    }

    private static long parseIndonesianNumber(String text) {
        text = text.trim();
        if (text.isEmpty()) return 0;
        
        text = text.replace("seratus", "satu ratus");
        text = text.replace("seribu", "satu ribu");
        text = text.replace("sejuta", "satu juta");
        
        long result = 0;

        String[] satuan = {"", "satu", "dua", "tiga", "empat", "lima",
                           "enam", "tujuh", "delapan", "sembilan", "sepuluh",
                           "sebelas", "dua belas", "tiga belas", "empat belas",
                           "lima belas", "enam belas", "tujuh belas", "delapan belas",
                           "sembilan belas"};

        String[] puluhan = {"", "sepuluh", "dua puluh", "tiga puluh", "empat puluh",
                            "lima puluh", "enam puluh", "tujuh puluh", "delapan puluh",
                            "sembilan puluh"};

        if (text.contains("juta")) {
            String[] parts = text.split("juta");
            result += parseIndonesianNumber(parts[0].trim()) * 1_000_000;
            if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                result += parseIndonesianNumber(parts[1].trim());
            }
            return result;
        }

        if (text.contains("ratus")) {
            String[] parts = text.split("ratus");
            long ratusVal = parts[0].trim().isEmpty() ? 1 : parseIndonesianNumber(parts[0].trim());
            result += ratusVal * 100;
            if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                result += parseIndonesianNumber(parts[1].trim());
            }
            return result;
        }

        if (text.contains("ribu")) {
            String[] parts = text.split("ribu");
            long ribuVal = parts[0].trim().isEmpty() ? 1 : parseIndonesianNumber(parts[0].trim());
            result += ribuVal * 1_000;
            if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                result += parseIndonesianNumber(parts[1].trim());
            }
            return result;
        }

        for (int i = 11; i <= 19; i++) {
            if (text.equals(satuan[i])) return i;
        }

        for (int p = 2; p <= 9; p++) {
            if (text.startsWith(puluhan[p])) {
                String sisa = text.replace(puluhan[p], "").trim();
                long satuanVal = 0;
                for (int s = 1; s <= 9; s++) {
                    if (sisa.equals(satuan[s])) { satuanVal = s; break; }
                }
                return p * 10L + satuanVal;
            }
        }

        for (int i = 1; i <= 19; i++) {
            if (text.equals(satuan[i])) return i;
        }

        return 0;
    }
}
