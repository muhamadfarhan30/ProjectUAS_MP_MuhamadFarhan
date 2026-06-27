package id.mfarhan.project_uas.voice;

import android.util.Log;

public class VoiceCommandProcessor {

    private static final String TAG = "VoiceCommandProcessor";

    public enum CommandType {
        CATAT_TRANSAKSI,    
        TANYA_SALDO,        
        TANYA_PENGELUARAN,  
        TANYA_PEMASUKAN,    
        BACA_TRANSAKSI,     
        TRANSAKSI_TERAKHIR, 
        HAPUS_TERAKHIR,     
        KONFIRMASI_YA,      
        KONFIRMASI_TIDAK,   
        BANTUAN,            
        TIDAK_DIKENALI
    }

    public enum TimeRange {
        HARI_INI, MINGGU_INI, BULAN_INI, TIDAK_ADA
    }

    public static class ParseResult {
        public CommandType type;
        public TimeRange   timeRange;
        public String      rawText;

        ParseResult(CommandType type, TimeRange timeRange, String rawText) {
            this.type = type;
            this.timeRange = timeRange;
            this.rawText = rawText;
        }
    }

    private VoiceCommandProcessor() {}

    public static ParseResult parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new ParseResult(CommandType.TIDAK_DIKENALI, TimeRange.TIDAK_ADA, text);
        }

        String lower = text.toLowerCase().trim();
        Log.d(TAG, "Parsing: " + lower);

        if (matchesAny(lower, "ya", "yes", "iya", "benar", "betul", "ok", "oke")) {
            return new ParseResult(CommandType.KONFIRMASI_YA, TimeRange.TIDAK_ADA, text);
        }
        if (matchesAny(lower, "tidak", "no", "batal", "salah", "jangan")) {
            return new ParseResult(CommandType.KONFIRMASI_TIDAK, TimeRange.TIDAK_ADA, text);
        }

        if (lower.contains("catat") || lower.startsWith("pengeluaran") || lower.startsWith("pemasukan")) {
            return new ParseResult(CommandType.CATAT_TRANSAKSI, TimeRange.TIDAK_ADA, text);
        }

        if (lower.contains("hapus")) {
            return new ParseResult(CommandType.HAPUS_TERAKHIR, TimeRange.TIDAK_ADA, text);
        }

        if (lower.contains("transaksi terakhir") || lower.contains("terakhir")) {
            return new ParseResult(CommandType.TRANSAKSI_TERAKHIR, TimeRange.TIDAK_ADA, text);
        }

        if (lower.contains("bacakan") || lower.contains("baca transaksi")) {
            TimeRange range = detectTimeRange(lower);
            return new ParseResult(CommandType.BACA_TRANSAKSI, range, text);
        }

        if (lower.contains("saldo")) {
            return new ParseResult(CommandType.TANYA_SALDO, TimeRange.TIDAK_ADA, text);
        }

        if (lower.contains("pengeluaran")) {
            TimeRange range = detectTimeRange(lower);
            return new ParseResult(CommandType.TANYA_PENGELUARAN, range, text);
        }

        if (lower.contains("pemasukan")) {
            TimeRange range = detectTimeRange(lower);
            return new ParseResult(CommandType.TANYA_PEMASUKAN, range, text);
        }

        if (lower.contains("bantuan") || lower.contains("bisa") || lower.contains("help")) {
            return new ParseResult(CommandType.BANTUAN, TimeRange.TIDAK_ADA, text);
        }

        return new ParseResult(CommandType.TIDAK_DIKENALI, TimeRange.TIDAK_ADA, text);
    }

    private static TimeRange detectTimeRange(String text) {
        if (text.contains("minggu"))      return TimeRange.MINGGU_INI;
        if (text.contains("bulan"))       return TimeRange.BULAN_INI;
        if (text.contains("hari ini") || text.contains("hari")) return TimeRange.HARI_INI;
        return TimeRange.HARI_INI; 
    }

    private static boolean matchesAny(String text, String... words) {
        for (String word : words) {
            if (text.equals(word) || text.startsWith(word + " ")) return true;
        }
        return false;
    }
}
