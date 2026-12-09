package id.ac.polinema.frontend;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import id.ac.polinema.backend.DBHelper;

public class form_kelola_pelanggan {

    // Warna tema
    private static final Color BIRU = new Color(0x2D62FF);
    private static final Color LATAR = new Color(0xF4F6FB);
    private static final Color GARIS = new Color(0xC5CBD9);
    private static final Color TEKS = new Color(0x1F2430);
    private static final Color ABU = new Color(0x6B7A90);
    private static final Color PANEL = new Color(0xF4F5FA);

    static DefaultTableModel model;
    static JTable tabel;
    static JFrame frame;
    static JTextField txtNama;
    static JTextField txtNomor;
    static JTextField txtCari;
    static JComboBox<String> cmbKategori;
    static JButton btnTambah;
    static JButton btnUbah;
    static JButton btnHapus;
    static JLabel lblInfo;
    static String selectedId = null; // id pelanggan baris yang sedang dipilih
    static boolean sedangMemuat = false; // true waktu tabel lagi diisi ulang

    // ambil koneksi ke database
    private static Connection conn() throws SQLException {
        return DBHelper.getConnection();
    }

    // nentuin status buat kolom "Status" di tabel
    // Aktif = punya pemesanan yang belum selesai, Baru = daftar <= 7 hari lalu, selain itu Nonaktif
    private static String tentukanStatus(int aktif, LocalDate daftar) {
        if (aktif > 0) {
            return "Aktif";
        }
        return daftar.isBefore(LocalDate.now().minusDays(7)) ? "Nonaktif" : "Baru";
    }

    // Ubah awalan +62 menjadi 0 supaya format tersimpan seragam (contoh: +62812... -> 0812...)
    private static String normalisasi(String nomor) {
        return nomor.startsWith("+62") ? "0" + nomor.substring(3) : nomor;
    }

    // cek input nama & nomor, pesan errornya muncul di dialog
    // Mengembalikan pesan error, atau null jika input valid
    private static String validasi(String nama, String nomorAsli) {
        if (nama.isEmpty() || nomorAsli.isEmpty()) {
            return "Nama dan Nomor Telepon harus diisi!";
        }
        if (!nama.matches("[\\p{L} .'-]{2,100}")) {
            return "Nama hanya boleh huruf (2-100 karakter)!";
        }
        if (!nomorAsli.matches("\\+?\\d+")) {
            return "Nomor Telepon hanya boleh angka (boleh diawali +62), tidak boleh huruf atau simbol lain!";
        }
        if (nomorAsli.startsWith("+") && !nomorAsli.startsWith("+62")) {
            return "Awalan nomor harus +62 atau 0!";
        }
        String nomor = normalisasi(nomorAsli);
        if (!nomor.startsWith("0") || nomor.startsWith("00")) {
            return "Nomor Telepon harus nomor Indonesia, diawali 0 atau +62!";
        }
        if (nomor.length() < 10) {
            return "Nomor Telepon kurang dari 10 digit!";
        }
        if (nomor.length() > 12) {
            return "Nomor Telepon lebih dari 12 digit!";
        }
        return null;
    }

    // Mengembalikan form ke keadaan awal (input kosong, tombol Ubah & Hapus mati)
    private static void resetForm() {
        txtNama.setText("");
        txtNomor.setText("");
        selectedId = null;
        tabel.clearSelection();
        btnTambah.setEnabled(true);
        btnUbah.setEnabled(false);
        btnHapus.setEnabled(false);
    }

    // isi tabel dari database, ngikutin kata kunci cari + kategori
    // di bawah tabel muncul "Ditampilkan X pelanggan | Status Aktif: Y"
    private static void muatData() {
        String kategori = (String) cmbKategori.getSelectedItem();
        String sql = "SELECT p.id, p.nama, p.nomor, p.terdaftar, "
            + "COUNT(o.id) AS jumlah, COUNT(CASE WHEN lower(o.status) <> 'selesai' THEN 1 END) AS aktif "
            + "FROM pelanggan p LEFT JOIN pemesanan o ON o.pelanggan_id = p.id "
            + "WHERE p.nama ILIKE ? OR p.nomor LIKE ? "
            + "GROUP BY p.id, p.nama, p.nomor, p.terdaftar ORDER BY p.terdaftar, p.id";
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            String kata = "%" + txtCari.getText().trim() + "%";
            ps.setString(1, kata);
            ps.setString(2, kata);

            sedangMemuat = true;
            model.setRowCount(0);
            int total = 0;
            int aktifCount = 0;
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate daftar = OffsetDateTime.parse(rs.getString("terdaftar"),
                            DateTimeFormatter.ISO_OFFSET_DATE_TIME).toLocalDate();
                    String status = tentukanStatus(rs.getInt("aktif"), daftar);
                    // lewati kalau status gak sesuai kategori yang dipilih
                    if (!"Semua Kategori".equals(kategori) && !kategori.equals(status)) {
                        continue;
                    }
                    total++;
                    if (status.equals("Aktif")) {
                        aktifCount++;
                    }
                    // Kolom File Foto: "Upload" kalau punya pemesanan, "-" kalau belum
                    String aksiFoto = rs.getInt("jumlah") > 0 ? "Upload" : "-";
                    model.addRow(new Object[]{rs.getString("id"), rs.getString("nama"),
                        rs.getString("nomor"), rs.getInt("jumlah"), status,
                        daftar.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), aksiFoto});
                }
            }
            sedangMemuat = false;
            lblInfo.setText("Ditampilkan " + total + " pelanggan | Status Aktif: " + aktifCount);
            resetForm();
        } catch (SQLException ex) {
            sedangMemuat = false;
            JOptionPane.showMessageDialog(frame, "Gagal memuat data. Pastikan PostgreSQL berjalan dan "
                    + "konfigurasi database di config.properties sudah benar.\n" + ex.getMessage());
        }
    }

    // CREATE - tombol Tambah
    // kalau nomor sudah ada, muncul dialog "Nomor Telepon sudah terdaftar!"
    private static void tambah() {
        String nama = txtNama.getText().trim();
        String nomorAsli = txtNomor.getText().trim(); 
        String pesan = validasi(nama, nomorAsli);
        if (pesan != null) {
            JOptionPane.showMessageDialog(frame, pesan);
            return;
        }
        String nomor = normalisasi(nomorAsli);
        try (Connection c = conn();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO pelanggan(id, pemesanan, berjalan, terdaftar, nama, nomor) "
                     + "VALUES(?, 0, 0, ?, ?, ?)")) {
            ps.setString(1, "p" + UUID.randomUUID().toString().replace("-", ""));
            ps.setString(2, OffsetDateTime.now(ZoneId.of("Asia/Jakarta")).toString());
            ps.setString(3, nama);
            ps.setString(4, nomor);
            ps.executeUpdate();
            muatData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, "23505".equals(ex.getSQLState())
                ? "Nomor Telepon sudah terdaftar!" : "Gagal menambah: " + ex.getMessage());
        }
    }

    // UPDATE - tombol Ubah, ngubah pelanggan yang lagi dipilih
    private static void ubah() {
        String nama = txtNama.getText().trim();
        String nomorAsli = txtNomor.getText().trim();
        String pesan = validasi(nama, nomorAsli);
        if (pesan != null) {
            JOptionPane.showMessageDialog(frame, pesan);
            return;
        }
        String nomor = normalisasi(nomorAsli);
        try (Connection c = conn();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE pelanggan SET nama = ?, nomor = ? WHERE id = ?")) {
            ps.setString(1, nama);
            ps.setString(2, nomor);
            ps.setString(3, selectedId);
            ps.executeUpdate();
            muatData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, "23505".equals(ex.getSQLState())
                ? "Nomor Telepon sudah terdaftar!" : "Gagal mengubah: " + ex.getMessage());
        }
    }

    // DELETE - tombol Hapus, muncul dialog konfirmasi dulu
    // gagal kalau pelanggan sudah punya pemesanan
    private static void hapus() {
        int pilih = JOptionPane.showConfirmDialog(frame,
            "Hapus pelanggan " + txtNama.getText() + "?",
            "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
        if (pilih != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection c = conn();
             PreparedStatement ps = c.prepareStatement("DELETE FROM pelanggan WHERE id = ?")) {
            ps.setString(1, selectedId);
            ps.executeUpdate();
            muatData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, "23503".equals(ex.getSQLState())
                ? "Pelanggan tidak bisa dihapus karena sudah memiliki pemesanan!"
                : "Gagal menghapus: " + ex.getMessage());
        }
    }

    // Klik "Upload" di tabel -> buka form upload untuk pelanggan di baris itu
    // kalau isinya "-" muncul dialog peringatan
    private static void bukaUpload(int barisTampil) {
        int baris = tabel.convertRowIndexToModel(barisTampil);
        String aksi = (String) model.getValueAt(baris, 6);
        if (!"Upload".equals(aksi)) {
            JOptionPane.showMessageDialog(frame, "Pelanggan ini belum punya pemesanan, belum bisa upload foto!");
            return;
        }
        String idPelanggan = (String) model.getValueAt(baris, 0);
        String namaPelanggan = (String) model.getValueAt(baris, 1);
        form_upload_fotografi.buka(idPelanggan, namaPelanggan);
    }

    // ---------- Helper tampilan ----------

    // bikin label teks
    private static JLabel label(String teks, int x, int y, int w, int h, int gaya, int ukuran, Color warna) {
        JLabel l = new JLabel(teks);
        l.setFont(new Font("Segoe UI", gaya, ukuran));
        l.setForeground(warna);
        l.setBounds(x, y, w, h);
        return l;
    }

    // atur tampilan kolom input (font, border, padding)
    private static void gayaInput(JTextField t, int x, int y, int w, int h) {
        t.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        t.setForeground(TEKS);
        t.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GARIS), BorderFactory.createEmptyBorder(0, 14, 0, 8)));
        t.setBounds(x, y, w, h);
    }

    // Hanya menerima isi kolom yang cocok dengan regex, dan maksimal 'maks' karakter
    // ketikan yang gak cocok langsung diabaikan (hurufnya gak muncul)
    private static void batasiInput(JTextField t, String regex, int maks) {
        ((AbstractDocument) t.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
                    throws BadLocationException {
                replace(fb, offset, 0, text, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text,
                    AttributeSet attrs) throws BadLocationException {
                if (text == null) {
                    text = "";
                }
                StringBuilder hasil = new StringBuilder(
                    fb.getDocument().getText(0, fb.getDocument().getLength()));
                hasil.replace(offset, offset + length, text);
                if (!hasil.toString().matches(regex) || hasil.length() > maks) {
                    return; // tidak valid, tidak ditampilkan
                }
                super.replace(fb, offset, length, text, attrs);
            }
        });
    }

    // solid = true: latar biru teks putih, false: garis biru teks biru
    private static JButton tombol(String teks, int x, int y, int w, int h, boolean solid) {
        JButton b = new JButton(teks);
        b.setBounds(x, y, w, h);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (solid) {
            b.setBackground(BIRU);
            b.setForeground(Color.WHITE);
            b.setBorder(BorderFactory.createLineBorder(BIRU));
        } else {
            b.setBackground(Color.WHITE);
            b.setForeground(BIRU);
            b.setBorder(BorderFactory.createLineBorder(BIRU));
        }
        return b;
    }

    // jalanin form ini langsung, login dulu baru kebuka
    public static void main(String[] args) {
        form_login.requireLogin(form_kelola_pelanggan::buka);
    }

    // Dipanggil dari dashboard
    public static void buka() {
        SwingUtilities.invokeLater(() -> {
            // kalau sudah terbuka, cukup dimunculkan ke depan
            if (frame != null && frame.isDisplayable()) {
                frame.toFront();
                return;
            }
            buatForm();
        });
    }

    // bikin semua tampilan form + pasang aksi tombolnya
    // urutan dari atas: judul, input nama/nomor, tombol + cari, tabel, info
    private static void buatForm() {
        frame = new JFrame("SIMASIF - Kelola Pelanggan");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1000, 650));
        frame.setSize(1000, 700);
        frame.setLocationRelativeTo(null);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBackground(LATAR);
        content.setBorder(BorderFactory.createEmptyBorder(26, 32, 24, 32));
        frame.setContentPane(content);

        // judul
        JLabel judul = label("Kelola Pelanggan", 0, 0, 0, 34, Font.BOLD, 26, BIRU);
        JLabel sub = label("Tambah, cari, dan kelola data pelanggan studio", 0, 0, 0, 22,
                Font.PLAIN, 14, ABU);
        JPanel titlePanel = new JPanel(new BorderLayout(0, 4));
        titlePanel.setOpaque(false);
        titlePanel.add(judul, BorderLayout.NORTH);
        titlePanel.add(sub, BorderLayout.CENTER);

        // input nama & nomor
        txtNama = new JTextField();
        gayaInput(txtNama, 0, 0, 200, 38);
        batasiInput(txtNama, "[\\p{L} .'-]*", 100); // hanya huruf
        txtNomor = new JTextField();
        gayaInput(txtNomor, 0, 0, 200, 38);
        batasiInput(txtNomor, "\\+?\\d*", 14); // angka, boleh diawali +, maks 14 karakter (+62 + 11 digit)

        JPanel formFields = new JPanel(new GridLayout(1, 2, 16, 0));
        formFields.setOpaque(false);
        formFields.add(fieldPanel("Nama", txtNama));
        formFields.add(fieldPanel("Nomor Telepon", txtNomor));

        // tombol CRUD
        btnTambah = tombol("Tambah", 0, 0, 112, 38, true);
        btnUbah = tombol("Ubah", 0, 0, 112, 38, false);
        btnHapus = tombol("Hapus", 0, 0, 112, 38, false);
        JButton btnReset = tombol("Reset", 0, 0, 112, 38, false);
        JPanel crudButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        crudButtons.setOpaque(false);
        crudButtons.add(btnTambah);
        crudButtons.add(btnUbah);
        crudButtons.add(btnHapus);
        crudButtons.add(btnReset);

        // kolom cari + dropdown kategori
        txtCari = new JTextField();
        gayaInput(txtCari, 0, 0, 200, 38);
        cmbKategori = new JComboBox<>(new String[]{"Semua Kategori", "Baru", "Aktif", "Nonaktif"});
        cmbKategori.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cmbKategori.setBackground(Color.WHITE);
        cmbKategori.setForeground(TEKS);
        cmbKategori.setBorder(BorderFactory.createLineBorder(GARIS));
        cmbKategori.setPreferredSize(new Dimension(180, 38));

        JPanel search = new JPanel(new BorderLayout(10, 0));
        search.setOpaque(false);
        search.add(new JLabel("Cari nama / nomor:"), BorderLayout.WEST);
        search.add(txtCari, BorderLayout.CENTER);
        search.add(cmbKategori, BorderLayout.EAST);

        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        actions.add(crudButtons, BorderLayout.WEST);
        actions.add(search, BorderLayout.CENTER);

        JPanel controls = new JPanel(new BorderLayout(0, 12));
        controls.setOpaque(false);
        controls.add(formFields, BorderLayout.NORTH);
        controls.add(actions, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);
        top.add(titlePanel, BorderLayout.NORTH);
        top.add(controls, BorderLayout.CENTER);
        content.add(top, BorderLayout.NORTH);

        // tabel (kolom ID disembunyikan, cuma dipakai di program)
        String[] kolom = {"ID", "Nama", "Nomor", "Pemesanan", "Status", "Terdaftar", "File Foto"};
        model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // sel gak bisa diedit langsung
            }
        };
        tabel = new JTable(model);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.removeColumn(tabel.getColumnModel().getColumn(0));
        tabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabel.setForeground(TEKS);
        tabel.setRowHeight(34);
        tabel.setGridColor(new Color(0xE9ECF3));
        tabel.setSelectionBackground(new Color(0xDCE6FF));
        tabel.setSelectionForeground(TEKS);
        tabel.setShowVerticalLines(false);
        tabel.setIntercellSpacing(new Dimension(0, 1));

        // Rata tengah untuk kolom pemesanan, status, terdaftar
        DefaultTableCellRenderer tengah = new DefaultTableCellRenderer();
        tengah.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 2; i <= 4; i++) {
            tabel.getColumnModel().getColumn(i).setCellRenderer(tengah);
        }

        // Kolom File Foto: "Upload" tampil biru tebal seperti link, "-" abu-abu
        DefaultTableCellRenderer aksiUpload = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                boolean bisa = "Upload".equals(value);
                setHorizontalAlignment(SwingConstants.CENTER);
                setForeground(bisa ? BIRU : ABU);
                setFont(new Font("Segoe UI", bisa ? Font.BOLD : Font.PLAIN, 12));
                return this;
            }
        };
        tabel.getColumnModel().getColumn(5).setCellRenderer(aksiUpload);

        // lebar kolom
        int[] lebar = {240, 190, 130, 130, 145, 130};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        // header tabel
        JTableHeader tableHeader = tabel.getTableHeader();
        tableHeader.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tableHeader.setBackground(PANEL);
        tableHeader.setForeground(TEKS);
        tableHeader.setReorderingAllowed(false);
        tableHeader.setPreferredSize(new Dimension(100, 40));
        ((DefaultTableCellRenderer) tableHeader.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.CENTER);

        JScrollPane scrollPane = new JScrollPane(tabel);
        scrollPane.setBorder(BorderFactory.createLineBorder(GARIS));
        scrollPane.getViewport().setBackground(Color.WHITE);
        content.add(scrollPane, BorderLayout.CENTER);

        // teks info di bawah tabel
        lblInfo = label("", 0, 0, 0, 22, Font.PLAIN, 13, ABU);
        content.add(lblInfo, BorderLayout.SOUTH);

        // Klik baris: isi input, aktifkan Ubah dan Hapus
        tabel.getSelectionModel().addListSelectionListener(e -> {
            int row = tabel.getSelectedRow();
            if (e.getValueIsAdjusting() || sedangMemuat || row == -1) {
                return;
            }
            selectedId = (String) model.getValueAt(row, 0);
            txtNama.setText(model.getValueAt(row, 1).toString());
            txtNomor.setText(model.getValueAt(row, 2).toString());
            btnTambah.setEnabled(false);
            btnUbah.setEnabled(true);
            btnHapus.setEnabled(true);
        });

        // Klik kolom File Foto -> buka form upload
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());
                if (row >= 0 && col == 5) {
                    bukaUpload(row);
                }
            }
        });

        // Kursor jadi tangan saat di atas tulisan "Upload"
        tabel.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());
                boolean diUpload = row >= 0 && col == 5
                    && "Upload".equals(model.getValueAt(tabel.convertRowIndexToModel(row), 6));
                tabel.setCursor(Cursor.getPredefinedCursor(
                    diUpload ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });

        // sambungin tombol ke fungsinya
        btnTambah.addActionListener(e -> tambah());
        btnUbah.addActionListener(e -> ubah());
        btnHapus.addActionListener(e -> hapus());
        btnReset.addActionListener(e -> resetForm());
        cmbKategori.addActionListener(e -> muatData());

        // tiap isi kolom cari berubah, tabel langsung diperbarui
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                muatData();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                muatData();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                muatData();
            }
        });

        frame.setLocationRelativeTo(null);
        resetForm();
        frame.setVisible(true);
        muatData();
    }

    // label judul di atas + kolom input di bawahnya
    private static JPanel fieldPanel(String title, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.add(label(title, 0, 0, 0, 20, Font.BOLD, 13, TEKS), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }
    
}