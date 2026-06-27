package id.mfarhan.project_uas.ai;

import android.util.Log;

import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AiApiHelper {

    private static final String TAG = "AiApiHelper";

    private static final String API_KEY = "APISAYA";
    private static final String BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent";

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client;

    public interface OnResponseListener {
        void onSuccess(String responseBody);
        void onFailure(String errorMessage);
    }

    public AiApiHelper() {
        client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();
    }

    public void generateContent(String prompt, OnResponseListener listener) {
        
        if (API_KEY.equals("YOUR_GEMINI_API_KEY")) {
            Log.w(TAG, "API key belum diset. Menggunakan fallback kategori.");
            listener.onFailure("API_KEY_NOT_SET");
            return;
        }

        String json = buildRequestBody(prompt);
        RequestBody body = RequestBody.create(json, JSON);

        Request request = new Request.Builder()
                .url(BASE_URL)
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("x-goog-api-key", API_KEY)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@androidx.annotation.NonNull Call call,
                                  @androidx.annotation.NonNull IOException e) {
                Log.e(TAG, "Request gagal: " + e.getMessage());
                listener.onFailure(e.getMessage());
            }

            @Override
            public void onResponse(@androidx.annotation.NonNull Call call,
                                   @androidx.annotation.NonNull Response response) throws IOException {
                String responseBody = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    Log.e(TAG, "HTTP Error " + response.code() + ": " + responseBody);
                    listener.onFailure("HTTP Error: " + response.code());
                    return;
                }
                listener.onSuccess(responseBody);
            }
        });
    }

    private String buildRequestBody(String prompt) {
        return "{"
                + "\"contents\": [{"
                + "\"parts\": [{"
                + "\"text\": \"" + escapeJson(prompt) + "\""
                + "}]"
                + "}],"
                + "\"generationConfig\": {"
                + "\"temperature\": 0.1,"
                + "\"maxOutputTokens\": 256"
                + "}"
                + "}";
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r");
    }
}
