package id.ac.polinema.frontend;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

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

    // Data satu pesanan
    static class ItemPesanan {
        String id;
        String kode;
        String pelanggan;
        String layanan;

        ItemPesanan(String id, String kode, String pelanggan, String layanan) {
            this.id = id;
            this.kode = kode;
            this.pelanggan = pelanggan;
            this.layanan = layanan;
        }
    }

    // Ambil satu pesanan terbaru yang belum selesai.
    // Kalau pelangganId diisi, hanya pesanan milik pelanggan itu.
    private static ItemPesanan muatPesanan(String pelangganId) {
        String sql = "SELECT p.id, p.kode, pl.nama AS pelanggan, l.nama AS layanan "
                + "FROM pemesanan p "
                + "JOIN pelanggan pl ON pl.id = p.pelanggan_id "
                + "JOIN layanan l ON l.id = p.layanan_id "
                + "WHERE lower(p.status) <> 'selesai' "
                + (pelangganId != null ? "AND p.pelanggan_id = ? " : "")
                + "ORDER BY p.dibuat DESC LIMIT 1";
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (pelangganId != null) {
                ps.setString(1, pelangganId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new ItemPesanan(
                            rs.getString("id"),
                            rs.getString("kode"),
                            rs.getString("pelanggan"),
                            rs.getString("layanan"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private static String muatIdPegawai() throws Exception {
        String sql = "SELECT id FROM users WHERE email = ?";
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, LoginSession.getUsername());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("id");
                }
            }
        }
        throw new Exception("Akun login tidak ditemukan pada tabel users.");
    }
    private static int urutanFotoBerikutnya(String pemesananId) throws Exception {
        String sql = "SELECT COALESCE(MAX(urutan), 0) + 1 FROM file_foto "
                + "WHERE pemesanan_id = ? AND jenis = 'hasil'";
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, pemesananId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // Dijalankan sendiri: tampil pesanan terbaru
    public static void main(String[] args) {
        buka(null, null);
    }

    // Dipanggil dari form Kelola Pelanggan (atau main dengan null)
    public static void buka(String pelangganId, String namaPelanggan) {
        if (!LoginSession.isAuthenticated()) {
            form_login.requireLogin(() -> buka(pelangganId, namaPelanggan));
            return;
        }

        // warna (disamakan dengan form login)
        Color biru = new Color(41, 98, 255);
        Color latar = new Color(245, 246, 250);
        Color garisCard = new Color(224, 227, 235);
        Color garisInput = new Color(188, 195, 212);
        Color teksGelap = new Color(33, 37, 41);
        Color teksAbu = new Color(107, 114, 128);

        JFrame frame = new JFrame();
        frame.setSize(1000, 700);
        frame.setMinimumSize(new Dimension(620, 600));
        frame.setTitle("SIMASIF - Upload File Fotografi");
        frame.setLocationRelativeTo(null);
        // Kalau dibuka dari form lain, menutup jendela ini tidak mematikan seluruh aplikasi
        frame.setDefaultCloseOperation(pelangganId != null ? JFrame.DISPOSE_ON_CLOSE : JFrame.EXIT_ON_CLOSE);
        frame.setResizable(true);
        frame.setLayout(new GridBagLayout());
        frame.getContentPane().setBackground(latar);

        // kartu putih
        JPanel card = new JPanel();
        card.setLayout(null);
        card.setPreferredSize(new Dimension(385, 485));
        card.setBackground(Color.WHITE);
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

        // pesanan yang dipilih (tanpa dropdown)
        final ItemPesanan pesanan = muatPesanan(pelangganId);

        // teks info pesanan, "-" kalau pesanan tidak ada (dihitung sekali)
        final String txtKode = pesanan != null ? pesanan.kode : "-";
        final String txtPelanggan = pesanan != null ? pesanan.pelanggan : "-";
        final String txtLayanan = pesanan != null ? pesanan.layanan : "-";

        JLabel IbPesanan = new JLabel("Pesanan Dipilih");
        IbPesanan.setFont(new Font("Segoe UI", Font.BOLD, 15));
        IbPesanan.setForeground(teksGelap);
        IbPesanan.setBounds(30, 95, 325, 22);
        card.add(IbPesanan);

        //kotakan info pesanan
        JPanel Info = new JPanel();
        Info.setLayout(null);
        Info.setBackground(latar);
        Info.setBounds(30, 122, 325, 80);
        Info.setBorder(BorderFactory.createLineBorder(garisCard));
        card.add(Info);

        JLabel IbKodePesanan = new JLabel("Kode Pesanan : " + txtKode);
        IbKodePesanan.setFont(new Font("Segoe UI", Font.BOLD, 13));
        IbKodePesanan.setForeground(teksGelap);
        IbKodePesanan.setBounds(12, 8, 300, 20);
        Info.add(IbKodePesanan);

        JLabel IbNamaPelanggan = new JLabel("Pelanggan : " + txtPelanggan);
        IbNamaPelanggan.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        IbNamaPelanggan.setForeground(teksGelap);
        IbNamaPelanggan.setBounds(12, 29, 300, 20);
        Info.add(IbNamaPelanggan);

        JLabel IbLayanan = new JLabel("Layanan : " + txtLayanan);
        IbLayanan.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        IbLayanan.setForeground(teksGelap);
        IbLayanan.setBounds(12, 50, 300, 20);
        Info.add(IbLayanan);

        //button upload file foto
        JLabel gUp = new JLabel("File Foto");
        gUp.setFont(new Font("Segoe UI", Font.BOLD, 15));
        gUp.setForeground(teksGelap);
        gUp.setBounds(30, 217, 325, 22);
        card.add(gUp);

        JButton btnBrowser = new JButton("Browse");
        btnBrowser.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnBrowser.setForeground(biru);
        btnBrowser.setBackground(Color.WHITE);
        btnBrowser.setFocusPainted(false);
        btnBrowser.setBorder(BorderFactory.createLineBorder(biru));
        btnBrowser.setBounds(30, 244, 100, 40);
        card.add(btnBrowser);

        JTextField txtFoto = new JTextField("No file selected");
        txtFoto.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtFoto.setForeground(teksAbu);
        txtFoto.setBackground(Color.WHITE);
        txtFoto.setEditable(false);
        txtFoto.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(garisInput),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        txtFoto.setBounds(138, 244, 217, 40);
        card.add(txtFoto);

        //input catatan
        JLabel IbCatatan = new JLabel("Catatan (Opsional)");
        IbCatatan.setFont(new Font("Segoe UI", Font.BOLD, 15));
        IbCatatan.setForeground(teksGelap);
        IbCatatan.setBounds(30, 302, 325, 22);
        card.add(IbCatatan);

        JTextField txtCatatan = new JTextField();
        txtCatatan.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtCatatan.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(garisInput),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        txtCatatan.setBounds(30, 329, 325, 40);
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
        btnUpload.setBounds(30, 400, 325, 50);
        // Tidak ada pesanan = tombol upload tidak aktif
        btnUpload.setEnabled(pesanan != null);
        card.add(btnUpload);

        // ===== LOGIKA =====
        final File[] fileDipilih = new File[1];
        // Browse: pastikan ekstensi gambar yang dipilih didukung.
        btnBrowser.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Gambar & PDF (jpg, jpeg, png, pdf)", "jpg", "jpeg", "png", "pdf"));
            if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                File f = chooser.getSelectedFile();
                String namaFile = f.getName().toLowerCase();
                if (!namaFile.endsWith(".png") && !namaFile.endsWith(".jpg")
                        && !namaFile.endsWith(".jpeg") && !namaFile.endsWith(".pdf")) {
                    JOptionPane.showMessageDialog(frame, "Format file harus JPG atau PNG!", "Validasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                
                fileDipilih[0] = f;
                txtFoto.setText(f.getName());
                txtFoto.setForeground(teksGelap);
            }
        });

        // Upload: validasi lalu simpan ke database
        btnUpload.addActionListener(e -> {
            if (pesanan == null) {
                JOptionPane.showMessageDialog(frame, "Tidak ada pesanan untuk diunggah.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            File file = fileDipilih[0];
            String catatan = txtCatatan.getText().trim();

            // 1. File wajib dipilih
            if (file == null) {
                JOptionPane.showMessageDialog(frame, "File foto wajib dipilih!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 2. Cek ukuran maks 5 MB
            if (file.length() > 5 * 1024 * 1024) {
                JOptionPane.showMessageDialog(frame, "Ukuran file maksimal 5 MB!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 3. Catatan maks 200 karakter
            if (catatan.length() > 200) {
                JOptionPane.showMessageDialog(frame, "Catatan maksimal 200 karakter!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            File tujuan = null;
            try {
                // Salin file ke folder uploads/
                File folder = new File("uploads");
                if (!folder.exists()) {
                    folder.mkdirs();
                }
                // timestamp supaya file bernama sama tidak saling menimpa
                String namaTersimpan = pesanan.kode + "_" + System.currentTimeMillis() + "_" + file.getName();
                tujuan = new File(folder, namaTersimpan);
                Files.copy(file.toPath(), tujuan.toPath(), StandardCopyOption.REPLACE_EXISTING);

                String sql = "INSERT INTO file_foto "
                        + "(id, pemesanan_id, jenis, file, caption, ket, urutan, dibuat, pegawai, nama_asli, ukuran) "
                        + "VALUES (?, ?, 'hasil', ?, ?, ?, ?, ?, ?, ?, ?)";
                boolean berhasil = DBHelper.executeQuery(sql,
                        "f" + UUID.randomUUID().toString().replace("-", ""),
                        pesanan.id,
                        tujuan.getPath(),
                        "",
                        catatan,
                        urutanFotoBerikutnya(pesanan.id),
                        OffsetDateTime.now(ZoneId.of("Asia/Jakarta")).toString(),
                        muatIdPegawai(),
                        file.getName(),
                        file.length());

                // Gagal simpan DB dianggap error, ditangani di satu catch saja
                if (!berhasil) {
                    throw new Exception("Gagal menyimpan ke database!");
                }

                JOptionPane.showMessageDialog(frame, "File telah diupload!", "Berhasil",
                        JOptionPane.INFORMATION_MESSAGE);
                frame.dispose(); // tutup form upload
            } catch (Exception ex) {
                // Hapus file yang sudah terlanjur disalin supaya tidak jadi file yatim
                if (tujuan != null && tujuan.exists()) {
                    tujuan.delete();
                }
                JOptionPane.showMessageDialog(frame, "Gagal upload: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        frame.setVisible(true);
    }

}
    //MuatPesanan jadi 3

    //static class ItemPesanan {
    // String id, kode, pelanggan, layanan;

    // ItemPesanan(String id, String kode, String pelanggan, String layanan) {
    //     this.id = id;
    //     this.kode = kode;
    //     this.pelanggan = pelanggan;
    //     this.layanan = layanan;
    // }

    // @Override
    // public String toString() {
    //     return kode + " - " + pelanggan + " (" + layanan + ")";
    // }

    // private static ItemPesanan muatPesanan(String pelangganId) {
    //     String sql = "SELECT p.id, p.kode, pl.nama AS pelanggan, l.nama AS layanan "
    //             + "FROM pemesanan p "
    //             + "JOIN pelanggan pl ON pl.id = p.pelanggan_id "
    //             + "JOIN layanan l ON l.id = p.layanan_id "
    //             + "WHERE lower(p.status) <> 'selesai' "
    //             + (pelangganId != null ? "AND p.pelanggan_id = ? " : "")
    //             + "ORDER BY p.dibuat DESC LIMIT 1";
    //     try (Connection c = DBHelper.getConnection();
    //          PreparedStatement ps = c.prepareStatement(sql)) {
    //         if (pelangganId != null) {
    //             ps.setString(1, pelangganId);
    //         }
    //         try (ResultSet rs = ps.executeQuery()) {
    //             while (rs.next()) {
    //                 daftar.add(new ItemPesanan(
    //                         rs.getString("id"),
    //                         rs.getString("kode"),
    //                         rs.getString("pelanggan"),
    //                         rs.getString("layanan")));
    //             }
    //         }
    //     } catch (Exception e) {
    //         e.printStackTrace();
    //     }
    //     return daftar;
    // }
