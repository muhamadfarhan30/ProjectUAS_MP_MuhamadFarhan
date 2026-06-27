package id.mfarhan.project_uas.service;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import id.mfarhan.project_uas.ai.AiApiHelper;
import id.mfarhan.project_uas.model.Transaction;

public class AiService {

    private static final String TAG = "AiService";

    private static final String[] VALID_CATEGORIES = {
            Transaction.KATEGORI_MAKANAN,
            Transaction.KATEGORI_TRANSPORTASI,
            Transaction.KATEGORI_BELANJA,
            Transaction.KATEGORI_TAGIHAN,
            Transaction.KATEGORI_KESEHATAN,
            Transaction.KATEGORI_PENDIDIKAN,
            Transaction.KATEGORI_HIBURAN,
            Transaction.KATEGORI_LAINNYA
    };

    private static final String PROMPT_TEMPLATE =
            "Anda adalah AI pencatat keuangan.\n\n"
            + "Kategori yang diperbolehkan:\n"
            + "- Makanan\n"
            + "- Transportasi\n"
            + "- Belanja\n"
            + "- Tagihan\n"
            + "- Kesehatan\n"
            + "- Pendidikan\n"
            + "- Hiburan\n"
            + "- Lainnya\n\n"
            + "Berdasarkan deskripsi transaksi berikut, tentukan kategori yang paling sesuai.\n\n"
            + "Deskripsi: \"%s\"\n\n"
            + "Jawab HANYA dengan JSON sederhana tanpa markdown (```) atau penjelasan tambahan apapun:\n"
            + "{\"kategori\": \"...\"}";

    private static final String OCR_CORRECTION_PROMPT_TEMPLATE =
            "Anda adalah AI pencatat keuangan. Teks OCR struk belanja di bawah ini mungkin memiliki kesalahan pembacaan angka pada bagian Total (misalnya '50.000' terbaca '50' atau '58').\n"
            + "Berdasarkan angka-angka lain (seperti subtotal, pajak, atau item barang), tentukan nominal total belanja yang paling logis dan benar.\n\n"
            + "Teks OCR:\n\"%s\"\n\n"
            + "Jawab HANYA dengan JSON sederhana tanpa markdown (```) atau penjelasan tambahan apapun:\n"
            + "{\"total\": 50000}";

    public interface CategoryCallback {
        void onResult(String category);
    }

    public interface OcrCorrectionCallback {
        void onResult(long correctedTotal);
    }

    private final AiApiHelper apiHelper;
    private final Handler mainHandler;

    public AiService() {
        this.apiHelper = new AiApiHelper();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void getCategory(String description, CategoryCallback callback) {
        if (description == null || description.isEmpty()) {
            postResult(callback, Transaction.KATEGORI_LAINNYA);
            return;
        }

        String prompt = String.format(PROMPT_TEMPLATE, description);

        apiHelper.generateContent(prompt, new AiApiHelper.OnResponseListener() {
            @Override
            public void onSuccess(String responseBody) {
                String category = parseCategory(responseBody);
                Log.d(TAG, "AI kategori untuk '" + description + "': " + category);
                postResult(callback, category);
            }

            @Override
            public void onFailure(String errorMessage) {
                
                String fallback = guessLocalCategory(description);
                Log.w(TAG, "AI gagal (" + errorMessage + "), fallback: " + fallback);
                postResult(callback, fallback);
            }
        });
    }

    public void correctOcrTotal(String ocrText, OcrCorrectionCallback callback) {
        if (ocrText == null || ocrText.isEmpty()) {
            postCorrectionResult(callback, -1);
            return;
        }

        String prompt = String.format(OCR_CORRECTION_PROMPT_TEMPLATE, ocrText);

        apiHelper.generateContent(prompt, new AiApiHelper.OnResponseListener() {
            @Override
            public void onSuccess(String responseBody) {
                long total = parseOcrCorrection(responseBody);
                Log.d(TAG, "AI koreksi OCR total: " + total);
                postCorrectionResult(callback, total);
            }

            @Override
            public void onFailure(String errorMessage) {
                Log.w(TAG, "AI koreksi OCR gagal (" + errorMessage + ")");
                postCorrectionResult(callback, -1);
            }
        });
    }

    private String parseCategory(String responseBody) {
        Log.d(TAG, "Raw responseBody: " + responseBody);
        String text = extractTextFromGeminiResponse(responseBody);
        if (text == null) return Transaction.KATEGORI_LAINNYA;

        try {
            JSONObject result = new JSONObject(text);
            if (result.has("kategori") && !result.isNull("kategori")) {
                String kategori = result.getString("kategori");

                for (String valid : VALID_CATEGORIES) {
                    if (valid.equalsIgnoreCase(kategori)) return valid;
                }
            } else {
                 Log.w(TAG, "Tidak ada key 'kategori' dalam text JSON");
            }
        } catch (Exception e) {
            Log.e(TAG, "Gagal parse kategori dari respons AI: " + e.getMessage());
        }
        return Transaction.KATEGORI_LAINNYA;
    }

    private long parseOcrCorrection(String responseBody) {
        String text = extractTextFromGeminiResponse(responseBody);
        if (text == null) return -1;
        try {
            JSONObject result = new JSONObject(text);
            if (result.has("total") && !result.isNull("total")) {
                return result.getLong("total");
            }
        } catch (Exception e) {
            Log.e(TAG, "Gagal parse koreksi OCR AI: " + e.getMessage());
        }
        return -1;
    }

    private String extractTextFromGeminiResponse(String responseBody) {
        if (responseBody == null || responseBody.trim().isEmpty()) return null;

        try {
            JSONObject root = new JSONObject(responseBody);
            
            if (!root.has("candidates") || root.isNull("candidates")) return null;
            org.json.JSONArray candidates = root.getJSONArray("candidates");
            if (candidates.length() == 0) return null;
            
            JSONObject firstCandidate = candidates.getJSONObject(0);
            
            if (firstCandidate.has("finishReason") && !firstCandidate.isNull("finishReason")) {
                if ("MAX_TOKENS".equals(firstCandidate.getString("finishReason"))) {
                    return null;
                }
            }

            if (!firstCandidate.has("content") || firstCandidate.isNull("content")) return null;
            JSONObject content = firstCandidate.getJSONObject("content");
            
            if (!content.has("parts") || content.isNull("parts")) return null;
            org.json.JSONArray parts = content.getJSONArray("parts");
            if (parts.length() == 0) return null;
            
            JSONObject firstPart = parts.getJSONObject(0);
            if (!firstPart.has("text") || firstPart.isNull("text")) return null;
            
            String text = firstPart.getString("text").trim();
            text = text.replaceAll("```json", "").replaceAll("```", "").trim();
            return text;
        } catch (Exception e) {
            Log.e(TAG, "Gagal extract text dari Gemini: " + e.getMessage());
            return null;
        }
    }

    private String guessLocalCategory(String desc) {
        if (desc == null) return Transaction.KATEGORI_LAINNYA;
        String lower = desc.toLowerCase();

        if (containsAny(lower, "makan", "nasi", "minum", "kopi", "bakso",
                        "mie", "sate", "ayam", "restoran", "cafe", "warung",
                        "snack", "jajan", "pizza", "burger")) {
            return Transaction.KATEGORI_MAKANAN;
        }
        if (containsAny(lower, "ojek", "gojek", "grab", "bensin", "bbm",
                        "parkir", "tol", "bus", "kereta", "taxi", "angkot",
                        "motor", "mobil", "transportasi")) {
            return Transaction.KATEGORI_TRANSPORTASI;
        }
        if (containsAny(lower, "belanja", "beli", "supermarket", "indomaret",
                        "alfamart", "toko", "mall", "online", "shopee", "tokopedia")) {
            return Transaction.KATEGORI_BELANJA;
        }
        if (containsAny(lower, "listrik", "air", "tagihan", "pln", "pdam",
                        "internet", "wifi", "pulsa", "telepon", "tv", "bpjs")) {
            return Transaction.KATEGORI_TAGIHAN;
        }
        if (containsAny(lower, "obat", "dokter", "rumah sakit", "apotek",
                        "klinik", "kesehatan", "vitamin", "rs")) {
            return Transaction.KATEGORI_KESEHATAN;
        }
        if (containsAny(lower, "buku", "sekolah", "kuliah", "kursus", "les",
                        "pendidikan", "seminar", "spp", "ukt", "kampus")) {
            return Transaction.KATEGORI_PENDIDIKAN;
        }
        if (containsAny(lower, "bioskop", "film", "game", "konser", "hiburan",
                        "netflix", "spotify", "tiket", "main", "liburan")) {
            return Transaction.KATEGORI_HIBURAN;
        }
        return Transaction.KATEGORI_LAINNYA;
    }

    private boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private void postResult(CategoryCallback callback, String category) {
        mainHandler.post(() -> callback.onResult(category));
    }

    private void postCorrectionResult(OcrCorrectionCallback callback, long total) {
        mainHandler.post(() -> callback.onResult(total));
    }
}
