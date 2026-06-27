package id.mfarhan.project_uas.model;

import id.mfarhan.project_uas.R;

public class Transaction {

    private long id;
    private String jenis;       
    private long nominal;       
    private String kategori;    
    private String deskripsi;
    private String tanggal;     
    private String waktu;       

    public static final String JENIS_PEMASUKAN   = "Pemasukan";
    public static final String JENIS_PENGELUARAN = "Pengeluaran";

    public static final String KATEGORI_MAKANAN      = "Makanan";
    public static final String KATEGORI_TRANSPORTASI = "Transportasi";
    public static final String KATEGORI_BELANJA      = "Belanja";
    public static final String KATEGORI_TAGIHAN      = "Tagihan";
    public static final String KATEGORI_KESEHATAN    = "Kesehatan";
    public static final String KATEGORI_PENDIDIKAN   = "Pendidikan";
    public static final String KATEGORI_HIBURAN      = "Hiburan";
    public static final String KATEGORI_LAINNYA      = "Lainnya";

    public Transaction() {}

    public Transaction(long id, String jenis, long nominal, String kategori,
                       String deskripsi, String tanggal, String waktu) {
        this.id = id;
        this.jenis = jenis;
        this.nominal = nominal;
        this.kategori = kategori;
        this.deskripsi = deskripsi;
        this.tanggal = tanggal;
        this.waktu = waktu;
    }

    public long getId()          { return id; }
    public String getJenis()     { return jenis; }
    public long getNominal()     { return nominal; }
    public String getKategori()  { return kategori; }
    public String getDeskripsi() { return deskripsi; }
    public String getTanggal()   { return tanggal; }
    public String getWaktu()     { return waktu; }

    public void setId(long id)               { this.id = id; }
    public void setJenis(String jenis)       { this.jenis = jenis; }
    public void setNominal(long nominal)     { this.nominal = nominal; }
    public void setKategori(String kategori) { this.kategori = kategori; }
    public void setDeskripsi(String deskripsi) { this.deskripsi = deskripsi; }
    public void setTanggal(String tanggal)   { this.tanggal = tanggal; }
    public void setWaktu(String waktu)       { this.waktu = waktu; }

    public boolean isPemasukan() {
        return JENIS_PEMASUKAN.equalsIgnoreCase(jenis);
    }

    public int getKategoriIconRes() {
        if (kategori == null) return R.drawable.ic_other;
        switch (kategori) {
            case KATEGORI_MAKANAN:      return R.drawable.ic_food;
            case KATEGORI_TRANSPORTASI: return R.drawable.ic_car;
            case KATEGORI_BELANJA:      return R.drawable.ic_shopping;
            case KATEGORI_TAGIHAN:      return R.drawable.ic_receipt;
            case KATEGORI_KESEHATAN:    return R.drawable.ic_health;
            case KATEGORI_PENDIDIKAN:   return R.drawable.ic_education;
            case KATEGORI_HIBURAN:      return R.drawable.ic_entertainment;
            default:                    return R.drawable.ic_other;
        }
    }

    @Override
    public String toString() {
        return "Transaction{id=" + id + ", jenis=" + jenis
                + ", nominal=" + nominal + ", kategori=" + kategori
                + ", deskripsi=" + deskripsi + ", tanggal=" + tanggal
                + ", waktu=" + waktu + "}";
    }
}
