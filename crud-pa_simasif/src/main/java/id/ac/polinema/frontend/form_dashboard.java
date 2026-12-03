package id.ac.polinema.frontend;

import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class form_dashboard {

    public static void main(String[] args) {
        buka();
    }

    // Dipanggil setelah login berhasil
    public static void buka() {
        // warna (disamakan dengan form login)
        Color biru = new Color(41, 98, 255);
        Color latar = new Color(245, 246, 250);
        Color garisCard = new Color(224, 227, 235);
        Color teksAbu = new Color(107, 114, 128);

        JFrame frame = new JFrame("SIMASIF - Dashboard");
        frame.setSize(480, 420);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.setLayout(null);
        frame.getContentPane().setBackground(latar);

        // kartu putih
        JPanel card = new JPanel();
        card.setLayout(null);
        card.setBackground(Color.WHITE);
        card.setBounds(40, 30, 385, 310);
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

        JButton btnLayanan = buatTombol("Kelola Layanan", biru);
        btnLayanan.setBounds(30, 110, 325, 55);
        card.add(btnLayanan);

        JButton btnPelanggan = buatTombol("Kelola Pelanggan", biru);
        btnPelanggan.setBounds(30, 180, 325, 55);
        card.add(btnPelanggan);

        //Menu 1: Kelola Layanan
        btnLayanan.addActionListener(e -> form_Kelola_Layanan.buka());

        // Menu 2: Kelola Pelanggan (upload foto dibuka dari kolom "File Foto")
        btnPelanggan.addActionListener(e -> form_kelola_pelanggan.buka());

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