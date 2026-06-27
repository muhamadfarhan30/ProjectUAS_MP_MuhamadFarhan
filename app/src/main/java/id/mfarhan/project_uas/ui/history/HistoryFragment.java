package id.mfarhan.project_uas.ui.history;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import id.mfarhan.project_uas.R;
import id.mfarhan.project_uas.data.TransactionManager;
import id.mfarhan.project_uas.model.Transaction;

public class HistoryFragment extends Fragment {

    private static final int FILTER_ALL   = 0;
    private static final int FILTER_TODAY = 1;
    private static final int FILTER_WEEK  = 2;
    private static final int FILTER_MONTH = 3;

    private TransactionManager transactionManager;
    private HistoryAdapter adapter;

    private EditText etSearch;
    private ChipGroup chipGroup;
    private RecyclerView rvHistory;
    private TextView tvEmpty;

    private int currentFilter = FILTER_ALL;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        transactionManager = new TransactionManager(requireContext());

        initViews(view);
        setupRecyclerView();
        setupChipFilter();
        setupSearch();
        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
    }

    private void initViews(View view) {
        etSearch  = view.findViewById(R.id.et_search);
        chipGroup = view.findViewById(R.id.chip_group_filter);
        rvHistory = view.findViewById(R.id.rv_history);
        tvEmpty   = view.findViewById(R.id.tv_empty_history);
    }

    private void setupRecyclerView() {
        adapter = new HistoryAdapter(new ArrayList<>());
        rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvHistory.setAdapter(adapter);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv,
                                  @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Transaction removed = adapter.removeAt(position);
                transactionManager.deleteById(removed.getId());

                Snackbar.make(requireView(),
                        "Transaksi dihapus", Snackbar.LENGTH_LONG)
                        .setAction("Undo", v -> {
                            transactionManager.add(removed);
                            refreshData();
                        }).show();

                updateEmptyState();
            }
        }).attachToRecyclerView(rvHistory);
    }

    private void setupChipFilter() {
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_all)   currentFilter = FILTER_ALL;
            else if (id == R.id.chip_today) currentFilter = FILTER_TODAY;
            else if (id == R.id.chip_week)  currentFilter = FILTER_WEEK;
            else if (id == R.id.chip_month) currentFilter = FILTER_MONTH;
            refreshData();
        });
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
                updateEmptyState();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    public void refreshData() {
        List<Transaction> filtered;
        switch (currentFilter) {
            case FILTER_TODAY: filtered = transactionManager.getToday();     break;
            case FILTER_WEEK:  filtered = transactionManager.getThisWeek();  break;
            case FILTER_MONTH: filtered = transactionManager.getThisMonth(); break;
            default:           filtered = transactionManager.getAll();       break;
        }

        Collections.reverse(filtered);
        adapter.updateData(filtered);
        updateEmptyState();
    }

    private void updateEmptyState() {
        if (adapter.getItemCount() == 0) {
            rvHistory.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            rvHistory.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
        }
    }

    public List<Transaction> readToday()  { return transactionManager.getToday(); }
    public List<Transaction> readWeek()   { return transactionManager.getThisWeek(); }
    public List<Transaction> readMonth()  { return transactionManager.getThisMonth(); }
    public Transaction       readLast()   { return transactionManager.getLast(); }

    public boolean deleteLast() {
        boolean deleted = transactionManager.deleteLast();
        if (deleted) refreshData();
        return deleted;
    }
}
