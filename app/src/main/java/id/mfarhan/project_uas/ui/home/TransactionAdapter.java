package id.mfarhan.project_uas.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import id.mfarhan.project_uas.R;
import id.mfarhan.project_uas.model.Transaction;
import id.mfarhan.project_uas.util.CurrencyUtils;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private List<Transaction> transactions;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Transaction transaction);
    }

    public TransactionAdapter(List<Transaction> transactions) {
        this.transactions = transactions;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void updateData(List<Transaction> newData) {
        this.transactions = newData;
        notifyDataSetChanged();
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
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(t);
        });
    }

    @Override
    public int getItemCount() {
        return transactions != null ? transactions.size() : 0;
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
            tvCategory.setText(t.getKategori());
            tvTime.setText(t.getWaktu());

            if (t.isPemasukan()) {
                tvAmount.setText(CurrencyUtils.formatSigned(t.getNominal(), true));
                tvAmount.setTextColor(itemView.getContext()
                        .getColor(R.color.income_green));
            } else {
                tvAmount.setText(CurrencyUtils.formatSigned(t.getNominal(), false));
                tvAmount.setTextColor(itemView.getContext()
                        .getColor(R.color.expense_red));
            }
        }
    }
}
