package id.ac.polinema.frontend;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.NumberFormat;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import id.ac.polinema.backend.DBHelper;

public class form_dashboard {

    private static DefaultTableModel model;
    private static JLabel lblInfo;

    public static void main(String[] args) {
        form_login.requireLogin(form_dashboard::buka);
    }

    // Isi tabel layanan dari database (hanya layanan yang aktif)
    private static void muatLayanan(JFrame frame) {
        String sql = "SELECT l.nama, l.jenis_harga, l.harga_tunggal, "
                + "(SELECT MIN(h.harga) FROM layanan_harga h WHERE h.layanan_id = l.id) AS harga_min, "
                + "l.durasi_nilai, l.durasi_satuan "
                + "FROM layanan l WHERE l.aktif ORDER BY l.nama";
        NumberFormat rupiah = NumberFormat.getInstance(Locale.forLanguageTag("id-ID"));
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            model.setRowCount(0);
            while (rs.next()) {
                String harga;
                if ("tunggal".equals(rs.getString("jenis_harga"))) {
                    harga = "Rp " + rupiah.format(rs.getBigDecimal("harga_tunggal").longValue());
                } else {
                    java.math.BigDecimal min = rs.getBigDecimal("harga_min");
                    harga = min == null ? "-" : "Mulai Rp " + rupiah.format(min.longValue());
                }
                String durasi = rs.getInt("durasi_nilai") + " " + rs.getString("durasi_satuan");
                model.addRow(new Object[]{rs.getString("nama"), harga, durasi});
            }
            lblInfo.setText(model.getRowCount() + " layanan tersedia");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(frame, "Gagal memuat layanan: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Dipanggil setelah login berhasil
    public static void buka() {
        // warna (disamakan dengan form login)
        Color biru = new Color(41, 98, 255);
        Color latar = new Color(245, 246, 250);
        Color garisCard = new Color(224, 227, 235);
        Color garisInput = new Color(188, 195, 212);
        Color teksGelap = new Color(33, 37, 41);
        Color teksAbu = new Color(107, 114, 128);

        JFrame frame = new JFrame("SIMASIF - Dashboard");
        frame.setSize(480, 650);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.setLayout(null);
        frame.getContentPane().setBackground(latar);

        // kartu putih
        JPanel card = new JPanel();
        card.setLayout(null);
        card.setBackground(Color.WHITE);
        card.setBounds(40, 30, 385, 540);
        card.setBorder(BorderFactory.createLineBorder(garisCard));
        frame.add(card);

        JLabel lblJudul = new JLabel("SIMASIF", SwingConstants.CENTER);
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblJudul.setForeground(biru);
        lblJudul.setBounds(0, 18, 385, 38);
        card.add(lblJudul);

        JLabel lblSub = new JLabel("Dashboard - pilih menu", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblSub.setForeground(teksAbu);
        lblSub.setBounds(0, 58, 385, 22);
        card.add(lblSub);

        // daftar layanan (dari database)
        JLabel lblLayanan = new JLabel("Layanan Studio");
        lblLayanan.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblLayanan.setForeground(teksGelap);
        lblLayanan.setBounds(30, 92, 325, 22);
        card.add(lblLayanan);

        model = new DefaultTableModel(new String[]{"Layanan", "Harga", "Durasi"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tabel = new JTable(model);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabel.setForeground(teksGelap);
        tabel.setRowHeight(26);
        tabel.setGridColor(new Color(0xE9ECF3));
        tabel.setSelectionBackground(new Color(0xDCE6FF));
        tabel.setSelectionForeground(teksGelap);
        tabel.setShowVerticalLines(false);

        DefaultTableCellRenderer tengah = new DefaultTableCellRenderer();
        tengah.setHorizontalAlignment(SwingConstants.CENTER);
        tabel.getColumnModel().getColumn(2).setCellRenderer(tengah);
        int[] lebar = {140, 120, 65};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        JTableHeader header = tabel.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(new Color(0xF4F5FA));
        header.setForeground(teksGelap);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(100, 30));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.CENTER);

        JScrollPane scrollPane = new JScrollPane(tabel);
        scrollPane.setBorder(BorderFactory.createLineBorder(garisInput));
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.setBounds(30, 118, 325, 250);
        card.add(scrollPane);

        lblInfo = new JLabel("", SwingConstants.CENTER);
        lblInfo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblInfo.setForeground(teksAbu);
        lblInfo.setBounds(30, 372, 325, 18);
        card.add(lblInfo);

        // menu
        JButton btnLayanan = buatTombol("Kelola Layanan", biru);
        btnLayanan.setBounds(30, 405, 325, 50);
        card.add(btnLayanan);

        JButton btnPelanggan = buatTombol("Kelola Pelanggan", biru);
        btnPelanggan.setBounds(30, 465, 325, 50);
        card.add(btnPelanggan);

        //Menu 1: Kelola Layanan
        btnLayanan.addActionListener(e -> form_Kelola_Layanan.buka());

        // Menu 2: Kelola Pelanggan (upload foto dibuka dari kolom "File Foto")
        btnPelanggan.addActionListener(e -> form_kelola_pelanggan.buka());

        // daftar layanan diperbarui tiap dashboard kembali aktif
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                muatLayanan(frame);
            }
        });

        frame.setVisible(true);
    }

    private static JButton buatTombol(String teks, Color warna) {
        JButton btn = new JButton(teks);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btn.setForeground(Color.WHITE);
        btn.setBackground(warna);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        return btn;
    }
    
}