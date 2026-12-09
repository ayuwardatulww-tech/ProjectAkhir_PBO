package id.ac.polinema.frontend;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import id.ac.polinema.backend.DBHelper;
import org.json.JSONArray;
import org.json.JSONObject;

public class form_dashboard {

    private static final Color BIRU = new Color(11, 76, 255);
    private static final Color KUNING = new Color(255, 230, 0);
    private static final Color HITAM = new Color(8, 8, 10);
    private static final Color TEKS = new Color(17, 24, 39);
    private static final Color ABU = new Color(107, 114, 128);
    private static final Color ABU_MUDA = new Color(243, 244, 246);
    private static final Color GARIS = new Color(229, 231, 235);
    private static final String FONT = pilihFont();

    private static final List<Layanan> layanan = new ArrayList<>();
    private static JPanel serviceGrid;
    private static JTextField txtCari;
    private static JLabel lblInfo;
    private static final JLabel[] judulRingkasan = new JLabel[3];
    private static final JLabel[] subRingkasan = new JLabel[3];
    private static final JLabel[] kananRingkasan = new JLabel[3];
    private static Tombol btnSemua, btnAktif, btnNon, btnGrid, btnList;
    private static String status = "Semua";
    private static boolean modeGrid = true;
    private static boolean sedangMemuat = false;
    private static JFrame jendelaUtama;
    private static int kolomTerakhir = 3;

    private static final class Layanan {
        String id, nama, harga, durasi, deskripsi;
        boolean aktif, tampilPublik;
        BufferedImage foto;
    }

    public static void main(String[] args) {
        form_login.requireLogin(form_dashboard::buka);
    }

    // ===================== WINDOW =====================

    public static void buka() {
        JFrame frame = new JFrame("SIMASIF - Dashboard");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(900, 560));
        frame.setSize(1000, 700);
        frame.setLocationRelativeTo(null);
        muatDiLayar(frame);
        jendelaUtama = frame;
        status = "Semua";
        modeGrid = true;

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        frame.setContentPane(root);
        root.add(buatSidebar(frame), BorderLayout.WEST);

        HalamanScroll halaman = new HalamanScroll();
        halaman.setBackground(Color.WHITE);
        halaman.setBorder(BorderFactory.createEmptyBorder(26, 28, 24, 28));
        halaman.setLayout(new BoxLayout(halaman, BoxLayout.Y_AXIS));

        tambah(halaman, label("Manajemen Katalog Layanan Foto Studio", Font.BOLD, 26, TEKS), 6);
        tambah(halaman, label("<html>Kelola daftar layanan pemotretan, penyesuaian harga, deskripsi layanan,<br>"
                + "serta sinkronisasi katalog publik pelanggan.</html>", Font.PLAIN, 14, TEKS), 18);

        JPanel ringkasan = transparan(new GridLayout(1, 3, 18, 0));
        ringkasan.add(buatKartuRingkasan(0, "antena"));
        ringkasan.add(buatKartuRingkasan(1, "naik"));
        ringkasan.add(buatKartuRingkasan(2, "turun"));
        tambah(halaman, ringkasan, 18);

        tambah(halaman, buatToolbar(), 24);
        tambah(halaman, buatJudulDaftar(frame), 18);

        serviceGrid = transparan(new GridBagLayout());
        serviceGrid.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                // jendela sempit memakai 2 kolom agar tombol pada kartu tidak terpotong
                if (modeGrid && (serviceGrid.getWidth() < 900 ? 2 : 3) != kolomTerakhir) {
                    renderCards();
                }
            }
        });
        tambah(halaman, serviceGrid, 8);

        lblInfo = label("Memuat layanan...", Font.PLAIN, 11, ABU);
        tambah(halaman, lblInfo, 0);

        JScrollPane scroll = new JScrollPane(halaman);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        root.add(scroll, BorderLayout.CENTER);

        frame.addWindowListener(new WindowAdapter() {
            private boolean gagal = false;

            @Override
            public void windowActivated(WindowEvent e) {
                // setelah gagal, jangan muat ulang saat dialog error ditutup (mencegah dialog berulang)
                if (gagal) {
                    gagal = false;
                    return;
                }
                if (!sedangMemuat) {
                    sedangMemuat = true;
                    gagal = !muatLayanan(frame);
                    sedangMemuat = false;
                }
            }
        });

        frame.setVisible(true);
    }

    // ===================== NAVIGASI =====================

    /** Membuka halaman lain, menambahkan tombol Kembali, lalu menyembunyikan dashboard. */
    private static void bukaHalaman(Runnable pembuka) {
        List<Window> sebelum = new ArrayList<>();
        for (Window w : Window.getWindows()) {
            if (w.isShowing()) {
                sebelum.add(w);
            }
        }
        Runnable pasang = () -> {
            for (Window w : Window.getWindows()) {
                if (w.isShowing() && !sebelum.contains(w) && w instanceof RootPaneContainer
                        && !(w instanceof JDialog && ((JDialog) w).getContentPane().getComponentCount() == 1
                        && ((JDialog) w).getContentPane().getComponent(0) instanceof JOptionPane)) {
                    pasangTombolKembali(w);
                }
            }
        };
        SwingUtilities.invokeLater(pasang); // untuk halaman berupa dialog modal
        pembuka.run();
        SwingUtilities.invokeLater(pasang);
    }

    private static void pasangTombolKembali(Window halaman) {
        JRootPane akar = ((RootPaneContainer) halaman).getRootPane();
        if (akar.getClientProperty("tombolKembali") != null) {
            return;
        }
        akar.putClientProperty("tombolKembali", Boolean.TRUE);

        Tombol kembali = new Tombol("Kembali", new Ikon("kembali", 13, Color.WHITE), BIRU, Color.WHITE, 10);
        kembali.setFont(font(Font.BOLD, 12));
        kembali.setPreferredSize(new Dimension(110, 32));
        kembali.addActionListener(e -> halaman.dispose());

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, GARIS));
        bar.add(kembali);

        JPanel bungkus = new JPanel(new BorderLayout());
        Container isiLama = akar.getContentPane();
        bungkus.add(bar, BorderLayout.NORTH);
        bungkus.add(isiLama, BorderLayout.CENTER);
        akar.setContentPane(bungkus);
        halaman.setSize(halaman.getWidth(), halaman.getHeight() + bar.getPreferredSize().height);
        muatDiLayar(halaman);
        halaman.validate();

        // tombol X juga hanya menutup halaman ini, bukan seluruh aplikasi
        if (halaman instanceof JFrame) {
            ((JFrame) halaman).setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        } else if (halaman instanceof JDialog) {
            ((JDialog) halaman).setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        }

        if (jendelaUtama != null) {
            jendelaUtama.setVisible(false);
        }
        halaman.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                tampilkanDashboard();
            }
        });
        // untuk halaman yang disembunyikan (bukan ditutup) oleh tombolnya sendiri
        halaman.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentHidden(ComponentEvent e) {
                tampilkanDashboard();
            }
        });
    }

    private static void tampilkanDashboard() {
        if (jendelaUtama != null && jendelaUtama.isDisplayable() && !jendelaUtama.isVisible()) {
            jendelaUtama.setVisible(true);
            jendelaUtama.toFront();
        }
    }

    /** Menjaga jendela tidak lebih besar dari layar (penting saat skala Windows 125% / 150%). */
    private static void muatDiLayar(Window w) {
        Rectangle layar = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int lebar = Math.min(w.getWidth(), layar.width);
        int tinggi = Math.min(w.getHeight(), layar.height);
        int x = Math.max(layar.x, Math.min(w.getX(), layar.x + layar.width - lebar));
        int y = Math.max(layar.y, Math.min(w.getY(), layar.y + layar.height - tinggi));
        w.setBounds(x, y, lebar, tinggi);
    }

    // ===================== DATA =====================
private static boolean muatLayanan(JFrame frame) {
    String sql = "SELECT id, nama, jenis_harga, harga_tunggal, "
            + "harga_pilihan, durasi, deskripsi, aktif, tampil_publik "
            + "FROM layanan ORDER BY nama";

    NumberFormat rupiah = NumberFormat.getInstance(Locale.forLanguageTag("id-ID"));
    List<Layanan> data = new ArrayList<>();

    try (Connection c = DBHelper.getConnection();
         PreparedStatement ps = c.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            Layanan item = new Layanan();

            item.id = rs.getString("id");
            item.nama = rs.getString("nama");

            boolean tunggal = "tunggal".equals(rs.getString("jenis_harga"));

            java.math.BigDecimal nilai;

            if (tunggal) {
                nilai = rs.getBigDecimal("harga_tunggal");
            } else {
                nilai = null;

                String hargaPilihan = rs.getString("harga_pilihan");

                if (hargaPilihan != null && !hargaPilihan.isEmpty()) {
                    JSONArray pilihan = new JSONArray(hargaPilihan);

                    for (int i = 0; i < pilihan.length(); i++) {
                        JSONObject kategori = pilihan.getJSONObject(i);
                        JSONArray daftarHarga = kategori.optJSONArray("pilihan");

                        if (daftarHarga != null) {
                            for (int j = 0; j < daftarHarga.length(); j++) {
                                int harga = daftarHarga.getJSONObject(j).optInt("harga", -1);

                                if (harga >= 0 && (nilai == null
                                        || harga < nilai.intValue())) {
                                    nilai = java.math.BigDecimal.valueOf(harga);
                                }
                            }
                        }
                    }
                }
            }

            item.harga = nilai == null ? "-"
                    : (tunggal ? "Rp" : "Mulai Rp")
                    + rupiah.format(nilai.longValue());

            String durasiJson = rs.getString("durasi");

            if (durasiJson != null && !durasiJson.isEmpty()) {
                JSONObject durasi = new JSONObject(durasiJson);
                item.durasi = durasi.optInt("nilai") + " "
                + durasi.optString("satuan");
            } else {
                item.durasi = "-";
            }

            item.deskripsi = rs.getString("deskripsi");
            item.aktif = rs.getBoolean("aktif");
            item.tampilPublik = rs.getBoolean("tampil_publik");
            item.foto = muatFoto(item.nama);

            data.add(item);
        }

        layanan.clear();
        layanan.addAll(data);
        perbaruiRingkasan();
        renderCards();

        return true;

    } catch (Exception ex) {
        ex.printStackTrace();

        lblInfo.setText("Gagal memuat layanan.");

        JOptionPane.showMessageDialog(
                frame,
                "Gagal memuat layanan: " + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
        );

        return false;
    }
}

    private static boolean simpanTampilPublik(String id, boolean tampil) {
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE layanan SET tampil_publik = ? WHERE id = ?")) {
            ps.setBoolean(1, tampil);
            ps.setString(2, id);
            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(serviceGrid, "Gagal menyimpan: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    /** Foto dibaca dari folder "images", contoh: "Self Studio" -> images/self_studio.jpg */
    private static BufferedImage muatFoto(String nama) {
        String dasar = "images/" + nama.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        for (String ext : new String[]{".jpg", ".jpeg", ".png"}) {
            File f = new File(dasar + ext);
            if (f.isFile()) {
                try {
                    return ImageIO.read(f);
                } catch (java.io.IOException ex) {
                    ex.printStackTrace();
                }
            }
        }
        return null;
    }

    private static void perbaruiRingkasan() {
        int total = layanan.size();
        int aktif = (int) layanan.stream().filter(i -> i.aktif).count();
        int publik = (int) layanan.stream().filter(i -> i.tampilPublik).count();

        isiRingkasan(0, aktif + " Layanan", "Total Layanan Aktif", total + " Layanan");
        isiRingkasan(1, publik + " Layanan", "Tampil di Publik", persen(publik, total) + " Total Layanan");
        isiRingkasan(2, (total - aktif) + " Layanan", "Layanan Nonaktif",
                persen(total - aktif, total) + " Total Layanan");

        btnSemua.setText("Semua " + total);
        btnAktif.setText("Aktif " + aktif);
        btnNon.setText("Non " + (total - aktif));
    }

    private static void isiRingkasan(int i, String judul, String sub, String kanan) {
        judulRingkasan[i].setText(judul);
        subRingkasan[i].setText(sub);
        kananRingkasan[i].setText(kanan);
    }

    private static String persen(int bagian, int total) {
        return (total == 0 ? 0 : Math.round(bagian * 100f / total)) + "%";
    }

    // ===================== KARTU LAYANAN =====================

    private static void renderCards() {
        serviceGrid.removeAll();
        String kunci = txtCari.getText().trim().toLowerCase(Locale.ROOT);
        List<Layanan> hasil = new ArrayList<>();
        for (Layanan i : layanan) {
            boolean cocokStatus = "Semua".equals(status) || ("Aktif".equals(status) == i.aktif);
            boolean cocokCari = i.nama.toLowerCase(Locale.ROOT).contains(kunci);
            if (cocokStatus && cocokCari) {
                hasil.add(i);
            }
        }

        int lebar = serviceGrid.getWidth();
        int kolom = !modeGrid ? 1 : (lebar > 0 && lebar < 900 ? 2 : 3);
        kolomTerakhir = kolom;
        int jumlahSel = Math.max(hasil.size(), kolom);
        for (int n = 0; n < jumlahSel; n++) {
            GridBagConstraints g = new GridBagConstraints();
            g.gridx = n % kolom;
            g.gridy = n / kolom;
            g.weightx = 1;
            g.fill = GridBagConstraints.BOTH;
            g.anchor = GridBagConstraints.NORTH;
            g.insets = new Insets(0, g.gridx == 0 ? 0 : 9, 22, g.gridx == kolom - 1 ? 0 : 9);
            JComponent isi = n < hasil.size() ? buatKartuLayanan(hasil.get(n)) : transparan(new BorderLayout());
            // lebar preferensi disamakan supaya ketiga kolom selalu sama lebar
            isi.setPreferredSize(new Dimension(10, isi.getPreferredSize().height));
            isi.setMinimumSize(isi.getPreferredSize());
            serviceGrid.add(isi, g);
        }

        lblInfo.setText(hasil.isEmpty() ? "Tidak ada layanan yang cocok."
                : hasil.size() + " layanan ditemukan");
        serviceGrid.revalidate();
        serviceGrid.repaint();
    }

    private static JPanel buatKartuLayanan(Layanan item) {
        Kartu card = new Kartu(16, Color.WHITE, GARIS);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        card.add(new Banner(item), BorderLayout.NORTH);

        JPanel isi = transparan(null);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(14, 12, 12, 12));

        JPanel judul = transparan(new BorderLayout(8, 0));
        JLabel nama = label(item.nama, Font.BOLD, 19, TEKS);
        nama.setToolTipText(item.nama);
        judul.add(nama, BorderLayout.CENTER);
        judul.add(label(item.harga, Font.BOLD, 14, TEKS), BorderLayout.EAST);
        tambah(isi, judul, 8);

        // "Hasil" dan "Maks. orang" belum punya kolom di query, jadi ditampilkan "-"
        JPanel info = transparan(new BorderLayout(4, 0));
        info.add(labelIkon("jam", item.durasi), BorderLayout.WEST);
        JLabel hasilLbl = labelIkon("pasir", "Hasil -");
        hasilLbl.setHorizontalAlignment(SwingConstants.CENTER);
        info.add(hasilLbl, BorderLayout.CENTER);
        info.add(labelIkon("orang", "Maks. - orang"), BorderLayout.EAST);
        tambah(isi, info, 10);

        // setiap baris pada deskripsi menjadi satu poin (maksimal 3)
        List<String> poin = new ArrayList<>();
        if (item.deskripsi != null) {
            Arrays.stream(item.deskripsi.split("\\r?\\n|;")).map(String::trim)
                    .filter(s -> !s.isEmpty()).limit(3).forEach(poin::add);
        }
        if (poin.isEmpty()) {
            poin.add("Belum ada deskripsi layanan.");
        }
        for (int i = 0; i < 3; i++) {
            Kartu baris = new Kartu(6, i < poin.size() ? ABU_MUDA : Color.WHITE, null);
            baris.setLayout(new BorderLayout());
            baris.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            JLabel t = label(i < poin.size() ? poin.get(i) : " ", Font.PLAIN, 11, TEKS);
            if (i < poin.size()) {
                t.setToolTipText(poin.get(i));
            }
            baris.add(t);
            baris.setPreferredSize(new Dimension(10, 25));
            tambah(isi, baris, 4);
        }
        isi.add(Box.createVerticalStrut(4));

        Kartu publik = new Kartu(10, BIRU, null);
        publik.setLayout(new BorderLayout(6, 0));
        publik.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        publik.add(label("Tampilkan Pada Layanan Publik", Font.BOLD, 11, Color.WHITE), BorderLayout.CENTER);
        Saklar saklar = new Saklar(item.tampilPublik);
        saklar.addActionListener(e -> {
            if (simpanTampilPublik(item.id, saklar.isSelected())) {
                item.tampilPublik = saklar.isSelected();
                perbaruiRingkasan();
            } else {
                saklar.setSelected(item.tampilPublik);
            }
        });
        publik.add(saklar, BorderLayout.EAST);
        tambah(isi, publik, 8);

        JPanel aksi = transparan(new BorderLayout(5, 0));
        JPanel kiri = transparan(new FlowLayout(FlowLayout.LEFT, 0, 0));
        Tombol addOn = tombolKecil("Add On", "plus_kotak");
        Tombol gallery = tombolKecil("Gallery", "gambar");
        Tombol hapus = tombolKecil("", "sampah");
        hapus.setToolTipText("Hapus layanan");
        for (Tombol t : new Tombol[]{addOn, gallery, hapus}) {
            t.addActionListener(e -> bukaHalaman(form_Kelola_Layanan::buka));
            kiri.add(t);
            kiri.add(Box.createHorizontalStrut(5));
        }
        Tombol edit = new Tombol("Edit Detail & Harga", null, KUNING, HITAM, 10);
        edit.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
        edit.setFont(font(Font.BOLD, 11));
        edit.addActionListener(e -> bukaHalaman(form_Kelola_Layanan::buka));
        aksi.add(kiri, BorderLayout.WEST);
        aksi.add(edit, BorderLayout.CENTER);
        tambah(isi, aksi, 0);

        card.add(isi, BorderLayout.CENTER);
        return card;
    }

    private static Tombol tombolKecil(String teks, String ikon) {
        Tombol t = new Tombol(teks, new Ikon(ikon, 11, Color.WHITE), HITAM, Color.WHITE, 10);
        t.setFont(font(Font.BOLD, 11));
        t.setIconTextGap(4);
        t.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        t.setPreferredSize(new Dimension(t.getPreferredSize().width, 29));
        return t;
    }

    // ===================== BAGIAN ATAS =====================

    private static JPanel buatKartuRingkasan(int i, String ikon) {
        Kartu card = new Kartu(16, Color.WHITE, KUNING);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));

        JPanel atas = transparan(new BorderLayout());
        atas.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 14));
        Color warna = "naik".equals(ikon) ? new Color(34, 197, 94)
                : "turun".equals(ikon) ? new Color(239, 68, 68) : HITAM;
        JLabel gambar = new JLabel(new Ikon(ikon, 24, warna));
        gambar.setHorizontalAlignment(SwingConstants.RIGHT);
        atas.add(gambar, BorderLayout.NORTH);
        judulRingkasan[i] = label("0 Layanan", Font.BOLD, 19, TEKS);
        subRingkasan[i] = label(" ", Font.PLAIN, 11, TEKS);
        JPanel teks = transparan(new GridLayout(0, 1));
        teks.add(judulRingkasan[i]);
        teks.add(subRingkasan[i]);
        atas.add(teks, BorderLayout.SOUTH);

        Kartu bawah = new Kartu(14, KUNING, null);
        bawah.rataAtas = true;
        bawah.setLayout(new BorderLayout());
        bawah.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        bawah.setPreferredSize(new Dimension(10, 46));
        bawah.add(label(i == 0 ? "<html>Keseluruhan<br>Layanan</html>" : "Persentase", Font.PLAIN, 11, TEKS),
                BorderLayout.WEST);
        kananRingkasan[i] = label(" ", Font.PLAIN, 11, TEKS);
        bawah.add(kananRingkasan[i], BorderLayout.EAST);

        card.add(atas, BorderLayout.CENTER);
        card.add(bawah, BorderLayout.SOUTH);
        return card;
    }

    private static JPanel buatToolbar() {
        Kartu bar = new Kartu(14, Color.WHITE, GARIS);
        bar.setLayout(new BorderLayout(10, 0));
        bar.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        Kartu kotakCari = new Kartu(8, ABU_MUDA, GARIS);
        kotakCari.setLayout(new BorderLayout(8, 0));
        kotakCari.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
        kotakCari.add(new JLabel(new Ikon("cari", 17, new Color(55, 65, 81))), BorderLayout.WEST);
        txtCari = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    Graphics2D g2 = halus(g);
                    g2.setColor(new Color(156, 163, 175));
                    g2.setFont(getFont());
                    g2.drawString("Cari nama layanan....", 0,
                            (getHeight() + g2.getFontMetrics().getAscent()) / 2 - 2);
                    g2.dispose();
                }
            }
        };
        txtCari.setFont(font(Font.PLAIN, 12));
        txtCari.setOpaque(false);
        txtCari.setBorder(null);
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { renderCards(); }
            public void removeUpdate(DocumentEvent e) { renderCards(); }
            public void changedUpdate(DocumentEvent e) { renderCards(); }
        });
        kotakCari.add(txtCari, BorderLayout.CENTER);
        bar.add(kotakCari, BorderLayout.CENTER);

        JPanel kanan = transparan(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnSemua = tombolFilter("Semua 0", "Semua", 86);
        btnAktif = tombolFilter("Aktif 0", "Aktif", 74);
        btnNon = tombolFilter("Non 0", "Nonaktif", 70);
        btnSemua.garis = KUNING;
        for (Tombol t : new Tombol[]{btnSemua, btnAktif, btnNon}) {
            kanan.add(t);
            kanan.add(Box.createHorizontalStrut(8));
        }
        kanan.add(Box.createHorizontalStrut(4));
        btnGrid = new Tombol("", new Ikon("grid", 16, Color.WHITE), HITAM, Color.WHITE, 6);
        btnList = new Tombol("", new Ikon("daftar", 16, Color.WHITE), new Color(209, 213, 219), Color.WHITE, 6);
        btnGrid.addActionListener(e -> gantiMode(true));
        btnList.addActionListener(e -> gantiMode(false));
        for (Tombol t : new Tombol[]{btnGrid, btnList}) {
            t.setPreferredSize(new Dimension(38, 36));
            kanan.add(t);
        }
        bar.add(kanan, BorderLayout.EAST);
        return bar;
    }

    private static Tombol tombolFilter(String teks, String nilai, int lebar) {
        boolean pilih = "Semua".equals(nilai);
        Tombol t = new Tombol(teks, null, pilih ? HITAM : new Color(66, 66, 66), Color.WHITE, 30);
        t.setFont(font(Font.BOLD, 11));
        t.setPreferredSize(new Dimension(lebar, 32));
        t.addActionListener(e -> {
            status = nilai;
            for (Tombol b : new Tombol[]{btnSemua, btnAktif, btnNon}) {
                b.warna = b == t ? HITAM : new Color(66, 66, 66);
                b.garis = b == t ? KUNING : null;
                b.repaint();
            }
            renderCards();
        });
        return t;
    }

    private static void gantiMode(boolean grid) {
        modeGrid = grid;
        btnGrid.warna = grid ? HITAM : new Color(209, 213, 219);
        btnList.warna = grid ? new Color(209, 213, 219) : HITAM;
        btnGrid.repaint();
        btnList.repaint();
        renderCards();
    }

    private static JPanel buatJudulDaftar(JFrame frame) {
        JPanel baris = transparan(new BorderLayout(8, 0));
        JPanel teks = transparan(new GridLayout(0, 1, 0, 4));
        teks.add(label("Daftar Layanan Studio", Font.BOLD, 21, TEKS));
        teks.add(label("Atur harga, durasi sesi, dan poin hasil layanan yang ditawarkan ke pelanggan.",
                Font.PLAIN, 12, TEKS));
        baris.add(teks, BorderLayout.WEST);

        JPanel tombol = transparan(new GridLayout(2, 1, 0, 8));
        Tombol preview = new Tombol("Preview Halaman Publik", new Ikon("mata", 13, Color.WHITE), HITAM,
                Color.WHITE, 30);
        preview.addActionListener(e -> {
            StringBuilder s = new StringBuilder("Layanan yang tampil di halaman publik:\n\n");
            layanan.stream().filter(i -> i.tampilPublik)
                    .forEach(i -> s.append("- ").append(i.nama).append("  (").append(i.harga).append(")\n"));
            JOptionPane.showMessageDialog(frame, s.toString(), "Preview Halaman Publik",
                    JOptionPane.PLAIN_MESSAGE);
        });
        Tombol baru = new Tombol("Tambah Layanan", new Ikon("plus", 12, HITAM), KUNING, HITAM, 30);
        baru.addActionListener(e -> bukaHalaman(form_Kelola_Layanan::buka));
        for (Tombol t : new Tombol[]{preview, baru}) {
            t.setFont(font(Font.BOLD, 11));
            t.setPreferredSize(new Dimension(220, 29));
            tombol.add(t);
        }
        baris.add(tombol, BorderLayout.EAST);
        return baris;
    }

    // ===================== SIDEBAR =====================

    private static JPanel buatSidebar(JFrame frame) {
        JPanel sidebar = new JPanel(new BorderLayout(0, 20)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = halus(g);
                g2.setPaint(new GradientPaint(0, 0, new Color(2, 57, 214),
                        0, getHeight(), new Color(72, 132, 255)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        sidebar.setPreferredSize(new Dimension(250, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(16, 4, 30, 4));

        JPanel kepala = transparan(new BorderLayout());
        kepala.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        JLabel logo = label("SIMASIF", Font.BOLD, 21, Color.WHITE);
        logo.setIcon(new Ikon("logo", 32, HITAM));
        logo.setIconTextGap(8);
        kepala.add(logo, BorderLayout.WEST);
        Tombol lipat = tombolPolos(new Ikon("panel", 18, Color.WHITE));
        kepala.add(lipat, BorderLayout.EAST);

        String username = LoginSession.getUsername();
        String nama = "Pegawai";
        if (username != null && !username.trim().isEmpty()) {
            String depan = username.trim().split("@")[0];
            if (!depan.isEmpty()) {
                nama = depan.substring(0, 1).toUpperCase(Locale.ROOT) + depan.substring(1);
            }
        }
        JPanel profil = transparan(null);
        profil.setLayout(new BoxLayout(profil, BoxLayout.Y_AXIS));
        profil.setBorder(BorderFactory.createEmptyBorder(30, 0, 8, 0));
        for (JLabel l : new JLabel[]{new JLabel(new Ikon("avatar", 100, BIRU)),
                label(nama, Font.BOLD, 18, Color.WHITE),
                label("Pegawai", Font.PLAIN, 10, new Color(219, 230, 255))}) {
            l.setAlignmentX(Component.CENTER_ALIGNMENT);
            profil.add(l);
            profil.add(Box.createVerticalStrut(l.getIcon() != null ? 14 : 2));
        }

        JPanel menu = transparan(new GridLayout(0, 1, 0, 8));
        for (String m : new String[]{"Layanan", "Pelanggan"}) {
            // halaman ini adalah katalog layanan, jadi menu "Layanan" yang disorot
            Tombol t = new Tombol(m, null, new Color(255, 255, 255, "Layanan".equals(m) ? 90 : 22),
                    Color.WHITE, 10);
            t.setFont(font(Font.PLAIN, 13));
            t.setHorizontalAlignment(SwingConstants.LEFT);
            t.setBorder(BorderFactory.createEmptyBorder(0, 34, 0, 8));
            t.setPreferredSize(new Dimension(10, 42));
            t.addActionListener(e -> {
                if ("Layanan".equals(m)) {
                    bukaHalaman(form_Kelola_Layanan::buka);
                } else {
                    bukaHalaman(form_kelola_pelanggan::buka);
                }
            });
            menu.add(t);
        }

        JPanel atas = transparan(new BorderLayout());
        atas.add(profil, BorderLayout.NORTH);
        atas.add(menu, BorderLayout.CENTER);
        JPanel tengah = transparan(new BorderLayout());
        tengah.add(atas, BorderLayout.NORTH);

        Tombol logout = tombolPolos(new Ikon("keluar", 20, Color.WHITE));
        logout.setText("Logout");
        logout.setFont(font(Font.PLAIN, 16));
        logout.setIconTextGap(12);
        logout.addActionListener(e -> {
            LoginSession.logout();
            frame.dispose();
            form_login.main(new String[0]);
        });

        lipat.addActionListener(e -> {
            boolean buka = !tengah.isVisible();
            tengah.setVisible(buka);
            logo.setVisible(buka);
            logout.setText(buka ? "Logout" : "");
            sidebar.setPreferredSize(new Dimension(buka ? 250 : 64, 0));
            sidebar.revalidate();
        });

        sidebar.add(kepala, BorderLayout.NORTH);
        JScrollPane gulir = new JScrollPane(tengah, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        gulir.setBorder(null);
        gulir.setOpaque(false);
        gulir.getViewport().setOpaque(false);
        gulir.getVerticalScrollBar().setPreferredSize(new Dimension(6, 0));
        gulir.getVerticalScrollBar().setUnitIncrement(16);
        sidebar.add(gulir, BorderLayout.CENTER);
        sidebar.add(logout, BorderLayout.SOUTH);
        return sidebar;
    }

    private static Tombol tombolPolos(Icon ikon) {
        return new Tombol("", ikon, new Color(0, 0, 0, 0), Color.WHITE, 8);
    }

    // ===================== HELPER =====================

    private static String pilihFont() {
        List<String> ada = Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        return ada.contains("Inter") ? "Inter" : "Segoe UI";
    }

    private static Font font(int gaya, int ukuran) {
        return new Font(FONT, gaya, ukuran);
    }

    private static JLabel label(String teks, int gaya, int ukuran, Color warna) {
        JLabel l = new JLabel(teks);
        l.setFont(font(gaya, ukuran));
        l.setForeground(warna);
        return l;
    }

    private static JLabel labelIkon(String ikon, String teks) {
        JLabel l = label(teks, Font.PLAIN, 10, TEKS);
        l.setIcon(new Ikon(ikon, 11, TEKS));
        l.setIconTextGap(3);
        return l;
    }

    private static JPanel transparan(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    /** Menambah komponen ke panel BoxLayout vertikal dengan lebar penuh. */
    private static void tambah(JPanel induk, JComponent anak, int jarakBawah) {
        JPanel bungkus = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        bungkus.setOpaque(false);
        bungkus.setAlignmentX(Component.LEFT_ALIGNMENT);
        bungkus.add(anak);
        induk.add(bungkus);
        induk.add(Box.createVerticalStrut(jarakBawah));
    }

    private static Graphics2D halus(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        return g2;
    }

    // ===================== KOMPONEN KUSTOM =====================

    /** Panel yang lebarnya selalu mengikuti jendela (hanya scroll vertikal). */
    private static final class HalamanScroll extends JPanel implements Scrollable {
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 20; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private static final class Kartu extends JPanel {
        private final int radius;
        private final Color isi, garis;
        private boolean rataAtas = false;

        private Kartu(int radius, Color isi, Color garis) {
            this.radius = radius;
            this.isi = isi;
            this.garis = garis;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = halus(g);
            int d = radius * 2;
            g2.setColor(isi);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, d, d);
            if (rataAtas) {
                g2.fillRect(0, 0, getWidth() - 1, radius);
            }
            if (garis != null) {
                g2.setColor(garis);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(0, 0, getWidth() - 2, getHeight() - 2, d, d);
            }
            g2.dispose();
        }
    }

    private static final class Tombol extends JButton {
        private Color warna;
        private Color garis;
        private final int radius;

        private Tombol(String teks, Icon ikon, Color warna, Color teksWarna, int radius) {
            super(teks, ikon);
            this.warna = warna;
            this.radius = radius;
            setForeground(teksWarna);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = halus(g);
            g2.setColor(warna);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            if (garis != null) {
                g2.setColor(garis);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class Saklar extends JToggleButton {
        private Saklar(boolean aktif) {
            setSelected(aktif);
            setPreferredSize(new Dimension(50, 24));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = halus(g);
            g2.setColor(isSelected() ? Color.WHITE : new Color(156, 180, 240));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.setColor(HITAM);
            int d = getHeight() - 6;
            g2.fillOval(isSelected() ? getWidth() - d - 3 : 3, 3, d, d);
            g2.dispose();
        }
    }

    /** Foto layanan dengan sudut atas membulat; jika foto tidak ada, tampil inisial. */
    private static final class Banner extends JComponent {
        private final Layanan item;

        private Banner(Layanan item) {
            this.item = item;
            setPreferredSize(new Dimension(10, 180));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = halus(g);
            int w = getWidth(), h = getHeight();
            Area bentuk = new Area(new RoundRectangle2D.Float(0, 0, w, h + 30, 30, 30));
            bentuk.intersect(new Area(new Rectangle(0, 0, w, h)));
            g2.clip(bentuk);
            g2.setColor(new Color(224, 224, 226));
            g2.fillRect(0, 0, w, h);
            if (item.foto != null) {
                double s = Math.max(w / (double) item.foto.getWidth(), h / (double) item.foto.getHeight());
                int fw = (int) Math.ceil(item.foto.getWidth() * s);
                int fh = (int) Math.ceil(item.foto.getHeight() * s);
                g2.drawImage(item.foto, (w - fw) / 2, (h - fh) / 2, fw, fh, null);
            } else {
                g2.setColor(BIRU);
                g2.setFont(font(Font.BOLD, 48));
                String s = item.nama.isEmpty() ? "?" : item.nama.substring(0, 1).toUpperCase(Locale.ROOT);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(s, (w - fm.stringWidth(s)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.dispose();
        }
    }

    /** Ikon digambar langsung dengan Java2D, jadi tidak perlu file gambar. */
    private static final class Ikon implements Icon {
        private final String jenis;
        private final int ukuran;
        private final Color warna;

        private Ikon(String jenis, int ukuran, Color warna) {
            this.jenis = jenis;
            this.ukuran = ukuran;
            this.warna = warna;
        }

        public int getIconWidth() { return ukuran; }
        public int getIconHeight() { return ukuran; }

        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = halus(g);
            g2.translate(x, y);
            g2.scale(ukuran / 24.0, ukuran / 24.0); // semua ikon digambar pada kanvas 24x24
            g2.setColor(warna);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (jenis) {
                case "cari": g2.drawOval(3, 3, 13, 13); g2.drawLine(15, 15, 21, 21); break;
                case "plus": g2.drawLine(12, 4, 12, 20); g2.drawLine(4, 12, 20, 12); break;
                case "plus_kotak": g2.drawRoundRect(2, 2, 20, 20, 5, 5);
                    g2.drawLine(12, 7, 12, 17); g2.drawLine(7, 12, 17, 12); break;
                case "gambar": g2.drawRoundRect(2, 3, 20, 18, 4, 4); g2.fillOval(6, 7, 4, 4);
                    g2.drawPolyline(new int[]{5, 11, 14, 17, 20}, new int[]{18, 13, 16, 12, 16}, 5); break;
                case "sampah": g2.drawLine(3, 6, 21, 6); g2.drawLine(9, 3, 15, 3);
                    g2.drawRoundRect(6, 6, 12, 16, 3, 3); g2.drawLine(10, 11, 10, 17);
                    g2.drawLine(14, 11, 14, 17); break;
                case "jam": g2.drawOval(2, 2, 20, 20); g2.drawPolyline(new int[]{12, 12, 16},
                        new int[]{7, 12, 14}, 3); break;
                case "pasir": g2.drawLine(5, 2, 19, 2); g2.drawLine(5, 22, 19, 22);
                    g2.drawPolygon(new int[]{7, 17, 7, 17}, new int[]{3, 3, 21, 21}, 4); break;
                case "orang": g2.fillOval(8, 3, 8, 8); g2.fillArc(5, 12, 14, 18, 0, 180);
                    g2.fillOval(0, 7, 6, 6); g2.fillOval(18, 7, 6, 6); break;
                case "mata": g2.drawArc(2, 5, 20, 18, 30, 120); g2.drawArc(2, 1, 20, 18, 210, 120);
                    g2.fillOval(9, 9, 6, 6); break;
                case "grid": for (int i = 0; i < 4; i++) g2.fillRect(3 + (i % 2) * 10, 3 + (i / 2) * 10, 8, 8); break;
                case "daftar": for (int i = 5; i <= 19; i += 7) g2.drawLine(4, i, 20, i); break;
                case "antena": g2.drawLine(12, 11, 12, 22); g2.fillOval(9, 6, 6, 6);
                    g2.drawArc(5, 3, 8, 12, 130, 100); g2.drawArc(11, 3, 8, 12, -50, 100);
                    g2.drawArc(1, 1, 10, 16, 130, 100); g2.drawArc(13, 1, 10, 16, -50, 100); break;
                case "naik": g2.drawPolyline(new int[]{2, 9, 13, 21}, new int[]{18, 10, 14, 6}, 4);
                    g2.drawPolyline(new int[]{15, 22, 22}, new int[]{5, 5, 12}, 3); break;
                case "turun": g2.drawPolyline(new int[]{2, 9, 13, 21}, new int[]{6, 14, 10, 18}, 4);
                    g2.drawPolyline(new int[]{15, 22, 22}, new int[]{19, 19, 12}, 3); break;
                case "logo": g2.fillRoundRect(0, 0, 24, 24, 7, 7); g2.setColor(Color.WHITE);
                    g2.fillArc(4, 4, 16, 16, 20, 160); g2.fillArc(4, 4, 16, 16, 200, 160); break;
                case "panel": g2.fillRoundRect(3, 3, 18, 18, 7, 7); g2.setColor(BIRU);
                    g2.fillRect(11, 6, 7, 12); break;
                case "avatar": g2.setColor(Color.WHITE); g2.fill(new Ellipse2D.Float(0, 0, 24, 24));
                    g2.setColor(warna); g2.fill(new Ellipse2D.Float(9.3f, 6, 5.4f, 5.4f));
                    g2.fill(new RoundRectangle2D.Float(7.2f, 12.6f, 9.6f, 4.8f, 4, 4)); break;
                case "kembali": g2.drawLine(4, 12, 21, 12);
                    g2.drawPolyline(new int[]{11, 4, 11}, new int[]{5, 12, 19}, 3); break;
                case "keluar": g2.drawPolyline(new int[]{14, 21, 21, 14}, new int[]{3, 3, 21, 21}, 4);
                    g2.drawLine(3, 12, 14, 12); g2.drawPolyline(new int[]{8, 3, 8}, new int[]{7, 12, 17}, 3); break;
                default: break;
            }
            g2.dispose();
        }
    }
}