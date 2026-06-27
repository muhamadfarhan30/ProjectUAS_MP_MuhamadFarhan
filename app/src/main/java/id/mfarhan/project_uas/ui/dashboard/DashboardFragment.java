package id.mfarhan.project_uas.ui.dashboard;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import id.mfarhan.project_uas.R;
import id.mfarhan.project_uas.data.TransactionManager;
import id.mfarhan.project_uas.model.Transaction;
import id.mfarhan.project_uas.util.CurrencyUtils;

public class DashboardFragment extends Fragment {

    private TransactionManager transactionManager;

    private TextView tvDashBalance;
    private TextView tvDashIncomeToday;
    private TextView tvDashExpenseToday;
    private TextView tvDashTxCount;
    private PieChart pieChart;
    private BarChart barChart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        transactionManager = new TransactionManager(requireContext());

        initViews(view);
        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
    }

    private void initViews(View view) {
        tvDashBalance      = view.findViewById(R.id.tv_dash_balance);
        tvDashIncomeToday  = view.findViewById(R.id.tv_dash_income_today);
        tvDashExpenseToday = view.findViewById(R.id.tv_dash_expense_today);
        tvDashTxCount      = view.findViewById(R.id.tv_dash_tx_count);
        pieChart           = view.findViewById(R.id.pie_chart);
        barChart           = view.findViewById(R.id.bar_chart);
    }

    private void refreshData() {
        
        tvDashBalance.setText(CurrencyUtils.format(transactionManager.getTotalSaldo()));
        tvDashIncomeToday.setText(CurrencyUtils.format(transactionManager.getTotalPemasukanHariIni()));
        tvDashExpenseToday.setText(CurrencyUtils.format(transactionManager.getTotalPengeluaranHariIni()));
        tvDashTxCount.setText(String.valueOf(transactionManager.getAll().size()));

        setupPieChart();
        setupBarChart();
    }

    private void setupPieChart() {
        
        Map<String, Long> categoryMap = new LinkedHashMap<>();
        for (Transaction t : transactionManager.getThisMonth()) {
            if (!t.isPemasukan()) {
                categoryMap.merge(t.getKategori(), t.getNominal(), Long::sum);
            }
        }

        List<PieEntry> entries = new ArrayList<>();
        int[] colors = {
            getColor(R.color.chart_makanan),
            getColor(R.color.chart_transportasi),
            getColor(R.color.chart_belanja),
            getColor(R.color.chart_tagihan),
            getColor(R.color.chart_kesehatan),
            getColor(R.color.chart_pendidikan),
            getColor(R.color.chart_hiburan),
            getColor(R.color.chart_lainnya)
        };
        List<Integer> usedColors = new ArrayList<>();

        int colorIndex = 0;
        for (Map.Entry<String, Long> entry : categoryMap.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), entry.getKey()));
            usedColors.add(colors[colorIndex % colors.length]);
            colorIndex++;
        }

        if (entries.isEmpty()) {
            entries.add(new PieEntry(1f, "Belum ada data"));
            usedColors.add(getColor(R.color.chart_lainnya));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(usedColors);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setSliceSpace(2f);

        PieData data = new PieData(dataSet);

        pieChart.setData(data);
        pieChart.setHoleRadius(45f);
        pieChart.setTransparentCircleRadius(50f);
        pieChart.setHoleColor(Color.WHITE);
        pieChart.setDrawCenterText(true);
        pieChart.setCenterText("Pengeluaran\nBulan Ini");
        pieChart.setCenterTextSize(13f);
        pieChart.setCenterTextColor(getColor(R.color.text_primary));
        pieChart.getDescription().setEnabled(false);
        pieChart.getLegend().setEnabled(true);
        pieChart.getLegend().setWordWrapEnabled(true);
        pieChart.getLegend().setTextSize(11f);
        pieChart.setDrawEntryLabels(false);
        pieChart.animateY(1000, Easing.EaseInOutCubic);
        pieChart.invalidate();
    }

    private void setupBarChart() {

        List<Transaction> all = transactionManager.getAll();

        Map<String, long[]> monthMap = new LinkedHashMap<>();
        for (Transaction t : all) {
            if (t.getTanggal() == null || t.getTanggal().length() < 7) continue;
            String month = t.getTanggal().substring(0, 7);
            monthMap.putIfAbsent(month, new long[]{0, 0});
            if (t.isPemasukan()) monthMap.get(month)[0] += t.getNominal();
            else monthMap.get(month)[1] += t.getNominal();
        }

        List<BarEntry> incomeEntries  = new ArrayList<>();
        List<BarEntry> expenseEntries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int idx = 0;

        List<String> months = new ArrayList<>(monthMap.keySet());
        int start = Math.max(0, months.size() - 4);
        for (int i = start; i < months.size(); i++) {
            String month = months.get(i);
            long[] vals = monthMap.get(month);
            incomeEntries.add(new BarEntry(idx, vals[0] / 1000f));
            expenseEntries.add(new BarEntry(idx, vals[1] / 1000f));
            labels.add(month.substring(5)); 
            idx++;
        }

        if (incomeEntries.isEmpty()) {
            barChart.setNoDataText("Belum ada data");
            barChart.invalidate();
            return;
        }

        BarDataSet incomeSet = new BarDataSet(incomeEntries, "Pemasukan (rb)");
        incomeSet.setColor(getColor(R.color.income_green));
        incomeSet.setValueTextColor(getColor(R.color.text_primary));

        BarDataSet expenseSet = new BarDataSet(expenseEntries, "Pengeluaran (rb)");
        expenseSet.setColor(getColor(R.color.expense_red));
        expenseSet.setValueTextColor(getColor(R.color.text_primary));

        BarData barData = new BarData(incomeSet, expenseSet);
        barData.setBarWidth(0.35f);
        barData.groupBars(0f, 0.1f, 0.05f);

        barChart.setData(barData);
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.setDrawBorders(false);
        barChart.setFitBars(true);
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        barChart.getXAxis().setGranularity(1f);
        barChart.getXAxis().setDrawGridLines(false);
        barChart.getAxisRight().setEnabled(false);
        barChart.getAxisLeft().setDrawGridLines(false);
        barChart.animateY(1000);
        barChart.invalidate();
    }

    private int getColor(int colorRes) {
        return requireContext().getColor(colorRes);
    }
}
