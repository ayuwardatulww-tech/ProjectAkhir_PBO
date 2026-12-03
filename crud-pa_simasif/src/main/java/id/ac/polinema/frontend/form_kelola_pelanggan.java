package id.ac.polinema.frontend;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.sql.Connection;
import java.sql.DriverManager;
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

public class form_kelola_pelanggan {

    private static final String URL = "jdbc:mysql://localhost:3306/db_simasif";
    private static final String USER = "root";
    private static final String PASS = "";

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
    static int selectedId = -1; // id_pelanggan baris yang sedang dipilih
    static boolean sedangMemuat = false;

    private static Connection conn() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    // Aktif = punya pemesanan aktif, Baru = daftar <= 7 hari lalu, selain itu Nonaktif
    private static String tentukanStatus(int aktif, LocalDate daftar) {
        if (aktif > 0) {
            return "Aktif";
        }
        return daftar.isBefore(LocalDate.now().minusDays(7)) ? "Nonaktif" : "Baru";
    }

    // Mengembalikan pesan error, atau null jika input valid
    private static String validasi(String nama, String nomor) {
        if (nama.isEmpty() || nomor.isEmpty()) {
            return "Nama dan Nomor Telepon harus diisi!";
        }
        if (!nama.matches("[\\p{L} .'-]{2,100}")) {
            return "Nama hanya boleh huruf (2-100 karakter)!";
        }
        if (!nomor.matches("\\d+")) {
            return "Nomor Telepon hanya boleh angka, tidak boleh huruf atau simbol!";
        }
        if (!nomor.startsWith("08")) {
            return "Nomor Telepon harus nomor Indonesia, diawali 08!";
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
        selectedId = -1;
        tabel.clearSelection();
        btnTambah.setEnabled(true);
        btnUbah.setEnabled(false);
        btnHapus.setEnabled(false);
    }

    // Membaca data dari database ke tabel, sesuai kata kunci dan kategori
    private static void muatData() {
        String kategori = (String) cmbKategori.getSelectedItem();
        String sql = "SELECT p.id_pelanggan, p.nama, p.nomor_telepon, p.tanggal_daftar, "
            + "COUNT(o.id_pemesanan) AS jumlah, COALESCE(SUM(o.status = 'Aktif'), 0) AS aktif "
            + "FROM pelanggan p LEFT JOIN pemesanan o ON o.id_pelanggan = p.id_pelanggan "
            + "WHERE p.nama LIKE ? OR p.nomor_telepon LIKE ? "
            + "GROUP BY p.id_pelanggan, p.nama, p.nomor_telepon, p.tanggal_daftar ORDER BY p.id_pelanggan";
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
                    LocalDate daftar = rs.getDate("tanggal_daftar").toLocalDate();
                    String status = tentukanStatus(rs.getInt("aktif"), daftar);
                    if (!"Semua Kategori".equals(kategori) && !kategori.equals(status)) {
                        continue;
                    }
                    total++;
                    if (status.equals("Aktif")) {
                        aktifCount++;
                    }
                    model.addRow(new Object[]{rs.getInt("id_pelanggan"), rs.getString("nama"),
                        rs.getString("nomor_telepon"), rs.getInt("jumlah"), status,
                        daftar.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))});
                }
            }
            sedangMemuat = false;
            lblInfo.setText("Ditampilkan " + total + " pelanggan | Status Aktif: " + aktifCount);
            resetForm();
        } catch (SQLException ex) {
            sedangMemuat = false;
            JOptionPane.showMessageDialog(frame, "Gagal memuat data. Pastikan MySQL berjalan dan "
                + "database db_simasif sudah dibuat.\n" + ex.getMessage());
        }
    }

    // CREATE
    private static void tambah() {
        String nama = txtNama.getText().trim();
        String nomor = txtNomor.getText().trim();
        String pesan = validasi(nama, nomor);
        if (pesan != null) {
            JOptionPane.showMessageDialog(frame, pesan);
            return;
        }
        try (Connection c = conn();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO pelanggan(nama, nomor_telepon, tanggal_daftar) VALUES(?,?,?)")) {
            ps.setString(1, nama);
            ps.setString(2, nomor);
            ps.setDate(3, java.sql.Date.valueOf(LocalDate.now()));
            ps.executeUpdate();
            muatData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, ex.getErrorCode() == 1062
                ? "Nomor Telepon sudah terdaftar!" : "Gagal menambah: " + ex.getMessage());
        }
    }

    // UPDATE
    private static void ubah() {
        String nama = txtNama.getText().trim();
        String nomor = txtNomor.getText().trim();
        String pesan = validasi(nama, nomor);
        if (pesan != null) {
            JOptionPane.showMessageDialog(frame, pesan);
            return;
        }
        try (Connection c = conn();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE pelanggan SET nama = ?, nomor_telepon = ? WHERE id_pelanggan = ?")) {
            ps.setString(1, nama);
            ps.setString(2, nomor);
            ps.setInt(3, selectedId);
            ps.executeUpdate();
            muatData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, ex.getErrorCode() == 1062
                ? "Nomor Telepon sudah terdaftar!" : "Gagal mengubah: " + ex.getMessage());
        }
    }

    // DELETE
    private static void hapus() {
        int pilih = JOptionPane.showConfirmDialog(frame,
            "Hapus pelanggan " + txtNama.getText() + "?\nData pemesanannya juga ikut terhapus.",
            "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
        if (pilih != JOptionPane.YES_OPTION) {
            return;
        }
        try (Connection c = conn();
             PreparedStatement ps = c.prepareStatement("DELETE FROM pelanggan WHERE id_pelanggan = ?")) {
            ps.setInt(1, selectedId);
            ps.executeUpdate();
            muatData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, "Gagal menghapus: " + ex.getMessage());
        }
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
        SwingUtilities.invokeLater(form_kelola_pelanggan::buatForm);
    }

    private static void buatForm() {
        frame = new JFrame("SIMASIF - Kelola Pelanggan");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.getContentPane().setLayout(null);
        frame.getContentPane().setBackground(LATAR);
        frame.getContentPane().setPreferredSize(new Dimension(700, 770));

        // Kartu putih di tengah
        JPanel kartu = new JPanel(null);
        kartu.setBackground(Color.WHITE);
        kartu.setBorder(BorderFactory.createLineBorder(new Color(0xE1E4EC)));
        kartu.setBounds(40, 40, 620, 690);
        frame.add(kartu);

        // Judul
        JLabel judul = label("SIMASIF", 0, 22, 620, 50, Font.BOLD, 34, BIRU);
        judul.setHorizontalAlignment(SwingConstants.CENTER);
        kartu.add(judul);
        JLabel sub = label("Data Pelanggan Studio", 0, 74, 620, 26, Font.PLAIN, 16, ABU);
        sub.setHorizontalAlignment(SwingConstants.CENTER);
        kartu.add(sub);

        // Input
        kartu.add(label("Nama", 37, 118, 200, 24, Font.BOLD, 16, TEKS));
        txtNama = new JTextField();
        gayaInput(txtNama, 37, 144, 546, 44);
        kartu.add(txtNama);

        kartu.add(label("Nomor Telepon", 37, 198, 200, 24, Font.BOLD, 16, TEKS));
        txtNomor = new JTextField();
        gayaInput(txtNomor, 37, 224, 546, 44);
        kartu.add(txtNomor);

        // Tombol CRUD
        btnTambah = tombol("Tambah", 37, 284, 129, 44, true);
        btnUbah = tombol("Ubah", 176, 284, 129, 44, false);
        btnHapus = tombol("Hapus", 315, 284, 129, 44, false);
        JButton btnReset = tombol("Reset", 454, 284, 129, 44, false);
        kartu.add(btnTambah);
        kartu.add(btnUbah);
        kartu.add(btnHapus);
        kartu.add(btnReset);

        // Pencarian
        kartu.add(label("Cari", 37, 346, 200, 24, Font.BOLD, 16, TEKS));
        txtCari = new JTextField();
        gayaInput(txtCari, 37, 372, 370, 44);
        kartu.add(txtCari);
        cmbKategori = new JComboBox<>(new String[]{"Semua Kategori", "Baru", "Aktif", "Nonaktif"});
        cmbKategori.setBounds(417, 372, 166, 44);
        cmbKategori.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        cmbKategori.setBackground(Color.WHITE);
        cmbKategori.setForeground(TEKS);
        cmbKategori.setBorder(BorderFactory.createLineBorder(GARIS));
        kartu.add(cmbKategori);

        // Tabel (sel tidak bisa diedit langsung, kolom id disembunyikan)
        String[] kolom = {"ID", "Nama", "Nomor", "Pemesanan", "Status", "Terdaftar"};
        model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabel = new JTable(model);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.removeColumn(tabel.getColumnModel().getColumn(0));
        tabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabel.setForeground(TEKS);
        tabel.setRowHeight(30);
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
        int[] lebar = {150, 110, 80, 80, 90};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        JTableHeader header = tabel.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(PANEL);
        header.setForeground(TEKS);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(100, 34));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.CENTER);

        JScrollPane scrollPane = new JScrollPane(tabel);
        scrollPane.setBorder(BorderFactory.createLineBorder(GARIS));
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.setBounds(37, 436, 546, 200);
        kartu.add(scrollPane);

        lblInfo = label("", 37, 648, 546, 24, Font.PLAIN, 13, ABU);
        lblInfo.setHorizontalAlignment(SwingConstants.CENTER);
        kartu.add(lblInfo);

        // Klik baris: isi input, aktifkan Ubah dan Hapus
        tabel.getSelectionModel().addListSelectionListener(e -> {
            int row = tabel.getSelectedRow();
            if (e.getValueIsAdjusting() || sedangMemuat || row == -1) {
                return;
            }
            selectedId = (int) model.getValueAt(row, 0);
            txtNama.setText(model.getValueAt(row, 1).toString());
            txtNomor.setText(model.getValueAt(row, 2).toString());
            btnTambah.setEnabled(false);
            btnUbah.setEnabled(true);
            btnHapus.setEnabled(true);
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