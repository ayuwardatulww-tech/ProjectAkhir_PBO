package id.ac.polinema.frontend;

import java.awt.Color;
import java.awt.Font;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;

import id.ac.polinema.backend.DBHelper;

public class form_upload_fotografi {

    // Cari id pemesanan dari kode pesanan (null kalau tidak ada)
    private static String cariPemesananId(String kode) {
        String sql = "SELECT id FROM pemesanan WHERE kode = ?";
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("id") : null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void main(String[] args) {
        // warna (disamakan dengan form login)
        Color biru = new Color(41, 98, 255);
        Color latar = new Color(245, 246, 250);
        Color garisCard = new Color(224, 227, 235);
        Color garisInput = new Color(188, 195, 212);
        Color teksGelap = new Color(33, 37, 41);
        Color teksAbu = new Color(107, 114, 128);

        JFrame frame = new JFrame();
        frame.setSize(480, 590);
        frame.setTitle("SIMASIF - Upload File Fotografi");
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.setLayout(null);
        frame.getContentPane().setBackground(latar);

        // GANTI dengan kode dari out_kode hasil fn_buat_pemesanan
        final String kodePesanan = "FLM-261203-00001";
        // id pegawai yang login (sementara dari seed)
        final String idPegawai = "USR-PGW0001";

        // kartu putih
        JPanel card = new JPanel();
        card.setLayout(null);
        card.setBackground(Color.WHITE);
        card.setBounds(40, 30, 385, 440);
        card.setBorder(BorderFactory.createLineBorder(garisCard));
        frame.add(card);

        JLabel lblJudul = new JLabel("SIMASIF", SwingConstants.CENTER);
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblJudul.setForeground(biru);
        lblJudul.setBounds(0, 18, 385, 38);
        card.add(lblJudul);

        JLabel lblSub = new JLabel("Upload file hasil fotografi", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblSub.setForeground(teksAbu);
        lblSub.setBounds(0, 58, 385, 22);
        card.add(lblSub);

        //kotakan info pesanan
        JPanel Info = new JPanel();
        Info.setLayout(null);
        Info.setBackground(latar);
        Info.setBounds(30, 95, 325, 80);
        Info.setBorder(BorderFactory.createLineBorder(garisCard));
        card.add(Info);

        JLabel IbKodePesanan = new JLabel("Kode Pesanan : " + kodePesanan);
        IbKodePesanan.setFont(new Font("Segoe UI", Font.BOLD, 13));
        IbKodePesanan.setForeground(teksGelap);
        IbKodePesanan.setBounds(12, 8, 300, 20);
        Info.add(IbKodePesanan);

        JLabel IbNamaPelanggan = new JLabel("Pelanggan : Ayu Wardatul Widad");
        IbNamaPelanggan.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        IbNamaPelanggan.setForeground(teksGelap);
        IbNamaPelanggan.setBounds(12, 29, 300, 20);
        Info.add(IbNamaPelanggan);

        JLabel IbLayanan = new JLabel("Layanan : Pas Foto");
        IbLayanan.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        IbLayanan.setForeground(teksGelap);
        IbLayanan.setBounds(12, 50, 300, 20);
        Info.add(IbLayanan);

        //button upload file foto
        JLabel gUp = new JLabel("File Foto");
        gUp.setFont(new Font("Segoe UI", Font.BOLD, 15));
        gUp.setForeground(teksGelap);
        gUp.setBounds(30, 190, 325, 22);
        card.add(gUp);

        JButton btnBrowser = new JButton("Browse");
        btnBrowser.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnBrowser.setForeground(biru);
        btnBrowser.setBackground(Color.WHITE);
        btnBrowser.setFocusPainted(false);
        btnBrowser.setBorder(BorderFactory.createLineBorder(biru));
        btnBrowser.setBounds(30, 217, 100, 40);
        card.add(btnBrowser);

        JTextField txtFoto = new JTextField("No file selected");
        txtFoto.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtFoto.setForeground(teksAbu);
        txtFoto.setBackground(Color.WHITE);
        txtFoto.setEditable(false);
        txtFoto.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(garisInput),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        txtFoto.setBounds(138, 217, 217, 40);
        card.add(txtFoto);

        //input catatan
        JLabel IbCatatan = new JLabel("Catatan (Opsional)");
        IbCatatan.setFont(new Font("Segoe UI", Font.BOLD, 15));
        IbCatatan.setForeground(teksGelap);
        IbCatatan.setBounds(30, 275, 325, 22);
        card.add(IbCatatan);

        JTextField txtCatatan = new JTextField();
        txtCatatan.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtCatatan.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(garisInput),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        txtCatatan.setBounds(30, 302, 325, 40);
        card.add(txtCatatan);

        //button kirim file foto
        JButton btnUpload = new JButton("Upload File Foto");
        btnUpload.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btnUpload.setForeground(Color.WHITE);
        btnUpload.setBackground(biru);
        btnUpload.setOpaque(true);
        btnUpload.setContentAreaFilled(true);
        btnUpload.setBorderPainted(false);
        btnUpload.setFocusPainted(false);
        btnUpload.setBounds(30, 365, 325, 50);
        card.add(btnUpload);

        // ===== LOGIKA =====
        final File[] fileDipilih = new File[1];

        // Browse: hanya boleh jpg/jpeg/png
        btnBrowser.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Gambar (jpg, jpeg, png)", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                fileDipilih[0] = chooser.getSelectedFile();
                txtFoto.setText(fileDipilih[0].getName());
                txtFoto.setForeground(teksGelap);
            }
        });

        // Upload: validasi lalu simpan ke database
        btnUpload.addActionListener(e -> {
            File file = fileDipilih[0];
            String catatan = txtCatatan.getText().trim();

            // 1. File wajib dipilih
            if (file == null) {
                JOptionPane.showMessageDialog(frame, "File foto wajib dipilih!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 2. Cek ekstensi
            String nama = file.getName().toLowerCase();
            if (!(nama.endsWith(".jpg") || nama.endsWith(".jpeg") || nama.endsWith(".png"))) {
                JOptionPane.showMessageDialog(frame, "Format file harus JPG atau PNG!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 3. Cek ukuran maks 5 MB
            if (file.length() > 5 * 1024 * 1024) {
                JOptionPane.showMessageDialog(frame, "Ukuran file maksimal 5 MB!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 4. Catatan maks 200 karakter
            if (catatan.length() > 200) {
                JOptionPane.showMessageDialog(frame, "Catatan maksimal 200 karakter!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 5. Kode pesanan harus ada di database
            String pemesananId = cariPemesananId(kodePesanan);
            if (pemesananId == null) {
                JOptionPane.showMessageDialog(frame, "Kode pesanan tidak ditemukan di database!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                // Salin file ke folder uploads/
                File folder = new File("uploads");
                if (!folder.exists()) {
                    folder.mkdirs();
                }
                String namaTersimpan = kodePesanan + "_" + file.getName();
                File tujuan = new File(folder, namaTersimpan);
                Files.copy(file.toPath(), tujuan.toPath(), StandardCopyOption.REPLACE_EXISTING);

                String mime = nama.endsWith(".png") ? "image/png" : "image/jpeg";

                // Simpan ke database (enum perlu di-cast)
                String sql = "INSERT INTO file_fotografi "
                        + "(pemesanan_id, jenis_file, nama_file_asli, nama_file, path_file, "
                        + "mime_type, ukuran_file, status_file, diunggah_oleh) "
                        + "VALUES (?, 'hasil'::jenis_file_fotografi, ?, ?, ?, ?, ?, "
                        + "'tersedia'::status_file_fotografi, ?)";
                boolean berhasil = DBHelper.executeQuery(sql,
                        pemesananId,
                        file.getName(),
                        namaTersimpan,
                        tujuan.getPath(),
                        mime,
                        file.length(),
                        idPegawai);

                if (berhasil) {
                    JOptionPane.showMessageDialog(frame, "File foto berhasil diupload!");
                    fileDipilih[0] = null;
                    txtFoto.setText("No file selected");
                    txtFoto.setForeground(teksAbu);
                    txtCatatan.setText("");
                } else {
                    JOptionPane.showMessageDialog(frame, "Gagal menyimpan ke database!", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Gagal upload: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        frame.setVisible(true);
    }
}