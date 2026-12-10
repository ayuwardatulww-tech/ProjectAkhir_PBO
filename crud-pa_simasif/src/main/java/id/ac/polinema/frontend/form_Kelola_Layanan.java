package id.ac.polinema.frontend;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import org.json.JSONObject;

import id.ac.polinema.backend.DBHelper;

public class form_Kelola_Layanan {
    static DefaultTableModel model;
    static JTable tabel;
    static String selectedId = null; // id layanan yang sedang diedit

    static final int DURASI_MAKS = 120; // batas durasi layanan (menit)

    // Warna & font bergaya halaman login SIMASIF
    static final Color LATAR = new Color(245, 247, 250);
    static final Color BIRU = new Color(41, 98, 255);
    static final Color MERAH = new Color(220, 53, 69);
    static final Color GARIS = new Color(200, 204, 212);
    static final Color TEKS = new Color(33, 37, 41);
    static final Color TEKS_PUDAR = new Color(108, 117, 125);
    static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 13);
    static final Font FONT_ISI = new Font("Segoe UI", Font.PLAIN, 13);

    public static void main(String[] args) {
        form_login.requireLogin(form_Kelola_Layanan::buka);
    }

    // Dipanggil dari dashboard
    public static void buka() {
        buka(null);
    }

    // setelahBerubah dijalankan setiap data berubah, misalnya untuk memuat ulang dashboard
    public static void buka(Runnable setelahBerubah) {
        selectedId = null;
        JFrame frame = new JFrame();
        frame.setTitle("SIMASIF - Kelola Layanan");
        frame.getContentPane().setBackground(LATAR);
        frame.setMinimumSize(new Dimension(1000, 650));
        frame.setSize(1000, 700);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(18, 18));
        content.setBackground(LATAR);
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        frame.setContentPane(content);

        JLabel judul = new JLabel("Kelola Layanan");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 26));
        judul.setForeground(BIRU);
        JLabel subjudul = new JLabel("Tambah, ubah, atau hapus layanan studio");
        subjudul.setFont(FONT_ISI);
        subjudul.setForeground(TEKS_PUDAR);
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.add(judul, BorderLayout.NORTH);
        header.add(subjudul, BorderLayout.CENTER);
        content.add(header, BorderLayout.NORTH);

        JTextField txtNama = buatField(30, 90, 325);
        JLabel wrnNama = buatPeringatan(30, 119, 325);
        pasangFilter(txtNama, wrnNama, true, "Nama layanan hanya boleh berisi huruf!", 0, 0, null);

        JTextField txtHarga = buatField(30, 158, 155);
        JLabel wrnHarga = buatPeringatan(30, 187, 155);
        pasangFilter(txtHarga, wrnHarga, false, "Hanya boleh angka!", 9, 0, null);

        JTextField txtDurasi = buatField(200, 158, 155);
        JLabel wrnDurasi = buatPeringatan(200, 187, 155);
        pasangFilter(txtDurasi, wrnDurasi, false, "Hanya boleh angka!", 3, DURASI_MAKS,
                "Maksimal " + DURASI_MAKS + " menit!");

        JTextField txtHasil = buatField(30, 250, 155);
        JLabel wrnHasil = buatPeringatan(30, 279, 155);
        pasangFilter(txtHasil, wrnHasil, false, "Hanya boleh angka!", 9, 0, null);

        JTextField txtMaks = buatField(200, 250, 155);
        JLabel wrnMaks = buatPeringatan(200, 279, 155);
        pasangFilter(txtMaks, wrnMaks, false, "Hanya boleh angka!", 9, 0, null);

        JTextArea txtPoin = new JTextArea();
        txtPoin.setFont(FONT_ISI);
        txtPoin.setMargin(new java.awt.Insets(6, 8, 6, 8));
        JScrollPane scrollPoin = new JScrollPane(txtPoin);
        scrollPoin.setBorder(new LineBorder(GARIS));

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new javax.swing.BoxLayout(formPanel, javax.swing.BoxLayout.Y_AXIS));
        formPanel.setOpaque(false);
        formPanel.setPreferredSize(new Dimension(430, 0));
        formPanel.add(fieldPanel("Nama Layanan *", txtNama, wrnNama));
        JPanel hargaDurasi = new JPanel(new GridLayout(1, 2, 12, 0));
        hargaDurasi.setOpaque(false);
        hargaDurasi.add(fieldPanel("Harga (Rp) *", txtHarga, wrnHarga));
        hargaDurasi.add(fieldPanel("Durasi (menit) *", txtDurasi, wrnDurasi));
        formPanel.add(hargaDurasi);
        JPanel hasilMaks = new JPanel(new GridLayout(1, 2, 12, 0));
        hasilMaks.setOpaque(false);
        hasilMaks.add(fieldPanel("Hasil (hari), opsional", txtHasil, wrnHasil));
        hasilMaks.add(fieldPanel("Maks. orang, opsional", txtMaks, wrnMaks));
        formPanel.add(hasilMaks);
        JPanel deskripsi = new JPanel(new BorderLayout(0, 5));
        deskripsi.setOpaque(false);
        deskripsi.add(buatLabel("Deskripsi", 0, 0, 0), BorderLayout.NORTH);
        deskripsi.add(scrollPoin, BorderLayout.CENTER);
        deskripsi.setPreferredSize(new Dimension(400, 110));
        deskripsi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        formPanel.add(deskripsi);

        JCheckBox chkAktif = buatCheck("Tampilkan pada layanan publik", true, 30, 366, 300);
        chkAktif.setAlignmentX(0.0f);
        formPanel.add(chkAktif);
        JButton btnCreate = buatTombol("Create", BIRU, false);
        JButton btnUpdate = buatTombol("Update", BIRU, false);
        JButton btnDelete = buatTombol("Delete", MERAH, false);
        btnUpdate.setEnabled(false);
        btnDelete.setEnabled(false);
        btnCreate.setPreferredSize(new Dimension(112, 38));
        btnUpdate.setPreferredSize(new Dimension(112, 38));
        btnDelete.setPreferredSize(new Dimension(112, 38));
        JPanel crudButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        crudButtons.setOpaque(false);
        crudButtons.add(btnCreate);
        crudButtons.add(btnUpdate);
        crudButtons.add(btnDelete);
        crudButtons.setAlignmentX(0.0f);
        formPanel.add(crudButtons);

        String[] kolom = {"Nama", "Harga", "Durasi", "Hasil", "Maks", "Deskripsi", "Publik", "ID", "Jenis"};
        model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabel = new JTable(model);
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabel.setFont(FONT_ISI);
        tabel.setForeground(TEKS);
        tabel.setRowHeight(34);
        tabel.setFillsViewportHeight(true);
        tabel.setGridColor(new Color(230, 233, 238));
        tabel.setSelectionBackground(new Color(219, 230, 255));
        tabel.setSelectionForeground(TEKS);
        tabel.getTableHeader().setFont(FONT_LABEL);
        tabel.getTableHeader().setBackground(LATAR);
        tabel.getTableHeader().setForeground(TEKS);
        tabel.getTableHeader().setReorderingAllowed(false);
        tabel.removeColumn(tabel.getColumnModel().getColumn(8)); // sembunyikan Jenis
        tabel.removeColumn(tabel.getColumnModel().getColumn(7)); // sembunyikan ID
        int[] lebar = {190, 110, 110, 100, 100, 320, 100};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        JScrollPane scrollPane = new JScrollPane(tabel);
        scrollPane.setBorder(new LineBorder(GARIS));
        scrollPane.getViewport().setBackground(Color.WHITE);
        JButton btnEdit = buatTombol("Edit", BIRU, true);
        JButton btnView = buatTombol("View", BIRU, true);
        btnEdit.setPreferredSize(new Dimension(100, 36));
        btnView.setPreferredSize(new Dimension(100, 36));
        JPanel tableActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tableActions.setOpaque(false);
        tableActions.add(btnEdit);
        tableActions.add(btnView);
        JPanel tablePanel = new JPanel(new BorderLayout(0, 12));
        tablePanel.setOpaque(false);
        tablePanel.add(new JLabel("Daftar layanan"), BorderLayout.NORTH);
        tablePanel.add(scrollPane, BorderLayout.CENTER);
        tablePanel.add(tableActions, BorderLayout.SOUTH);

        JPanel workspace = new JPanel(new BorderLayout(20, 0));
        workspace.setOpaque(false);
        workspace.add(formPanel, BorderLayout.WEST);
        workspace.add(tablePanel, BorderLayout.CENTER);
        content.add(workspace, BorderLayout.CENTER);

        // Mengembalikan form ke keadaan awal
        Runnable resetForm = () -> {
            txtNama.setText("");
            txtHarga.setText("");
            txtDurasi.setText("");
            txtHasil.setText("");
            txtMaks.setText("");
            txtPoin.setText("");
            chkAktif.setSelected(true);
            selectedId = null;
            tabel.clearSelection();
            btnCreate.setEnabled(true);
            btnUpdate.setEnabled(false);
            btnDelete.setEnabled(false);
        };

        // dijalankan setelah tambah/ubah/hapus berhasil
        Runnable selesai = () -> {
            resetForm.run();
            muatData(frame);
            if (setelahBerubah != null) {
                setelahBerubah.run();
            }
        };

        // CREATE
        btnCreate.addActionListener(e -> {
            String pesan = validasi(txtNama.getText(), txtHarga.getText(), txtDurasi.getText(),
                    txtHasil.getText(), txtMaks.getText());
            if (pesan != null) {
                JOptionPane.showMessageDialog(frame, pesan);
                return;
            }
            if (namaSudahAda(frame, txtNama.getText(), null)) {
                wrnNama.setText("Layanan \"" + txtNama.getText().trim() + "\" sudah ada!");
                txtNama.setBorder(borderField(MERAH));
                txtNama.requestFocus();
                JOptionPane.showMessageDialog(frame, "Layanan \"" + txtNama.getText().trim()
                        + "\" sudah ada! Gunakan nama lain.", "Nama Duplikat", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (simpan(frame, null, txtNama.getText(), txtHarga.getText(), txtDurasi.getText(),
                    txtHasil.getText(), txtMaks.getText(), txtPoin.getText(), chkAktif.isSelected())) {
                JOptionPane.showMessageDialog(frame, "Layanan berhasil ditambahkan!");
                selesai.run();
            }
        });

        // VIEW
        btnView.addActionListener(e -> {
            int row = tabel.getSelectedRow();

            if (row == -1) {
                JOptionPane.showMessageDialog(frame, "Pilih dulu satu baris di tabel!");
                return;
            }

            StringBuilder detail = new StringBuilder();
            for (int i = 0; i < 7; i++) {
                detail.append(model.getColumnName(i)).append(" : ").append(model.getValueAt(row, i)).append("\n");
            }
            JOptionPane.showMessageDialog(frame, detail.toString(), "Detail Data",
                    JOptionPane.INFORMATION_MESSAGE);
        });

        // EDIT: isi kolom input dari baris yang dipilih
        btnEdit.addActionListener(e -> {
            int row = tabel.getSelectedRow();

            if (row == -1) {
                JOptionPane.showMessageDialog(frame, "Pilih dulu satu baris di tabel!");
                return;
            }

            if (!"tunggal".equals(model.getValueAt(row, 8))) {
                JOptionPane.showMessageDialog(frame, "Form ini hanya bisa mengubah jenis harga tunggal.");
                return;
            }
            selectedId = model.getValueAt(row, 7).toString();
            txtNama.setText(model.getValueAt(row, 0).toString());
            txtHarga.setText(model.getValueAt(row, 1).toString());
            String[] durasi = model.getValueAt(row, 2).toString().split(" ");
            txtDurasi.setText(durasi[1].equalsIgnoreCase("Menit") ? durasi[0] : "");
            txtHasil.setText(model.getValueAt(row, 3).toString());
            txtMaks.setText(model.getValueAt(row, 4).toString());
            txtPoin.setText(model.getValueAt(row, 5).toString());
            chkAktif.setSelected(model.getValueAt(row, 6).equals("Ya"));

            btnCreate.setEnabled(false);
            btnUpdate.setEnabled(true);
            btnDelete.setEnabled(true);
        });

        // UPDATE
        btnUpdate.addActionListener(e -> {
            String pesan = validasi(txtNama.getText(), txtHarga.getText(), txtDurasi.getText(),
                    txtHasil.getText(), txtMaks.getText());
            if (pesan != null) {
                JOptionPane.showMessageDialog(frame, pesan);
                return;
            }
            if (namaSudahAda(frame, txtNama.getText(), selectedId)) {
                wrnNama.setText("Layanan \"" + txtNama.getText().trim() + "\" sudah ada!");
                txtNama.setBorder(borderField(MERAH));
                txtNama.requestFocus();
                JOptionPane.showMessageDialog(frame, "Layanan \"" + txtNama.getText().trim()
                        + "\" sudah ada! Gunakan nama lain.", "Nama Duplikat", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (simpan(frame, selectedId, txtNama.getText(), txtHarga.getText(), txtDurasi.getText(),
                    txtHasil.getText(), txtMaks.getText(), txtPoin.getText(), chkAktif.isSelected())) {
                JOptionPane.showMessageDialog(frame, "Layanan berhasil diubah!");
                selesai.run();
            }
        });

        // DELETE
        btnDelete.addActionListener(e -> {
            int pilih = JOptionPane.showConfirmDialog(frame, "Hapus layanan " + txtNama.getText() + "?",
                    "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
            if (pilih == JOptionPane.YES_OPTION && hapus(frame, selectedId)) {
                selesai.run();
            }
        });

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        muatData(frame);
    }

    private static JPanel fieldPanel(String title, JTextField field, JLabel warning) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(buatLabel(title, 0, 0, 0), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        warning.setPreferredSize(new Dimension(100, 14));
        panel.add(warning, BorderLayout.SOUTH);
        return panel;
    }

    // ===== Database =====

    static void muatData(JFrame frame) {
        String sql = "SELECT id, nama, jenis_harga, harga_tunggal, durasi, "
                + "estimasi_hasil, maks_orang, deskripsi, tampil_publik "
                + "FROM layanan WHERE aktif = true ORDER BY nama";
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            model.setRowCount(0);
            while (rs.next()) {
                JSONObject durasi = new JSONObject(rs.getString("durasi"));
                String estimasiJson = rs.getString("estimasi_hasil");
                String estimasi = estimasiJson == null ? ""
                        : String.valueOf(new JSONObject(estimasiJson).optInt("nilai"));
                model.addRow(new Object[]{
                    rs.getString("nama"),
                    rs.getString("harga_tunggal") == null ? "" : rs.getString("harga_tunggal"),
                    durasi.optInt("nilai") + " " + durasi.optString("satuan"),
                    estimasi,
                    kosong(rs.getString("maks_orang")),
                    kosong(rs.getString("deskripsi")),
                    yaTidak(rs.getBoolean("tampil_publik")),
                    rs.getString("id"),
                    rs.getString("jenis_harga")});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, "Gagal memuat layanan: " + ex.getMessage());
        }
    }

    // ID layanan dibuat oleh aplikasi karena skema tidak memberi default ID.
    static boolean simpan(JFrame frame, String id, String nama, String harga, String durasi,
            String hasil, String maks, String deskripsi, boolean publik) {
        String sql = id != null
                ? "UPDATE layanan SET nama = ?, harga_tunggal = ?, durasi = ?::jsonb, "
                    + "estimasi_hasil = ?::jsonb, maks_orang = ?, deskripsi = ?, "
                    + "tampil_publik = ? WHERE id = ?"
                : "INSERT INTO layanan (id, aktif, dibuat, nama, jenis_harga, harga_tunggal, "
                    + "keterangan_harga, durasi, estimasi_hasil, maks_orang, deskripsi, output, "
                    + "kebutuhan_jadwal, tampil_publik) "
                    + "VALUES (?, true, ?, ?, 'tunggal', ?, 'layanan', ?::jsonb, ?::jsonb, ?, ?, "
                    + "'[]'::jsonb, false, ?)";
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            Integer nilaiHasil = opsional(hasil);
            String jsonDurasi = new JSONObject()
                    .put("nilai", Integer.parseInt(durasi.trim()))
                    .put("satuan", "Menit").toString();
            String jsonHasil = nilaiHasil == null ? null : new JSONObject()
                    .put("nilai", nilaiHasil)
                    .put("satuan", "hari").toString();
            int parameter = 1;
            if (id != null) {
                ps.setString(parameter++, nama.trim());
                ps.setInt(parameter++, Integer.parseInt(harga.trim()));
                ps.setString(parameter++, jsonDurasi);
                ps.setString(parameter++, jsonHasil);
                ps.setObject(parameter++, opsional(maks), java.sql.Types.INTEGER);
                ps.setString(parameter++, deskripsi.trim().isEmpty() ? null : deskripsi.trim());
                ps.setBoolean(parameter++, publik);
                ps.setString(parameter, id);
            } else {
                ps.setString(parameter++, "s" + UUID.randomUUID().toString().replace("-", ""));
                ps.setString(parameter++, OffsetDateTime.now(ZoneId.of("Asia/Jakarta")).toString());
                ps.setString(parameter++, nama.trim());
                ps.setInt(parameter++, Integer.parseInt(harga.trim()));
                ps.setString(parameter++, jsonDurasi);
                ps.setString(parameter++, jsonHasil);
                ps.setObject(parameter++, opsional(maks), java.sql.Types.INTEGER);
                ps.setString(parameter++, deskripsi.trim().isEmpty() ? null : deskripsi.trim());
                ps.setBoolean(parameter, publik);
            }
            ps.executeUpdate();
            return true;
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, "23505".equals(ex.getSQLState())
                    ? "Layanan sudah ada!" : "Gagal menyimpan: " + ex.getMessage());
            return false;
        }
    }

    // True jika nama layanan sudah dipakai layanan lain (tidak peduli huruf besar/kecil
    // dan spasi berlebih). idDiedit = id yang sedang diedit agar tidak dianggap bentrok
    // dengan dirinya sendiri; isi null saat menambah baru.
    static boolean namaSudahAda(JFrame frame, String nama, String idDiedit) {
        String sql = "SELECT 1 FROM layanan "
                + "WHERE LOWER(regexp_replace(TRIM(nama), '\\s+', ' ', 'g')) "
                + "= LOWER(regexp_replace(TRIM(?), '\\s+', ' ', 'g'))"
                + (idDiedit != null ? " AND id <> ?" : "");
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nama);
            if (idDiedit != null) {
                ps.setString(2, idDiedit);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, "Gagal memeriksa nama layanan: " + ex.getMessage());
            return true; // jika gagal memeriksa, jangan lanjut menyimpan
        }
    }

    static boolean hapus(JFrame frame, String id) {
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM layanan WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
            return true;
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(frame, "23503".equals(ex.getSQLState())
                    ? "Layanan tidak bisa dihapus karena masih dipakai data lain (misalnya pemesanan)."
                    : "Gagal menghapus: " + ex.getMessage());
            return false;
        }
    }

    static Integer opsional(String teks) {
        return teks.trim().isEmpty() ? null : Integer.valueOf(teks.trim());
    }

    static String kosong(String teks) {
        return teks == null ? "" : teks;
    }

    // ===== Helper tampilan =====

    // Bingkai isian dengan padding; warna merah saat ada peringatan
    static Border borderField(Color warna) {
        return BorderFactory.createCompoundBorder(
                new LineBorder(warna), BorderFactory.createEmptyBorder(0, 8, 0, 8));
    }

    // Teks peringatan merah kecil di bawah isian (kosong = tidak tampil)
    static JLabel buatPeringatan(int x, int y, int lebar) {
        JLabel label = new JLabel("");
        label.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        label.setForeground(MERAH);
        label.setBounds(x, y, lebar, 14);
        return label;
    }

    // Membatasi ketikan: hurufSaja = huruf dan spasi; selain itu hanya angka 0-9.
    // Karakter yang tidak boleh langsung ditolak dan muncul peringatan di bawah isian.
    // maksDigit = batas jumlah digit; maksNilai > 0 = batas nilai (mis. durasi 120).
    static void pasangFilter(JTextField field, JLabel peringatan, boolean hurufSaja, String pesanSalah,
            int maksDigit, int maksNilai, String pesanMaksNilai) {
        Timer timer = new Timer(2500, e -> {
            peringatan.setText("");
            field.setBorder(borderField(GARIS));
        });
        timer.setRepeats(false);

        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            private void tampilkan(String pesan) {
                peringatan.setText(pesan);
                field.setBorder(borderField(MERAH));
                timer.restart();
            }

            @Override
            public void insertString(FilterBypass fb, int offset, String teks, AttributeSet attr)
                    throws BadLocationException {
                replace(fb, offset, 0, teks, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int panjang, String teks, AttributeSet attr)
                    throws BadLocationException {
                String masuk = teks == null ? "" : teks;
                StringBuilder boleh = new StringBuilder();
                String pesan = null;
                for (char c : masuk.toCharArray()) {
                    boolean ok;
                    if (hurufSaja) {
                        ok = Character.isLetter(c) || c == ' ';
                    } else {
                        ok = c >= '0' && c <= '9';
                        if (c == '-') {
                            pesan = "Tidak boleh minus!";
                            continue;
                        }
                    }
                    if (ok) {
                        boleh.append(c);
                    } else if (pesan == null) {
                        pesan = pesanSalah;
                    }
                }

                String lama = fb.getDocument().getText(0, fb.getDocument().getLength());
                String baru = new StringBuilder(lama).replace(offset, offset + panjang, boleh.toString()).toString();

                if (!hurufSaja) {
                    if (baru.length() > maksDigit) {
                        tampilkan("Maksimal " + maksDigit + " digit!");
                        return;
                    }
                    if (maksNilai > 0 && !baru.isEmpty() && Integer.parseInt(baru) > maksNilai) {
                        tampilkan(pesanMaksNilai);
                        return;
                    }
                }

                if (pesan != null) {
                    tampilkan(pesan);
                } else {
                    peringatan.setText("");
                    field.setBorder(borderField(GARIS));
                }
                if (boleh.length() > 0 || panjang > 0) {
                    super.replace(fb, offset, panjang, boleh.toString(), attr);
                }
            }
        });
    }


    static JLabel buatLabel(String teks, int x, int y, int lebar) {
        JLabel label = new JLabel(teks);
        label.setFont(FONT_LABEL);
        label.setForeground(TEKS);
        label.setBounds(x, y, lebar, 20);
        return label;
    }

    static JTextField buatField(int x, int y, int lebar) {
        JTextField field = new JTextField();
        field.setFont(FONT_ISI);
        field.setBorder(borderField(GARIS));
        field.setBounds(x, y, lebar, 28);
        return field;
    }

    static JCheckBox buatCheck(String teks, boolean pilih, int x, int y, int lebar) {
        JCheckBox check = new JCheckBox(teks, pilih);
        check.setFont(FONT_ISI);
        check.setForeground(TEKS_PUDAR);
        check.setOpaque(false);
        check.setFocusPainted(false);
        check.setBounds(x, y, lebar, 24);
        return check;
    }

    // Tombol datar: biru penuh (solid) atau berbingkai (outline)
    static JButton buatTombol(String teks, Color warna, boolean outline) {
        JButton tombol = new JButton(teks) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Color latar;
                if (!isEnabled()) {
                    latar = new Color(229, 231, 235);
                    setForeground(new Color(156, 163, 175));
                } else if (outline) {
                    latar = getModel().isRollover() ? new Color(235, 241, 255) : Color.WHITE;
                    setForeground(warna);
                } else {
                    latar = getModel().isPressed() ? warna.darker()
                            : getModel().isRollover() ? warna.brighter() : warna;
                    setForeground(Color.WHITE);
                }
                g2.setColor(latar);
                g2.fillRect(0, 0, getWidth(), getHeight());
                if (outline && isEnabled()) {
                    g2.setColor(warna);
                    g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        tombol.setFont(FONT_LABEL);
        tombol.setContentAreaFilled(false);
        tombol.setBorderPainted(false);
        tombol.setFocusPainted(false);
        tombol.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return tombol;
    }

    // ===== Validasi =====

    // Mengembalikan pesan kesalahan, atau null jika semua isian valid
    static String validasi(String nama, String harga, String durasi, String hasil, String maks) {
        // Nama Layanan
        if (nama.trim().isEmpty()) {
            return "Nama Layanan harus diisi!";
        }
        if (!nama.matches(".*\\p{L}.*")) {
            return "Nama Layanan tidak boleh hanya berisi angka, harus mengandung huruf!";
        
        }
        
        // Harga
        if (harga.trim().isEmpty()) {
            return "Harga harus diisi!";
        }
        if (minus(harga)) {
            return "Harga tidak boleh minus!";
        }
        if (!angka(harga)) {
            return "Harga harus berupa angka!";
        }
        if (Integer.parseInt(harga.trim()) == 0) {
            return "Harga tidak boleh 0!";
        }

        // Durasi
        if (durasi.trim().isEmpty()) {
            return "Durasi harus diisi!";
        }
        if (minus(durasi)) {
            return "Durasi tidak boleh minus!";
        }
        if (!angka(durasi)) {
            return "Durasi harus berupa angka!";
        }
        if (Integer.parseInt(durasi.trim()) == 0) {
            return "Durasi tidak boleh 0!";
        }
        if (Integer.parseInt(durasi.trim()) > DURASI_MAKS) {
            return "Durasi maksimal " + DURASI_MAKS + " menit!";
        }

        if (minus(hasil)) {
            return "Hasil (hari) tidak boleh minus!";
        }
        if (minus(maks)) {
            return "Maks. orang tidak boleh minus!";
        }
        if (!hasil.trim().isEmpty() && !angka(hasil) || !maks.trim().isEmpty() && !angka(maks)) {
            return "Hasil dan Maks. orang harus berupa angka!";
        }
        return null;
    }

    // True jika teks adalah bilangan bulat negatif (mis. -5)
    static boolean minus(String teks) {
        try {
            return Integer.parseInt(teks.trim()) < 0;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    // Hanya menerima bilangan bulat tidak negatif
    static boolean angka(String teks) {
        try {
            return Integer.parseInt(teks.trim()) >= 0;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    static String yaTidak(boolean nilai) {
        return nilai ? "Ya" : "Tidak";
    }

}