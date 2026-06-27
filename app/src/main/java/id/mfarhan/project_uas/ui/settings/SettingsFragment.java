package id.mfarhan.project_uas.ui.settings;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;

import id.mfarhan.project_uas.R;
import id.mfarhan.project_uas.service.ReminderService;
import id.mfarhan.project_uas.util.PrefsManager;

public class SettingsFragment extends Fragment {

    private PrefsManager prefsManager;

    private EditText etUsername;
    private SeekBar seekbarTtsSpeed, seekbarTtsPitch;
    private SwitchMaterial switchReminder;
    private TextView tvReminderTime;
    private MaterialButton btnHelp;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefsManager = new PrefsManager(requireContext());

        initViews(view);
        loadPreferences();
        setupListeners();
    }

    private void initViews(View view) {
        etUsername       = view.findViewById(R.id.et_username);
        seekbarTtsSpeed  = view.findViewById(R.id.seekbar_tts_speed);
        seekbarTtsPitch  = view.findViewById(R.id.seekbar_tts_pitch);
        switchReminder   = view.findViewById(R.id.switch_reminder);
        tvReminderTime   = view.findViewById(R.id.tv_reminder_time);
        btnHelp          = view.findViewById(R.id.btn_help);
    }

    private void loadPreferences() {
        etUsername.setText(prefsManager.getUsername());

        float speed = prefsManager.getTtsSpeed();
        seekbarTtsSpeed.setProgress((int)(speed * 100));

        float pitch = prefsManager.getTtsPitch();
        seekbarTtsPitch.setProgress((int)(pitch * 100));

        switchReminder.setChecked(prefsManager.isReminderEnabled());
        tvReminderTime.setText(prefsManager.getReminderTimeString());
    }

    private void setupListeners() {
        
        etUsername.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                prefsManager.setUsername(s.toString().trim());
            }
        });

        seekbarTtsSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                float speed = Math.max(0.5f, progress / 100f);
                prefsManager.setTtsSpeed(speed);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        seekbarTtsPitch.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                float pitch = Math.max(0.5f, progress / 100f);
                prefsManager.setTtsPitch(pitch);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        switchReminder.setOnCheckedChangeListener((btn, isChecked) -> {
            if (isChecked) {
                ReminderService.enable(requireContext());
            } else {
                ReminderService.disable(requireContext());
            }
        });

        tvReminderTime.setOnClickListener(v -> {
            int hour = prefsManager.getReminderHour();
            int min  = prefsManager.getReminderMinute();
            new TimePickerDialog(requireContext(), (view1, h, m) -> {
                ReminderService.updateTime(requireContext(), h, m);
                tvReminderTime.setText(String.format("%02d:%02d", h, m));
            }, hour, min, true).show();
        });

        btnHelp.setOnClickListener(v -> showHelpDialog());
    }

    private void showHelpDialog() {
        String helpText =
                "Muhamad Farhan | 231011400009\n\n"
                + "Perintah suara yang tersedia:\n\n"
                + "Pencatatan:\n"
                + "• Catat pengeluaran [nominal] [deskripsi]\n"
                + "• Catat pemasukan [nominal] [deskripsi]\n\n"
                + "Ringkasan:\n"
                + "• Berapa saldo saya\n"
                + "• Berapa pengeluaran hari ini\n"
                + "• Berapa pemasukan bulan ini\n\n"
                + "Riwayat:\n"
                + "• Bacakan transaksi hari ini\n"
                + "• Bacakan transaksi minggu ini\n"
                + "• Bacakan transaksi bulan ini\n"
                + "• Transaksi terakhir\n\n"
                + "Hapus:\n"
                + "• Hapus transaksi terakhir\n\n"
                + "Konfirmasi:\n"
                + "• Ya / Tidak";

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Info Aplikasi")
                .setMessage(helpText)
                .setPositiveButton("Tutup", null)
                .show();
    }
}
