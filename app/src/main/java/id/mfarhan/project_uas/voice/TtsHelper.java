package id.mfarhan.project_uas.voice;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.Locale;

public class TtsHelper {

    private static final String TAG = "TtsHelper";
    private static final String UTTERANCE_ID = "CashBlow_TTS";

    private TextToSpeech tts;
    private boolean isReady = false;
    private String pendingMessage = null;

    private OnReadyListener onReadyListener;
    private final java.util.List<UtteranceListener> utteranceListeners = new java.util.ArrayList<>();

    public interface OnReadyListener {
        void onTtsReady();
    }

    public interface UtteranceListener {
        void onDone(String utteranceId);
        void onError(String utteranceId);
    }

    public TtsHelper(Context context) {
        tts = new TextToSpeech(context, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("id", "ID"));
                if (result == TextToSpeech.LANG_MISSING_DATA
                        || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    
                    tts.setLanguage(Locale.getDefault());
                    Log.w(TAG, "Bahasa Indonesia tidak tersedia, fallback ke default.");
                }
                isReady = true;
                if (pendingMessage != null) {
                    speak(pendingMessage);
                    pendingMessage = null;
                }
                if (onReadyListener != null) onReadyListener.onTtsReady();
            } else {
                Log.e(TAG, "TTS initialization gagal, status: " + status);
            }
        });

        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {}

            @Override
            public void onDone(String utteranceId) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    for (UtteranceListener listener : utteranceListeners) {
                        listener.onDone(utteranceId);
                    }
                });
            }

            @Override
            public void onError(String utteranceId) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    for (UtteranceListener listener : utteranceListeners) {
                        listener.onError(utteranceId);
                    }
                });
            }
        });
    }

    public void setOnReadyListener(OnReadyListener listener) {
        this.onReadyListener = listener;
    }

    public void addUtteranceListener(UtteranceListener listener) {
        if (!utteranceListeners.contains(listener)) {
            utteranceListeners.add(listener);
        }
    }
    
    public void removeUtteranceListener(UtteranceListener listener) {
        utteranceListeners.remove(listener);
    }

    public void speak(String text) {
        if (!isReady) {
            pendingMessage = text;
            return;
        }
        if (text == null || text.isEmpty()) return;

        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID);
    }

    public void speakQueued(String text) {
        if (!isReady || text == null || text.isEmpty()) return;
        tts.speak(text, TextToSpeech.QUEUE_ADD, null, UTTERANCE_ID);
    }

    public void stop() {
        if (tts != null && isReady) tts.stop();
    }

    public void setSpeechRate(float rate) {
        if (tts != null) tts.setSpeechRate(rate);
    }

    public void setPitch(float pitch) {
        if (tts != null) tts.setPitch(pitch);
    }

    public boolean isSpeaking() {
        return tts != null && tts.isSpeaking();
    }

    public void shutdown() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
            isReady = false;
        }
    }
}
