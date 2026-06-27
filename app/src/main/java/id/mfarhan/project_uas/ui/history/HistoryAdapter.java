package id.mfarhan.project_uas.ui.history;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import id.mfarhan.project_uas.R;
import id.mfarhan.project_uas.model.Transaction;
import id.mfarhan.project_uas.util.CurrencyUtils;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    private List<Transaction> transactions;
    private List<Transaction> allTransactions; 
    private OnDeleteListener deleteListener;

    public interface OnDeleteListener {
        void onDelete(Transaction transaction, int position);
    }

    public HistoryAdapter(List<Transaction> transactions) {
        this.transactions = new ArrayList<>(transactions);
        this.allTransactions = new ArrayList<>(transactions);
    }

    public void setOnDeleteListener(OnDeleteListener listener) {
        this.deleteListener = listener;
    }

    public void updateData(List<Transaction> newData) {
        this.transactions = new ArrayList<>(newData);
        this.allTransactions = new ArrayList<>(newData);
        notifyDataSetChanged();
    }

    public void filter(String query) {
        if (query == null || query.isEmpty()) {
            transactions = new ArrayList<>(allTransactions);
        } else {
            String lower = query.toLowerCase();
            List<Transaction> filtered = new ArrayList<>();
            for (Transaction t : allTransactions) {
                if ((t.getDeskripsi() != null && t.getDeskripsi().toLowerCase().contains(lower))
                        || (t.getKategori() != null && t.getKategori().toLowerCase().contains(lower))) {
                    filtered.add(t);
                }
            }
            transactions = filtered;
        }
        notifyDataSetChanged();
    }

    public Transaction removeAt(int position) {
        Transaction removed = transactions.remove(position);
        allTransactions.remove(removed);
        notifyItemRemoved(position);
        return removed;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction t = transactions.get(position);
        holder.bind(t);
    }

    @Override
    public int getItemCount() {
        return transactions != null ? transactions.size() : 0;
    }

    public List<Transaction> getCurrentList() {
        return transactions;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final android.widget.ImageView ivCategoryIcon;
        private final TextView tvDescription;
        private final TextView tvCategory;
        private final TextView tvAmount;
        private final TextView tvTime;

        ViewHolder(View itemView) {
            super(itemView);
            ivCategoryIcon = itemView.findViewById(R.id.iv_category_icon);
            tvDescription  = itemView.findViewById(R.id.tv_description);
            tvCategory     = itemView.findViewById(R.id.tv_category);
            tvAmount       = itemView.findViewById(R.id.tv_amount);
            tvTime         = itemView.findViewById(R.id.tv_time);
        }

        void bind(Transaction t) {
            ivCategoryIcon.setImageResource(t.getKategoriIconRes());
            tvDescription.setText(t.getDeskripsi());
            tvCategory.setText(t.getKategori() + " • " + t.getTanggal());
            tvTime.setText(t.getWaktu());

            if (t.isPemasukan()) {
                tvAmount.setText(CurrencyUtils.formatSigned(t.getNominal(), true));
                tvAmount.setTextColor(itemView.getContext().getColor(R.color.income_green));
            } else {
                tvAmount.setText(CurrencyUtils.formatSigned(t.getNominal(), false));
                tvAmount.setTextColor(itemView.getContext().getColor(R.color.expense_red));
            }
        }
    }
}
