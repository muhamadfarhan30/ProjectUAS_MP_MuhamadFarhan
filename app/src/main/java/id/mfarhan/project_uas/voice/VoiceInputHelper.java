package id.mfarhan.project_uas.voice;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Log;

import java.util.ArrayList;
import java.util.Locale;

public class VoiceInputHelper {

    private static final String TAG = "VoiceInputHelper";

    private SpeechRecognizer recognizer;
    private ResultListener resultListener;
    private boolean isListening = false;

    public interface ResultListener {
        void onResult(String text);
        void onError(int errorCode);
        void onReadyForSpeech();
    }

    public VoiceInputHelper(Activity activity) {
        if (!SpeechRecognizer.isRecognitionAvailable(activity)) {
            Log.e(TAG, "Speech recognition tidak tersedia di perangkat ini.");
            return;
        }

        recognizer = SpeechRecognizer.createSpeechRecognizer(activity);
        recognizer.setRecognitionListener(new RecognitionListener() {

            @Override
            public void onReadyForSpeech(Bundle params) {
                isListening = true;
                if (resultListener != null) resultListener.onReadyForSpeech();
            }

            @Override
            public void onResults(Bundle results) {
                isListening = false;
                ArrayList<String> matches = results.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    if (resultListener != null) resultListener.onResult(matches.get(0));
                }
            }

            @Override
            public void onError(int error) {
                isListening = false;
                Log.e(TAG, "Speech recognition error: " + error);
                if (resultListener != null) resultListener.onError(error);
            }

            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    public void setResultListener(ResultListener listener) {
        this.resultListener = listener;
    }

    public void startListening() {
        if (recognizer == null || isListening) return;

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID");

        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);

        recognizer.startListening(intent);
    }

    public void stopListening() {
        if (recognizer != null) {
            recognizer.stopListening();
            isListening = false;
        }
    }

    public void cancel() {
        if (recognizer != null) {
            recognizer.cancel();
            isListening = false;
        }
    }

    public boolean isListening() {
        return isListening;
    }

    public void destroy() {
        if (recognizer != null) {
            recognizer.cancel();
            recognizer.destroy();
            recognizer = null;
        }
    }
}
