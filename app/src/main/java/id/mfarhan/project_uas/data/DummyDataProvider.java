package id.mfarhan.project_uas.data;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import id.mfarhan.project_uas.model.Transaction;

public class DummyDataProvider {

    private DummyDataProvider() {}

    public static void populate(TransactionManager manager) {
        
        List<Transaction> existing = manager.getAll();
        if (!existing.isEmpty()) return;

        SimpleDateFormat dateFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());

        Calendar cal = Calendar.getInstance();

        add(manager, Transaction.JENIS_PEMASUKAN,  3_500_000, Transaction.KATEGORI_LAINNYA,
                "Gaji Bulan Juni", today(cal, 0), "09:00");
        add(manager, Transaction.JENIS_PENGELUARAN, 50_000, Transaction.KATEGORI_MAKANAN,
                "Nasi Goreng", today(cal, 0), "12:30");
        add(manager, Transaction.JENIS_PENGELUARAN, 15_000, Transaction.KATEGORI_TRANSPORTASI,
                "Ojek Online", today(cal, 0), "13:00");

        add(manager, Transaction.JENIS_PENGELUARAN, 85_000, Transaction.KATEGORI_BELANJA,
                "Belanja Supermarket", today(cal, -1), "18:00");
        add(manager, Transaction.JENIS_PENGELUARAN, 35_000, Transaction.KATEGORI_MAKANAN,
                "Bakso", today(cal, -1), "11:30");
        add(manager, Transaction.JENIS_PEMASUKAN,   200_000, Transaction.KATEGORI_LAINNYA,
                "Transfer dari Keluarga", today(cal, -1), "15:00");

        add(manager, Transaction.JENIS_PENGELUARAN, 120_000, Transaction.KATEGORI_KESEHATAN,
                "Obat-obatan Apotek", today(cal, -3), "10:00");
        add(manager, Transaction.JENIS_PENGELUARAN, 25_000, Transaction.KATEGORI_MAKANAN,
                "Kopi dan Snack", today(cal, -3), "09:00");

        add(manager, Transaction.JENIS_PENGELUARAN, 150_000, Transaction.KATEGORI_TAGIHAN,
                "Tagihan Listrik", today(cal, -5), "11:00");
        add(manager, Transaction.JENIS_PENGELUARAN, 50_000, Transaction.KATEGORI_TAGIHAN,
                "Tagihan Internet", today(cal, -5), "11:05");
        add(manager, Transaction.JENIS_PENGELUARAN, 45_000, Transaction.KATEGORI_TRANSPORTASI,
                "BBM Motor", today(cal, -5), "17:00");

        add(manager, Transaction.JENIS_PENGELUARAN, 75_000, Transaction.KATEGORI_HIBURAN,
                "Bioskop", today(cal, -8), "19:00");
        add(manager, Transaction.JENIS_PENGELUARAN, 30_000, Transaction.KATEGORI_MAKANAN,
                "Makan Malam Bersama", today(cal, -8), "20:00");

        add(manager, Transaction.JENIS_PEMASUKAN,  500_000, Transaction.KATEGORI_LAINNYA,
                "Freelance Project", today(cal, -12), "10:00");
        add(manager, Transaction.JENIS_PENGELUARAN, 200_000, Transaction.KATEGORI_PENDIDIKAN,
                "Beli Buku Kuliah", today(cal, -12), "14:00");
    }

    private static void add(TransactionManager manager,
                             String jenis, long nominal, String kategori,
                             String deskripsi, String tanggal, String waktu) {
        Transaction t = new Transaction();
        t.setJenis(jenis);
        t.setNominal(nominal);
        t.setKategori(kategori);
        t.setDeskripsi(deskripsi);
        t.setTanggal(tanggal);
        t.setWaktu(waktu);
        manager.add(t);
    }

    private static String today(Calendar cal, int offsetDays) {
        Calendar c = (Calendar) cal.clone();
        c.add(Calendar.DAY_OF_YEAR, offsetDays);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(c.getTime());
    }
}
