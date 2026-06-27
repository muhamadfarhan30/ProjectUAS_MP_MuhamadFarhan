package id.mfarhan.project_uas.service;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.speech.SpeechRecognizer;
import android.util.Log;

import java.util.List;

import id.mfarhan.project_uas.data.TransactionManager;
import id.mfarhan.project_uas.model.Transaction;
import id.mfarhan.project_uas.parser.TransactionParser;
import id.mfarhan.project_uas.util.CurrencyUtils;
import id.mfarhan.project_uas.voice.TtsHelper;
import id.mfarhan.project_uas.voice.VoiceCommandProcessor;
import id.mfarhan.project_uas.voice.VoiceCommandProcessor.CommandType;
import id.mfarhan.project_uas.voice.VoiceCommandProcessor.ParseResult;
import id.mfarhan.project_uas.voice.VoiceCommandProcessor.TimeRange;
import id.mfarhan.project_uas.voice.VoiceInputHelper;

public class SpeechService {

    private static final String TAG = "SpeechService";

    public enum State {
        IDLE,
        LISTENING_COMMAND,
        PROCESSING,
        WAITING_CONFIRMATION
    }

    public interface Callback {
        
        void onStateChanged(State state);
        
        void onTransactionSaved(Transaction transaction);

        void onTransactionDeleted(Transaction transaction);
        
        void onInfoReady(String ttsMessage);
        
        void onError(String ttsMessage);
    }

    private final TransactionManager transactionManager;
    private final AiService aiService;
    private final TtsHelper ttsHelper;
    private final VoiceInputHelper voiceInputHelper;

    private State currentState = State.IDLE;
    private Transaction pendingTransaction = null;
    private Callback callback;
    private int confirmRetryCount = 0;
    
    private enum PendingAction { NONE, ADD, DELETE }
    private PendingAction pendingAction = PendingAction.NONE;

    public SpeechService(Activity activity,
                         TransactionManager transactionManager,
                         AiService aiService,
                         TtsHelper ttsHelper) {
        this.transactionManager = transactionManager;
        this.aiService          = aiService;
        this.ttsHelper          = ttsHelper;
        this.voiceInputHelper   = new VoiceInputHelper(activity);

        setupVoiceListener();
        setupTtsListener();
    }

    public void setCallback(Callback callback) {
        this.callback = callback;
    }

    public void startListening() {
        if (currentState != State.IDLE) return;
        setState(State.LISTENING_COMMAND);
        ttsHelper.speak("Silakan bicara sekarang.");
        
    }

    public void cancel() {
        voiceInputHelper.cancel();
        pendingTransaction = null;
        confirmRetryCount = 0;
        pendingAction = PendingAction.NONE;
        setState(State.IDLE);
    }

    public State getCurrentState() { return currentState; }

    private void setupTtsListener() {
        ttsHelper.addUtteranceListener(new TtsHelper.UtteranceListener() {
            @Override
            public void onDone(String utteranceId) {
                if (currentState == State.WAITING_CONFIRMATION || currentState == State.LISTENING_COMMAND) {
                    Log.d(TAG, "TTS onDone, starting microphone after delay.");
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (currentState == State.WAITING_CONFIRMATION || currentState == State.LISTENING_COMMAND) {
                            voiceInputHelper.startListening();
                        }
                    }, 800); 
                }
            }

            @Override
            public void onError(String utteranceId) {
                if (currentState == State.WAITING_CONFIRMATION || currentState == State.LISTENING_COMMAND) {
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (currentState == State.WAITING_CONFIRMATION || currentState == State.LISTENING_COMMAND) {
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
                handleVoiceResult(text);
            }

            @Override
            public void onError(int errorCode) {
                if (currentState == State.WAITING_CONFIRMATION && errorCode == SpeechRecognizer.ERROR_NO_MATCH) {
                    confirmRetryCount++;
                    if (confirmRetryCount <= 2) {
                        Log.d(TAG, "No match for confirmation. Retrying... (" + confirmRetryCount + "/2)");
                        ttsHelper.speak("Maaf, saya tidak menangkap jawaban Anda. Apakah data sudah benar?");
                        return; 
                    }
                }
                
                ttsHelper.speak("Maaf, saya tidak mendengar dengan jelas. Silakan coba lagi.");
                if (callback != null) callback.onError("Speech recognition error: " + errorCode);
                confirmRetryCount = 0;
                setState(State.IDLE);
            }

            @Override
            public void onReadyForSpeech() {
                Log.d(TAG, "Siap mendengarkan...");
            }
        });
    }

    private void handleVoiceResult(String text) {
        Log.d(TAG, "===== VOICE RESULT RECEIVED =====");
        Log.d(TAG, "Raw Text: '" + text + "'");

        if (currentState == State.WAITING_CONFIRMATION) {
            handleConfirmation(text);
            return;
        }

        ParseResult result = VoiceCommandProcessor.parse(text);
        Log.d(TAG, "Parsed CommandType: " + result.type.name());
        setState(State.PROCESSING);

        switch (result.type) {
            case CATAT_TRANSAKSI:
                processTransactionCommand(text);
                break;
            case TANYA_SALDO:
                long saldo = transactionManager.getTotalSaldo();
                String msgSaldo = "Saldo Anda saat ini sebesar "
                        + CurrencyUtils.format(saldo) + ".";
                ttsHelper.speak(msgSaldo);
                if (callback != null) callback.onInfoReady(msgSaldo);
                setState(State.IDLE);
                break;
            case TANYA_PENGELUARAN:
                answerExpenseQuery(result.timeRange);
                break;
            case TANYA_PEMASUKAN:
                answerIncomeQuery(result.timeRange);
                break;
            case BACA_TRANSAKSI:
                readTransactions(result.timeRange);
                break;
            case TRANSAKSI_TERAKHIR:
                readLastTransaction();
                break;
            case HAPUS_TERAKHIR:
                promptDeleteLast();
                break;
            case BANTUAN:
                speakHelp();
                setState(State.IDLE);
                break;
            default:
                ttsHelper.speak("Maaf, saya tidak memahami perintah tersebut.");
                if (callback != null) callback.onError("Perintah tidak dikenali: " + text);
                setState(State.IDLE);
        }
    }

    private void processTransactionCommand(String text) {
        Log.d(TAG, "processTransactionCommand() input: '" + text + "'");
        Transaction partial = TransactionParser.parse(text);

        if (partial == null) {
            Log.e(TAG, "TransactionParser.parse returned null!");
            ttsHelper.speak("Maaf, saya tidak berhasil memahami nominal transaksi. Coba ulangi.");
            if (callback != null) callback.onError("Parse gagal: " + text);
            setState(State.IDLE);
            return;
        }
        
        Log.d(TAG, "TransactionParser extracted -> Jenis: " + partial.getJenis() + ", Nominal: " + partial.getNominal() + ", Deskripsi: '" + partial.getDeskripsi() + "'");

        aiService.getCategory(partial.getDeskripsi(), category -> {
            partial.setKategori(category);
            pendingTransaction = partial;

            String jenis = partial.getJenis().toLowerCase();
            String formattedNominal = CurrencyUtils.format(partial.getNominal());
            Log.d(TAG, "Confirmation TTS formatting nominal: " + partial.getNominal() + " -> " + formattedNominal);
            String msg = String.format(
                    "Saya akan mencatat %s sebesar %s dengan kategori %s. Apakah data sudah benar?",
                    jenis,
                    formattedNominal,
                    category
            );
            Log.d(TAG, "TTS Message: " + msg);
            confirmRetryCount = 0;
            pendingAction = PendingAction.ADD;
            ttsHelper.speak(msg);
            if (callback != null) callback.onInfoReady(msg);

            setState(State.WAITING_CONFIRMATION);
            
        });
    }

    private void handleConfirmation(String text) {
        ParseResult result = VoiceCommandProcessor.parse(text);
        if (result.type == CommandType.KONFIRMASI_YA) {
            if (pendingTransaction != null) {
                if (pendingAction == PendingAction.DELETE) {
                    boolean deleted = transactionManager.deleteById(pendingTransaction.getId());
                    if (deleted) {
                        ttsHelper.speak("Transaksi berhasil dihapus.");
                        if (callback != null) callback.onTransactionDeleted(pendingTransaction);
                    } else {
                        ttsHelper.speak("Terjadi kesalahan saat menghapus. Silakan coba lagi.");
                        if (callback != null) callback.onError("Gagal menghapus transaksi.");
                    }
                } else {
                    boolean saved = transactionManager.add(pendingTransaction);
                    if (saved) {
                        ttsHelper.speak("Transaksi berhasil disimpan.");
                        if (callback != null) callback.onTransactionSaved(pendingTransaction);
                    } else {
                        ttsHelper.speak("Terjadi kesalahan saat menyimpan. Silakan coba lagi.");
                        if (callback != null) callback.onError("Gagal menyimpan transaksi.");
                    }
                }
            }
        } else {
            ttsHelper.speak("Baik, dibatalkan.");
        }
        pendingTransaction = null;
        confirmRetryCount = 0;
        pendingAction = PendingAction.NONE;
        setState(State.IDLE);
    }

    private void answerExpenseQuery(TimeRange range) {
        long total;
        String keterangan;
        if (range == TimeRange.BULAN_INI) {
            total = transactionManager.getTotalPengeluaranBulanIni();
            keterangan = "bulan ini";
        } else {
            total = transactionManager.getTotalPengeluaranHariIni();
            keterangan = "hari ini";
        }
        String msg = "Total pengeluaran " + keterangan + " sebesar " + CurrencyUtils.format(total) + ".";
        ttsHelper.speak(msg);
        if (callback != null) callback.onInfoReady(msg);
        setState(State.IDLE);
    }

    private void answerIncomeQuery(TimeRange range) {
        long total;
        String keterangan = (range == TimeRange.BULAN_INI) ? "bulan ini" : "hari ini";
        total = (range == TimeRange.BULAN_INI)
                ? transactionManager.getTotalPemasukanBulanIni()
                : transactionManager.getTotalPemasukanHariIni();
        String msg = "Total pemasukan " + keterangan + " sebesar " + CurrencyUtils.format(total) + ".";
        ttsHelper.speak(msg);
        if (callback != null) callback.onInfoReady(msg);
        setState(State.IDLE);
    }

    private void readTransactions(TimeRange range) {
        List<Transaction> list;
        String keterangan;
        if (range == TimeRange.MINGGU_INI) {
            list = transactionManager.getThisWeek();
            keterangan = "minggu ini";
        } else if (range == TimeRange.BULAN_INI) {
            list = transactionManager.getThisMonth();
            keterangan = "bulan ini";
        } else {
            list = transactionManager.getToday();
            keterangan = "hari ini";
        }

        if (list.isEmpty()) {
            ttsHelper.speak("Belum ada transaksi " + keterangan + ".");
        } else {
            ttsHelper.speak(keterangan.substring(0, 1).toUpperCase() + keterangan.substring(1)
                    + " terdapat " + list.size() + " transaksi.");
            for (Transaction t : list) {
                String detail = t.getJenis() + " " + CurrencyUtils.format(t.getNominal())
                        + " kategori " + t.getKategori()
                        + " pukul " + t.getWaktu() + ".";
                ttsHelper.speakQueued(detail);
            }
        }
        setState(State.IDLE);
    }

    private void readLastTransaction() {
        Transaction last = transactionManager.getLast();
        if (last == null) {
            ttsHelper.speak("Belum ada transaksi yang dapat ditampilkan.");
        } else {
            ttsHelper.speak("Transaksi terakhir adalah " + last.getJenis().toLowerCase()
                    + " " + CurrencyUtils.format(last.getNominal())
                    + " kategori " + last.getKategori()
                    + " untuk " + last.getDeskripsi() + ".");
        }
        setState(State.IDLE);
    }

    private void promptDeleteLast() {
        Transaction last = transactionManager.getLast();
        if (last == null) {
            ttsHelper.speak("Belum ada transaksi yang dapat dihapus.");
            setState(State.IDLE);
            return;
        }
        pendingTransaction = last;
        confirmRetryCount = 0;
        pendingAction = PendingAction.DELETE;
        String msg = "Transaksi terakhir adalah " + last.getJenis().toLowerCase()
                + " " + CurrencyUtils.format(last.getNominal())
                + " kategori " + last.getKategori()
                + ". Apakah ingin menghapus transaksi tersebut?";
        ttsHelper.speak(msg);
        setState(State.WAITING_CONFIRMATION);
        
    }

    private void speakHelp() {
        ttsHelper.speak("Perintah yang tersedia: "
                + "Catat pengeluaran, catat pemasukan, "
                + "berapa saldo saya, berapa pengeluaran hari ini, "
                + "bacakan transaksi hari ini, "
                + "hapus transaksi terakhir.");
    }

    private void setState(State newState) {
        currentState = newState;
        if (callback != null) callback.onStateChanged(newState);
    }

    public void destroy() {
        voiceInputHelper.destroy();
    }
}
