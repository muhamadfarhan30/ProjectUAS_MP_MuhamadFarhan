package id.mfarhan.project_uas.data;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import id.mfarhan.project_uas.model.Transaction;

public class TransactionManager {

    private static final String TAG       = "TransactionManager";
    private static final String FILE_NAME = "transactions.json";

    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private static final SimpleDateFormat TIME_FORMAT =
            new SimpleDateFormat("HH:mm", Locale.getDefault());

    private final Context context;
    private final Gson gson;

    public TransactionManager(Context context) {
        this.context = context.getApplicationContext();
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    public List<Transaction> getAll() {
        File file = getFile();
        if (!file.exists()) return new ArrayList<>();

        try (FileReader reader = new FileReader(file)) {
            Type listType = new TypeToken<List<Transaction>>() {}.getType();
            List<Transaction> list = gson.fromJson(reader, listType);
            return list != null ? list : new ArrayList<>();
        } catch (IOException e) {
            Log.e(TAG, "Gagal membaca transaksi", e);
            return new ArrayList<>();
        }
    }

    public List<Transaction> getToday() {
        String today = DATE_FORMAT.format(new Date());
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : getAll()) {
            if (today.equals(t.getTanggal())) result.add(t);
        }
        return result;
    }

    public List<Transaction> getThisWeek() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -7);
        String weekAgo = DATE_FORMAT.format(cal.getTime());
        String today = DATE_FORMAT.format(new Date());

        List<Transaction> result = new ArrayList<>();
        for (Transaction t : getAll()) {
            String tgl = t.getTanggal();
            if (tgl != null && tgl.compareTo(weekAgo) >= 0 && tgl.compareTo(today) <= 0) {
                result.add(t);
            }
        }
        return result;
    }

    public List<Transaction> getThisMonth() {
        String yearMonth = new SimpleDateFormat("yyyy-MM", Locale.getDefault())
                .format(new Date());
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : getAll()) {
            if (t.getTanggal() != null && t.getTanggal().startsWith(yearMonth)) {
                result.add(t);
            }
        }
        return result;
    }

    public List<Transaction> getRecent(int n) {
        List<Transaction> all = getAll();
        int size = all.size();
        if (size <= n) return new ArrayList<>(all);
        return new ArrayList<>(all.subList(size - n, size));
    }

    public Transaction getLast() {
        List<Transaction> all = getAll();
        if (all.isEmpty()) return null;
        return all.get(all.size() - 1);
    }

    public boolean add(Transaction transaction) {
        List<Transaction> all = getAll();

        transaction.setId(System.currentTimeMillis());

        if (transaction.getTanggal() == null || transaction.getTanggal().isEmpty()) {
            transaction.setTanggal(DATE_FORMAT.format(new Date()));
        }
        if (transaction.getWaktu() == null || transaction.getWaktu().isEmpty()) {
            transaction.setWaktu(TIME_FORMAT.format(new Date()));
        }

        all.add(transaction);
        return saveAll(all);
    }

    public boolean deleteById(long id) {
        List<Transaction> all = getAll();
        boolean removed = all.removeIf(t -> t.getId() == id);
        if (removed) return saveAll(all);
        return false;
    }

    public boolean deleteLast() {
        List<Transaction> all = getAll();
        if (all.isEmpty()) return false;
        all.remove(all.size() - 1);
        return saveAll(all);
    }

    public long getTotalSaldo() {
        long saldo = 0;
        for (Transaction t : getAll()) {
            if (t.isPemasukan()) saldo += t.getNominal();
            else saldo -= t.getNominal();
        }
        return saldo;
    }

    public long getTotalPemasukanBulanIni() {
        long total = 0;
        for (Transaction t : getThisMonth()) {
            if (t.isPemasukan()) total += t.getNominal();
        }
        return total;
    }

    public long getTotalPengeluaranBulanIni() {
        long total = 0;
        for (Transaction t : getThisMonth()) {
            if (!t.isPemasukan()) total += t.getNominal();
        }
        return total;
    }

    public long getTotalPengeluaranHariIni() {
        long total = 0;
        for (Transaction t : getToday()) {
            if (!t.isPemasukan()) total += t.getNominal();
        }
        return total;
    }

    public long getTotalPemasukanHariIni() {
        long total = 0;
        for (Transaction t : getToday()) {
            if (t.isPemasukan()) total += t.getNominal();
        }
        return total;
    }

    private boolean saveAll(List<Transaction> list) {
        try (FileWriter writer = new FileWriter(getFile())) {
            gson.toJson(list, writer);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Gagal menyimpan transaksi", e);
            return false;
        }
    }

    private File getFile() {
        return new File(context.getFilesDir(), FILE_NAME);
    }
}
