package id.ac.polinema.frontend;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;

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
import javax.swing.SwingConstants;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;

public class form_Kelola_Layanan {
    static DefaultTableModel model;
    static JTable tabel;
    static int selectedRow = -1; // atribut kelas, supaya bisa dipakai di lambda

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
        JFrame frame = new JFrame();
        frame.setTitle("SIMASIF - Kelola Layanan");
        frame.getContentPane().setBackground(LATAR);
        frame.getContentPane().setPreferredSize(new Dimension(540, 554));
        frame.setLayout(null);
        frame.setResizable(false);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Kartu putih di tengah, seperti kotak login
        JPanel card = new JPanel(null);
        card.setBackground(Color.WHITE);
        card.setBorder(new LineBorder(new Color(220, 224, 230)));
        card.setBounds(30, 20, 480, 514);
        frame.add(card);

        // Judul
        JLabel judul = new JLabel("Kelola Layanan", SwingConstants.CENTER);
        judul.setFont(new Font("Segoe UI", Font.BOLD, 24));
        judul.setForeground(BIRU);
        judul.setBounds(30, 12, 420, 32);
        card.add(judul);

        JLabel subjudul = new JLabel("Tambah, ubah, atau hapus layanan studio", SwingConstants.CENTER);
        subjudul.setFont(FONT_ISI);
        subjudul.setForeground(TEKS_PUDAR);
        subjudul.setBounds(30, 44, 420, 18);
        card.add(subjudul);

        // Nama Layanan (lebar penuh)
        card.add(buatLabel("Nama Layanan *", 30, 72, 420));
        JTextField txtNama = buatField(30, 92, 420);
        card.add(txtNama);

        // Harga | Durasi
        card.add(buatLabel("Harga (Rp) *", 30, 128, 200));
        JTextField txtHarga = buatField(30, 148, 200);
        card.add(txtHarga);

        card.add(buatLabel("Durasi (menit) *", 250, 128, 200));
        JTextField txtDurasi = buatField(250, 148, 200);
        card.add(txtDurasi);

        JCheckBox chkMulai = buatCheck("Harga \"Mulai dari\"", false, 30, 180, 180);
        card.add(chkMulai);

        // Hasil | Maks
        card.add(buatLabel("Hasil (hari), boleh kosong", 30, 208, 200));
        JTextField txtHasil = buatField(30, 228, 200);
        card.add(txtHasil);

        card.add(buatLabel("Maks. orang, boleh kosong", 250, 208, 200));
        JTextField txtMaks = buatField(250, 228, 200);
        card.add(txtMaks);

        // Poin hasil layanan
        card.add(buatLabel("Poin hasil layanan", 30, 264, 420));
        JTextArea txtPoin = new JTextArea();
        txtPoin.setFont(FONT_ISI);
        txtPoin.setMargin(new java.awt.Insets(6, 8, 6, 8));
        JScrollPane scrollPoin = new JScrollPane(txtPoin);
        scrollPoin.setBorder(new LineBorder(GARIS));
        scrollPoin.setBounds(30, 284, 420, 44);
        card.add(scrollPoin);

        JCheckBox chkAktif = buatCheck("Tampilkan pada layanan publik", true, 215, 180, 235);
        card.add(chkAktif);

        // Tombol CRUD
        JButton btnCreate = buatTombol("Create", BIRU, false);
        JButton btnUpdate = buatTombol("Update", BIRU, false);
        JButton btnDelete = buatTombol("Delete", MERAH, false);

        btnUpdate.setEnabled(false);
        btnDelete.setEnabled(false);

        btnCreate.setBounds(30, 340, 130, 36);
        btnUpdate.setBounds(175, 340, 130, 36);
        btnDelete.setBounds(320, 340, 130, 36);

        card.add(btnCreate);
        card.add(btnUpdate);
        card.add(btnDelete);

        // Tabel (sel tidak bisa diedit langsung)
        String[] kolom = {"Nama", "Harga", "Mulai", "Durasi", "Hasil", "Maks", "Poin", "Publik"};
        model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        isiDataDummy();
        tabel = new JTable(model);
        tabel.setAutoResizeMode(JTable.AUTO_RESIZE_OFF); // bisa digeser ke samping
        tabel.setFont(FONT_ISI);
        tabel.setForeground(TEKS);
        tabel.setRowHeight(26);
        tabel.setGridColor(new Color(230, 233, 238));
        tabel.setSelectionBackground(new Color(219, 230, 255));
        tabel.setSelectionForeground(TEKS);
        tabel.getTableHeader().setFont(FONT_LABEL);
        tabel.getTableHeader().setBackground(LATAR);
        tabel.getTableHeader().setForeground(TEKS);
        tabel.getTableHeader().setReorderingAllowed(false);
        int[] lebar = {130, 80, 60, 70, 60, 60, 160, 60};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        JScrollPane scrollPane = new JScrollPane(tabel);
        scrollPane.setBorder(new LineBorder(GARIS));
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.setBounds(30, 388, 310, 110);
        card.add(scrollPane);

        // Tombol Edit dan View
        JButton btnEdit = buatTombol("Edit", BIRU, true);
        JButton btnView = buatTombol("View", BIRU, true);

        btnEdit.setBounds(355, 388, 95, 32);
        btnView.setBounds(355, 428, 95, 32);

        card.add(btnEdit);
        card.add(btnView);

        // Mengembalikan form ke keadaan awal
        Runnable resetForm = () -> {
            txtNama.setText("");
            txtHarga.setText("");
            txtDurasi.setText("");
            txtHasil.setText("");
            txtMaks.setText("");
            txtPoin.setText("");
            chkMulai.setSelected(false);
            chkAktif.setSelected(true);
            selectedRow = -1;
            tabel.clearSelection();
            btnCreate.setEnabled(true);
            btnUpdate.setEnabled(false);
            btnDelete.setEnabled(false);
        };

        // CREATE
        btnCreate.addActionListener(e -> {
            String pesan = validasi(txtNama.getText(), txtHarga.getText(), txtDurasi.getText(),
                    txtHasil.getText(), txtMaks.getText());
            if (pesan != null) {
                JOptionPane.showMessageDialog(frame, pesan);
                return;
            }

            model.addRow(new Object[]{txtNama.getText().trim(), txtHarga.getText().trim(),
                yaTidak(chkMulai.isSelected()), txtDurasi.getText().trim(), txtHasil.getText().trim(),
                txtMaks.getText().trim(), txtPoin.getText().trim(), yaTidak(chkAktif.isSelected())});
            resetForm.run();
        });

        // VIEW
        btnView.addActionListener(e -> {
            int row = tabel.getSelectedRow();

            if (row == -1) {
                JOptionPane.showMessageDialog(frame, "Pilih dulu satu baris di tabel!");
                return;
            }

            StringBuilder detail = new StringBuilder();
            for (int i = 0; i < model.getColumnCount(); i++) {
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

            selectedRow = row;
            txtNama.setText(model.getValueAt(row, 0).toString());
            txtHarga.setText(model.getValueAt(row, 1).toString());
            chkMulai.setSelected(model.getValueAt(row, 2).equals("Ya"));
            txtDurasi.setText(model.getValueAt(row, 3).toString());
            txtHasil.setText(model.getValueAt(row, 4).toString());
            txtMaks.setText(model.getValueAt(row, 5).toString());
            txtPoin.setText(model.getValueAt(row, 6).toString());
            chkAktif.setSelected(model.getValueAt(row, 7).equals("Ya"));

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

            Object[] data = {txtNama.getText().trim(), txtHarga.getText().trim(),
                yaTidak(chkMulai.isSelected()), txtDurasi.getText().trim(), txtHasil.getText().trim(),
                txtMaks.getText().trim(), txtPoin.getText().trim(), yaTidak(chkAktif.isSelected())};
            for (int i = 0; i < data.length; i++) {
                model.setValueAt(data[i], selectedRow, i);
            }
            resetForm.run();
        });

        // DELETE
        btnDelete.addActionListener(e -> {
            model.removeRow(selectedRow);
            resetForm.run();
        });

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // Data contoh layanan studio foto (urutan: Nama, Harga, Mulai, Durasi, Hasil, Maks, Poin, Publik)
    static void isiDataDummy() {
        model.addRow(new Object[]{"Foto Wisuda", "150000", "Tidak", "60", "3", "2",
            "10 foto edit, 1 cetak 10R", "Ya"});
        model.addRow(new Object[]{"Foto Prewedding", "1500000", "Ya", "120", "7", "2",
            "30 foto edit, album 20 halaman", "Ya"});
        model.addRow(new Object[]{"Pas Foto", "35000", "Tidak", "15", "1", "1",
            "4 lembar ukuran 3x4", "Ya"});
        model.addRow(new Object[]{"Foto Keluarga", "350000", "Tidak", "60", "2", "8",
            "15 foto edit, 1 cetak 12R", "Ya"});
        model.addRow(new Object[]{"Foto Produk", "500000", "Ya", "90", "3", "",
            "20 foto edit, latar putih", "Ya"});
        model.addRow(new Object[]{"Foto Ulang Tahun", "250000", "Tidak", "45", "", "",
            "", "Tidak"});
    }

    // ===== Helper tampilan =====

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
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(GARIS), BorderFactory.createEmptyBorder(0, 8, 0, 8)));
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