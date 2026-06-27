package id.mfarhan.project_uas;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import id.mfarhan.project_uas.data.TransactionManager;
import id.mfarhan.project_uas.reminder.ReminderManager;
import id.mfarhan.project_uas.service.AiService;
import id.mfarhan.project_uas.service.SpeechService;
import id.mfarhan.project_uas.service.ReceiptService;
import id.mfarhan.project_uas.ui.dashboard.DashboardFragment;
import id.mfarhan.project_uas.ui.history.HistoryFragment;
import id.mfarhan.project_uas.ui.home.HomeFragment;
import id.mfarhan.project_uas.ui.settings.SettingsFragment;
import id.mfarhan.project_uas.util.PrefsManager;
import id.mfarhan.project_uas.voice.TtsHelper;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;

    private BottomNavigationView bottomNavigation;

    private final HomeFragment      homeFragment      = new HomeFragment();
    private final DashboardFragment dashboardFragment = new DashboardFragment();
    private final HistoryFragment   historyFragment   = new HistoryFragment();
    private final SettingsFragment  settingsFragment  = new SettingsFragment();
    private Fragment activeFragment;

    private TtsHelper          ttsHelper;
    private SpeechService      speechService;
    private TransactionManager transactionManager;
    private AiService          aiService;
    private PrefsManager       prefsManager;
    private ReceiptService     receiptService;

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    if (extras != null) {
                        Bitmap imageBitmap = (Bitmap) extras.get("data");
                        if (imageBitmap != null && receiptService != null) {
                            receiptService.processReceiptBitmap(imageBitmap);
                        }
                    }
                }
            }
    );

    public void startReceiptScan() {
        if (receiptService != null) {
            cameraLauncher.launch(receiptService.getCameraIntent());
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, 0, 0);
            return insets;
        });

        prefsManager       = new PrefsManager(this);
        transactionManager = new TransactionManager(this);
        aiService          = new AiService();

        ttsHelper = new TtsHelper(this);
        ttsHelper.setSpeechRate(prefsManager.getTtsSpeed());
        ttsHelper.setPitch(prefsManager.getTtsPitch());

        ReminderManager.createNotificationChannel(this);

        initViews();
        setupNavigation();

        if (savedInstanceState == null) {
            setupFragments();
        }

        requestRequiredPermissions();

        ttsHelper.setOnReadyListener(() ->
                ttsHelper.speak(getString(R.string.tts_welcome)));

        if (getIntent().getBooleanExtra("FROM_REMINDER", false)) {
            ttsHelper.speak(getString(R.string.tts_reminder));
        }
    }

    private void initViews() {
        bottomNavigation = findViewById(R.id.bottom_navigation);
    }

    private void setupFragments() {
        activeFragment = homeFragment;
        getSupportFragmentManager().beginTransaction()
                .add(R.id.fragment_container, settingsFragment, "settings").hide(settingsFragment)
                .add(R.id.fragment_container, historyFragment, "history").hide(historyFragment)
                .add(R.id.fragment_container, dashboardFragment, "dashboard").hide(dashboardFragment)
                .add(R.id.fragment_container, homeFragment, "home")
                .commit();
    }

    private void setupNavigation() {
        
        id.mfarhan.project_uas.accessibility.AccessibilityHelper.setContentDescription(
                bottomNavigation, "Menu navigasi utama. Tombol suara ada di tengah.");

        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment selected = null;

            if (id == R.id.nav_voice) {
                if (speechService != null) {
                    if (speechService.getCurrentState() == SpeechService.State.IDLE) {
                        speechService.startListening();
                    } else {
                        speechService.cancel();
                    }
                }
                return false; 
            } else if (id == R.id.nav_home) {
                selected = homeFragment;
            } else if (id == R.id.nav_dashboard) {
                selected = dashboardFragment;
            } else if (id == R.id.nav_history) {
                selected = historyFragment;
            } else if (id == R.id.nav_settings) {
                selected = settingsFragment;
            }

            if (selected != null && selected != activeFragment) {
                getSupportFragmentManager().beginTransaction()
                        .hide(activeFragment)
                        .show(selected)
                        .commit();
                activeFragment = selected;
            }
            return true;
        });
    }

    private void initSpeechService() {
        speechService = new SpeechService(this, transactionManager, aiService, ttsHelper);
        speechService.setCallback(new SpeechService.Callback() {
            @Override
            public void onStateChanged(SpeechService.State state) {
                
            }

            @Override
            public void onTransactionSaved(id.mfarhan.project_uas.model.Transaction transaction) {
                runOnUiThread(() -> {
                    
                    homeFragment.refreshData();
                    historyFragment.refreshData();
                });
            }

            @Override
            public void onTransactionDeleted(id.mfarhan.project_uas.model.Transaction transaction) {
                runOnUiThread(() -> {
                    homeFragment.refreshData();
                    historyFragment.refreshData();
                });
            }

            @Override
            public void onInfoReady(String ttsMessage) {}

            @Override
            public void onError(String ttsMessage) {}
        });
    }

    private void initReceiptService() {
        receiptService = new ReceiptService(this, transactionManager, aiService, ttsHelper);
        receiptService.setCallback(new ReceiptService.Callback() {
            @Override
            public void onTransactionSaved(id.mfarhan.project_uas.model.Transaction transaction) {
                runOnUiThread(() -> {
                    homeFragment.refreshData();
                    historyFragment.refreshData();
                });
            }

            @Override
            public void onCancelled() {}

            @Override
            public void onError(String message) {}
        });
    }

    private void requestRequiredPermissions() {
        List<String> needed = new ArrayList<>();
        needed.add(Manifest.permission.RECORD_AUDIO);
        needed.add(Manifest.permission.CAMERA);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }

        List<String> toRequest = new ArrayList<>();
        for (String perm : needed) {
            if (ContextCompat.checkSelfPermission(this, perm)
                    != PackageManager.PERMISSION_GRANTED) {
                toRequest.add(perm);
            }
        }

        if (!toRequest.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    toRequest.toArray(new String[0]),
                    PERMISSION_REQUEST_CODE);
        } else {
            
            initSpeechService();
            initReceiptService();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {

            initSpeechService();
            initReceiptService();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ttsHelper    != null) ttsHelper.shutdown();
        if (speechService != null) speechService.destroy();
        if (receiptService != null) receiptService.destroy();
    }
}