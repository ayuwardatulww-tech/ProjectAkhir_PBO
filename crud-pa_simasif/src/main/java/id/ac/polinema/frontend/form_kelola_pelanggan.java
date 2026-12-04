package id.ac.polinema.frontend;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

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
    static boolean sedangMemuat = false;

    private static Connection conn() throws SQLException {
        return DBHelper.getConnection();
    }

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

    // Mengembalikan form ke keadaan awal
    private static void resetForm() {
        txtNama.setText("");
        txtNomor.setText("");
        selectedId = null;
        tabel.clearSelection();
        btnTambah.setEnabled(true);
        btnUbah.setEnabled(false);
        btnHapus.setEnabled(false);
    }

    // Membaca data dari database ke tabel, sesuai kata kunci dan kategori
    private static void muatData() {
        String kategori = (String) cmbKategori.getSelectedItem();
        String sql = "SELECT p.id, p.nama, p.nomor, p.dibuat, "
            + "COUNT(o.id) AS jumlah, COUNT(CASE WHEN o.status <> 'selesai' THEN 1 END) AS aktif "
            + "FROM pelanggan p LEFT JOIN pemesanan o ON o.pelanggan_id = p.id "
            + "WHERE p.nama ILIKE ? OR p.nomor LIKE ? "
            + "GROUP BY p.id, p.nama, p.nomor, p.dibuat ORDER BY p.dibuat, p.id";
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
                    LocalDate daftar = rs.getTimestamp("dibuat").toLocalDateTime().toLocalDate();
                    String status = tentukanStatus(rs.getInt("aktif"), daftar);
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
                + "database db_proyekakhir sudah dibuat.\n" + ex.getMessage());
        }
    }

    // CREATE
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
                 "INSERT INTO pelanggan(id, nama, nomor) VALUES(?,?,?)")) {
            ps.setString(1, "PLG-" + System.currentTimeMillis());
            ps.setString(2, nama);
            ps.setString(3, nomor);
            ps.executeUpdate();
            muatData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, "23505".equals(ex.getSQLState())
                ? "Nomor Telepon sudah terdaftar!" : "Gagal menambah: " + ex.getMessage());
        }
    }

    // UPDATE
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
                 "UPDATE pelanggan SET nama = ?, nomor = ?, diupdate = now() WHERE id = ?")) {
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

    // DELETE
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

    private static JLabel label(String teks, int x, int y, int w, int h, int gaya, int ukuran, Color warna) {
        JLabel l = new JLabel(teks);
        l.setFont(new Font("Segoe UI", gaya, ukuran));
        l.setForeground(warna);
        l.setBounds(x, y, w, h);
        return l;
    }

    private static void gayaInput(JTextField t, int x, int y, int w, int h) {
        t.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        t.setForeground(TEKS);
        t.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GARIS), BorderFactory.createEmptyBorder(0, 14, 0, 8)));
        t.setBounds(x, y, w, h);
    }

    // Hanya menerima isi kolom yang cocok dengan regex, dan maksimal 'maks' karakter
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

    private static void buatForm() {
        frame = new JFrame("SIMASIF - Kelola Pelanggan");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setResizable(false);
        frame.getContentPane().setLayout(null);
        frame.getContentPane().setBackground(LATAR);
        frame.getContentPane().setPreferredSize(new Dimension(560, 630));

        // Kartu putih di tengah
        JPanel kartu = new JPanel(null);
        kartu.setBackground(Color.WHITE);
        kartu.setBorder(BorderFactory.createLineBorder(new Color(0xE1E4EC)));
        kartu.setBounds(30, 30, 500, 570);
        frame.add(kartu);

        // Judul
        JLabel judul = label("SIMASIF", 0, 15, 500, 42, Font.BOLD, 28, BIRU);
        judul.setHorizontalAlignment(SwingConstants.CENTER);
        kartu.add(judul);
        JLabel sub = label("Data Pelanggan Studio", 0, 58, 500, 22, Font.PLAIN, 14, ABU);
        sub.setHorizontalAlignment(SwingConstants.CENTER);
        kartu.add(sub);

        // Input
        kartu.add(label("Nama", 30, 92, 200, 22, Font.BOLD, 14, TEKS));
        txtNama = new JTextField();
        gayaInput(txtNama, 30, 114, 440, 36);
        batasiInput(txtNama, "[\\p{L} .'-]*", 100); // hanya huruf
        kartu.add(txtNama);

        kartu.add(label("Nomor Telepon", 30, 158, 200, 22, Font.BOLD, 14, TEKS));
        txtNomor = new JTextField();
        gayaInput(txtNomor, 30, 180, 440, 36);
        batasiInput(txtNomor, "\\+?\\d*", 14); // angka, boleh diawali +, maks 14 karakter (+62 + 11 digit)
        kartu.add(txtNomor);

        // Tombol CRUD
        btnTambah = tombol("Tambah", 30, 228, 101, 36, true);
        btnUbah = tombol("Ubah", 143, 228, 101, 36, false);
        btnHapus = tombol("Hapus", 256, 228, 101, 36, false);
        JButton btnReset = tombol("Reset", 369, 228, 101, 36, false);
        kartu.add(btnTambah);
        kartu.add(btnUbah);
        kartu.add(btnHapus);
        kartu.add(btnReset);

        // Pencarian
        kartu.add(label("Cari", 30, 276, 200, 22, Font.BOLD, 14, TEKS));
        txtCari = new JTextField();
        gayaInput(txtCari, 30, 298, 275, 36);
        kartu.add(txtCari);
        cmbKategori = new JComboBox<>(new String[]{"Semua Kategori", "Baru", "Aktif", "Nonaktif"});
        cmbKategori.setBounds(315, 298, 125, 36);
        cmbKategori.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cmbKategori.setBackground(Color.WHITE);
        cmbKategori.setForeground(TEKS);
        cmbKategori.setBorder(BorderFactory.createLineBorder(GARIS));
        kartu.add(cmbKategori);

        // Tabel (sel tidak bisa diedit langsung, kolom id disembunyikan)
        String[] kolom = {"ID", "Nama", "Nomor", "Pemesanan", "Status", "Terdaftar", "File Foto"};
        model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabel = new JTable(model);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.removeColumn(tabel.getColumnModel().getColumn(0));
        tabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabel.setForeground(TEKS);
        tabel.setRowHeight(26);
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

        int[] lebar = {90, 85, 60, 65, 75, 65};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        JTableHeader header = tabel.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(PANEL);
        header.setForeground(TEKS);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(100, 30));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.CENTER);

        JScrollPane scrollPane = new JScrollPane(tabel);
        scrollPane.setBorder(BorderFactory.createLineBorder(GARIS));
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.setBounds(30, 346, 440, 180);
        kartu.add(scrollPane);

        lblInfo = label("", 30, 534, 440, 22, Font.PLAIN, 12, ABU);
        lblInfo.setHorizontalAlignment(SwingConstants.CENTER);
        kartu.add(lblInfo);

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

        btnTambah.addActionListener(e -> tambah());
        btnUbah.addActionListener(e -> ubah());
        btnHapus.addActionListener(e -> hapus());
        btnReset.addActionListener(e -> resetForm());
        cmbKategori.addActionListener(e -> muatData());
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

        frame.pack();
        frame.setLocationRelativeTo(null);
        resetForm();
        frame.setVisible(true);
        muatData();
    }
    
}