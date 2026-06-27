package id.mfarhan.project_uas.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import id.mfarhan.project_uas.MainActivity;
import id.mfarhan.project_uas.R;
import id.mfarhan.project_uas.data.DummyDataProvider;
import id.mfarhan.project_uas.data.TransactionManager;
import id.mfarhan.project_uas.model.Transaction;
import id.mfarhan.project_uas.util.CurrencyUtils;
import id.mfarhan.project_uas.util.PrefsManager;

public class HomeFragment extends Fragment {

    private TransactionManager transactionManager;
    private PrefsManager prefsManager;

    private TextView tvGreeting, tvDailySummary;
    private TextView tvBalance, tvTotalIncome, tvTotalExpense;
    private RecyclerView rvRecent;
    private TextView tvEmpty;
    private MaterialButton btnScan;
    private TextView tvSeeAll;

    private TransactionAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        transactionManager = new TransactionManager(requireContext());
        prefsManager = new PrefsManager(requireContext());

        if (prefsManager.isFirstRun()) {
            DummyDataProvider.populate(transactionManager);
            prefsManager.setFirstRunDone();
        }

        initViews(view);
        setupRecyclerView();
        setupClickListeners();
        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
    }

    private void initViews(View view) {
        tvGreeting      = view.findViewById(R.id.tv_greeting);
        tvDailySummary  = view.findViewById(R.id.tv_daily_summary);
        tvBalance       = view.findViewById(R.id.tv_balance);
        tvTotalIncome   = view.findViewById(R.id.tv_total_income);
        tvTotalExpense  = view.findViewById(R.id.tv_total_expense);
        rvRecent        = view.findViewById(R.id.rv_recent_transactions);
        tvEmpty         = view.findViewById(R.id.tv_empty_home);
        btnScan         = view.findViewById(R.id.btn_scan_receipt);
        tvSeeAll        = view.findViewById(R.id.tv_see_all);
    }

    private void setupRecyclerView() {
        adapter = new TransactionAdapter(new ArrayList<>());
        rvRecent.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRecent.setAdapter(adapter);
        rvRecent.setNestedScrollingEnabled(false);
    }

    private void setupClickListeners() {
        btnScan.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).startReceiptScan();
            }
        });

        tvSeeAll.setOnClickListener(v -> {
            
            if (getActivity() != null) {
                getActivity().findViewById(R.id.nav_history).performClick();
            }
        });
    }

    public void refreshData() {
        
        String name = prefsManager.getUsername();
        if (!name.isEmpty()) {
            tvGreeting.setText(getString(R.string.greeting_format, name));
        } else {
            tvGreeting.setText(R.string.greeting_default);
        }

        List<Transaction> todayTx = transactionManager.getToday();
        if (todayTx.isEmpty()) {
            tvDailySummary.setText(R.string.daily_summary_empty);
        } else {
            tvDailySummary.setText(
                    getString(R.string.daily_summary_format, todayTx.size()));
        }

        tvBalance.setText(CurrencyUtils.format(transactionManager.getTotalSaldo()));
        tvTotalIncome.setText(CurrencyUtils.format(transactionManager.getTotalPemasukanBulanIni()));
        tvTotalExpense.setText(CurrencyUtils.format(transactionManager.getTotalPengeluaranBulanIni()));

        List<Transaction> recent = transactionManager.getRecent(5);
        Collections.reverse(recent);

        if (recent.isEmpty()) {
            rvRecent.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            rvRecent.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
            adapter.updateData(recent);
        }
    }
}
