package id.mfarhan.project_uas.ocr;

import android.graphics.Bitmap;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

public class OcrHelper {

    private static final String TAG = "OcrHelper";

    private final TextRecognizer recognizer;

    public interface OcrResultListener {
        void onSuccess(String extractedText);
        void onFailure(String errorMessage);
    }

    public OcrHelper() {
        recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    }

    public void processImage(Bitmap bitmap, OcrResultListener listener) {
        if (bitmap == null) {
            listener.onFailure("Gambar tidak valid.");
            return;
        }

        InputImage image = InputImage.fromBitmap(bitmap, 0);
        recognizer.process(image)
                .addOnSuccessListener(result -> {
                    String text = result.getText();
                    Log.d(TAG, "OCR result: " + text);
                    if (text.isEmpty()) {
                        listener.onFailure("Tidak ada teks yang terdeteksi.");
                    } else {
                        listener.onSuccess(text);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "OCR gagal: " + e.getMessage());
                    listener.onFailure(e.getMessage());
                });
    }

    public void close() {
        recognizer.close();
    }
}
