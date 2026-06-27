package id.mfarhan.project_uas.service;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.provider.MediaStore;
import android.util.Log;

import id.mfarhan.project_uas.data.TransactionManager;
import id.mfarhan.project_uas.model.Transaction;
import id.mfarhan.project_uas.ocr.OcrHelper;
import id.mfarhan.project_uas.parser.ReceiptParser;
import id.mfarhan.project_uas.util.CurrencyUtils;
import id.mfarhan.project_uas.voice.TtsHelper;
import id.mfarhan.project_uas.voice.VoiceCommandProcessor;
import id.mfarhan.project_uas.voice.VoiceCommandProcessor.CommandType;
import id.mfarhan.project_uas.voice.VoiceInputHelper;

public class ReceiptService {

    private static final String TAG = "ReceiptService";
    public static final int REQUEST_IMAGE_CAPTURE = 1001;

    public interface Callback {
        void onTransactionSaved(Transaction transaction);
        void onCancelled();
        void onError(String message);
    }

    private final TransactionManager transactionManager;
    private final AiService aiService;
    private final TtsHelper ttsHelper;
    private final VoiceInputHelper voiceInputHelper;
    private final OcrHelper ocrHelper;

    private Transaction pendingTransaction = null;
    private boolean awaitingConfirmation = false;
    private Callback callback;
    private int confirmRetryCount = 0;

    public ReceiptService(Activity activity,
                          TransactionManager transactionManager,
                          AiService aiService,
                          TtsHelper ttsHelper) {
        this.transactionManager = transactionManager;
        this.aiService          = aiService;
        this.ttsHelper          = ttsHelper;
        this.ocrHelper          = new OcrHelper();
        this.voiceInputHelper   = new VoiceInputHelper(activity);

        setupVoiceListener();
        setupTtsListener();
    }

    public void setCallback(Callback callback) {
        this.callback = callback;
    }

    public Intent getCameraIntent() {
        return new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
    }

    public void processReceiptBitmap(Bitmap bitmap) {
        ttsHelper.speak("Memproses struk, mohon tunggu.");

        ocrHelper.processImage(bitmap, new OcrHelper.OcrResultListener() {
            @Override
            public void onSuccess(String ocrText) {
                processOcrResult(ocrText);
            }

            @Override
            public void onFailure(String errorMessage) {
                Log.e(TAG, "OCR gagal: " + errorMessage);
                ttsHelper.speak("Maaf, saya tidak berhasil membaca struk. Silakan coba lagi.");
                if (callback != null) callback.onError(errorMessage);
            }
        });
    }

    private void processOcrResult(String ocrText) {
        long localTotal = ReceiptParser.parseTotal(ocrText);
        String storeName = ReceiptParser.parseStoreName(ocrText);
        String date = ReceiptParser.parseDate(ocrText);
        String description = ReceiptParser.buildDescription(storeName);

        if (localTotal <= 0 || localTotal < 1000) {
            
            ttsHelper.speak("Sedang memverifikasi angka pada struk...");
            aiService.correctOcrTotal(ocrText, correctedTotal -> {
                if (correctedTotal <= 0) {
                    ttsHelper.speak("Maaf, saya tidak menemukan total belanja di struk. Silakan coba lagi.");
                    if (callback != null) callback.onError("Total tidak ditemukan setelah koreksi AI.");
                    return;
                }
                
                proceedWithValidTotal(correctedTotal, date, description);
            });
        } else {
            
            proceedWithValidTotal(localTotal, date, description);
        }
    }

    private void proceedWithValidTotal(long total, String date, String description) {
        Transaction t = new Transaction();
        t.setJenis(Transaction.JENIS_PENGELUARAN);
        t.setNominal(total);
        t.setDeskripsi(description);
        if (!date.isEmpty()) t.setTanggal(date);

        aiService.getCategory(description, category -> {
            t.setKategori(category);
            pendingTransaction = t;

            String msg = String.format(
                    "Saya menemukan total belanja sebesar %s. "
                    + "Kategori yang disarankan adalah %s. "
                    + "Apakah ingin menyimpan transaksi ini?",
                    CurrencyUtils.format(total),
                    category
            );
            confirmRetryCount = 0;
            awaitingConfirmation = true;
            ttsHelper.speak(msg);
            
        });
    }

    private void setupTtsListener() {
        ttsHelper.addUtteranceListener(new TtsHelper.UtteranceListener() {
            @Override
            public void onDone(String utteranceId) {
                if (awaitingConfirmation) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                        if (awaitingConfirmation) {
                            voiceInputHelper.startListening();
                        }
                    }, 800); 
                }
            }

            @Override
            public void onError(String utteranceId) {
                if (awaitingConfirmation) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                        if (awaitingConfirmation) {
                            voiceInputHelper.startListening();
                        }
                    }, 800);
                }
            }
        });
    }

    private void setupVoiceListener() {
        voiceInputHelper.setResultListener(new VoiceInputHelper.ResultListener() {
            @Override
            public void onResult(String text) {
                if (!awaitingConfirmation) return;
                awaitingConfirmation = false;

                VoiceCommandProcessor.ParseResult result = VoiceCommandProcessor.parse(text);
                if (result.type == CommandType.KONFIRMASI_YA && pendingTransaction != null) {
                    boolean saved = transactionManager.add(pendingTransaction);
                    if (saved) {
                        ttsHelper.speak("Transaksi berhasil disimpan.");
                        if (callback != null) callback.onTransactionSaved(pendingTransaction);
                    } else {
                        ttsHelper.speak("Terjadi kesalahan saat menyimpan. Silakan coba lagi.");
                        if (callback != null) callback.onError("Gagal simpan.");
                    }
                } else {
                    ttsHelper.speak("Baik, transaksi dibatalkan.");
                    if (callback != null) callback.onCancelled();
                }
                pendingTransaction = null;
            }

            @Override
            public void onError(int errorCode) {
                if (awaitingConfirmation && errorCode == android.speech.SpeechRecognizer.ERROR_NO_MATCH) {
                    confirmRetryCount++;
                    if (confirmRetryCount <= 2) {
                        Log.d(TAG, "No match for confirmation. Retrying... (" + confirmRetryCount + "/2)");
                        ttsHelper.speak("Maaf, saya tidak mendengar jawaban. Apakah data sudah benar? Silakan jawab Ya atau Tidak.");
                        return; 
                    }
                }
                
                awaitingConfirmation = false;
                confirmRetryCount = 0;
                ttsHelper.speak("Maaf, saya tidak mendengar. Transaksi dibatalkan.");
                if (callback != null) callback.onCancelled();
            }

            @Override
            public void onReadyForSpeech() {}
        });
    }

    public void destroy() {
        voiceInputHelper.destroy();
        ocrHelper.close();
    }
}
