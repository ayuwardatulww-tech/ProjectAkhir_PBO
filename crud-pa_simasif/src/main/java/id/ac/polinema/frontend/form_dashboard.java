package id.ac.polinema.frontend;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.border.LineBorder;

import id.ac.polinema.backend.DBHelper;

public class form_dashboard {

    private static final Color BIRU = new Color(41, 98, 255);
    private static final Color LATAR = new Color(245, 247, 250);
    private static final Color TEKS = new Color(33, 37, 41);
    private static final Color ABU = new Color(107, 114, 128);
    private static final Color KUNING = new Color(245, 224, 0);

    private static final List<LayananDashboard> layanan = new ArrayList<>();
    private static JPanel serviceGrid;
    private static JScrollPane serviceScroll;
    private static JTextField txtCari;
    private static JComboBox<String> cmbStatus;
    private static JLabel lblInfo;
    private static JLabel lblTotal;
    private static JLabel lblAktif;
    private static JLabel lblNonaktif;

    private static final class LayananDashboard {
        private final String nama;
        private final String harga;
        private final String durasi;
        private final String deskripsi;
        private final String jenisHarga;
        private final boolean aktif;
        private final boolean tampilPublik;

        private LayananDashboard(String nama, String harga, String durasi, String deskripsi,
                String jenisHarga, boolean aktif, boolean tampilPublik) {
            this.nama = nama;
            this.harga = harga;
            this.durasi = durasi;
            this.deskripsi = deskripsi;
            this.jenisHarga = jenisHarga;
            this.aktif = aktif;
            this.tampilPublik = tampilPublik;
        }
    }

    public static void main(String[] args) {
        form_login.requireLogin(form_dashboard::buka);
    }

    private static void muatLayanan(JFrame frame) {
        String sql = "SELECT l.nama, l.jenis_harga, l.harga_tunggal, "
                + "(SELECT MIN(h.harga) FROM layanan_harga h WHERE h.layanan_id = l.id) AS harga_min, "
                + "l.durasi_nilai, l.durasi_satuan, l.deskripsi, l.aktif, l.tampil_publik "
                + "FROM layanan l ORDER BY l.nama";
        NumberFormat rupiah = NumberFormat.getInstance(Locale.forLanguageTag("id-ID"));
        List<LayananDashboard> data = new ArrayList<>();

        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String harga;
                if ("tunggal".equals(rs.getString("jenis_harga"))) {
                    java.math.BigDecimal nilai = rs.getBigDecimal("harga_tunggal");
                    harga = nilai == null ? "-" : "Rp " + rupiah.format(nilai.longValue());
                } else {
                    java.math.BigDecimal min = rs.getBigDecimal("harga_min");
                    harga = min == null ? "-" : "Mulai Rp " + rupiah.format(min.longValue());
                }

                String durasi = rs.getInt("durasi_nilai") + " " + rs.getString("durasi_satuan");
                data.add(new LayananDashboard(
                        rs.getString("nama"),
                        harga,
                        durasi,
                        rs.getString("deskripsi"),
                        rs.getString("jenis_harga"),
                        rs.getBoolean("aktif"),
                        rs.getBoolean("tampil_publik")));
            }

            layanan.clear();
            layanan.addAll(data);
            perbaruiRingkasan();
            renderCards();
            lblInfo.setText(data.size() + " layanan ditemukan");
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(frame, "Gagal memuat layanan: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void perbaruiRingkasan() {
        long aktif = layanan.stream().filter(item -> item.aktif).count();
        lblTotal.setText(String.valueOf(layanan.size()));
        lblAktif.setText(String.valueOf(aktif));
        lblNonaktif.setText(String.valueOf(layanan.size() - aktif));
    }

    private static void renderCards() {
        serviceGrid.removeAll();
        String kataKunci = txtCari.getText().trim().toLowerCase(Locale.ROOT);
        String status = (String) cmbStatus.getSelectedItem();
        int ditampilkan = 0;

        for (LayananDashboard item : layanan) {
            boolean cocokStatus = "Semua".equals(status)
                    || ("Aktif".equals(status) && item.aktif)
                    || ("Nonaktif".equals(status) && !item.aktif);
            boolean cocokCari = item.nama.toLowerCase(Locale.ROOT).contains(kataKunci)
                    || (item.deskripsi != null && item.deskripsi.toLowerCase(Locale.ROOT).contains(kataKunci));
            if (!cocokStatus || !cocokCari) {
                continue;
            }

            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = ditampilkan % 2;
            constraints.gridy = ditampilkan / 2;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.anchor = GridBagConstraints.NORTH;
            constraints.insets = new Insets(0, 0, 14, 14);
            serviceGrid.add(buatKartuLayanan(item), constraints);
            ditampilkan++;
        }

        if (ditampilkan == 0) {
            JLabel empty = new JLabel("Tidak ada layanan yang cocok.", SwingConstants.CENTER);
            empty.setForeground(ABU);
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = 0;
            constraints.gridwidth = 2;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.insets = new Insets(28, 8, 28, 8);
            serviceGrid.add(empty, constraints);
        } else {
            GridBagConstraints filler = new GridBagConstraints();
            filler.gridx = 0;
            filler.gridy = (ditampilkan + 1) / 2;
            filler.gridwidth = 2;
            filler.weightx = 1;
            filler.weighty = 1;
            filler.fill = GridBagConstraints.BOTH;
            serviceGrid.add(new JPanel(), filler);
        }

        serviceGrid.revalidate();
        serviceGrid.repaint();
        serviceScroll.getVerticalScrollBar().setValue(0);
    }

    private static JPanel buatKartuLayanan(LayananDashboard item) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(Color.WHITE);
        card.setPreferredSize(new Dimension(300, 225));
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(220, 225, 232)),
                BorderFactory.createEmptyBorder(0, 0, 0, 0)));

        JPanel banner = new JPanel(new BorderLayout());
        banner.setBackground(new Color(232, 239, 255));
        banner.setPreferredSize(new Dimension(300, 54));
        JLabel initial = new JLabel(item.nama.substring(0, 1).toUpperCase(Locale.ROOT), SwingConstants.CENTER);
        initial.setFont(new Font("Segoe UI", Font.BOLD, 28));
        initial.setForeground(BIRU);
        banner.add(initial, BorderLayout.CENTER);
        card.add(banner, BorderLayout.NORTH);

        JPanel details = new JPanel(new BorderLayout(0, 8));
        details.setBackground(Color.WHITE);
        details.setBorder(BorderFactory.createEmptyBorder(12, 14, 10, 14));

        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        JLabel name = new JLabel(item.nama);
        name.setFont(new Font("Segoe UI", Font.BOLD, 17));
        name.setForeground(TEKS);
        JLabel price = new JLabel(item.harga, SwingConstants.RIGHT);
        price.setFont(new Font("Segoe UI", Font.BOLD, 14));
        price.setForeground(TEKS);
        titleRow.add(name, BorderLayout.CENTER);
        titleRow.add(price, BorderLayout.EAST);

        JTextArea description = new JTextArea(item.deskripsi == null || item.deskripsi.trim().isEmpty()
                ? "Belum ada deskripsi layanan." : item.deskripsi.trim());
        description.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        description.setForeground(ABU);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setEditable(false);
        description.setOpaque(false);
        description.setFocusable(false);

        JPanel metadata = new JPanel(new BorderLayout(8, 0));
        metadata.setOpaque(false);
        JLabel duration = new JLabel(item.durasi);
        duration.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        duration.setForeground(ABU);
        JLabel type = new JLabel("tunggal".equals(item.jenisHarga) ? "Harga tetap" : "Harga bertingkat",
                SwingConstants.RIGHT);
        type.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        type.setForeground(ABU);
        metadata.add(duration, BorderLayout.WEST);
        metadata.add(type, BorderLayout.EAST);

        JPanel text = new JPanel(new BorderLayout(0, 8));
        text.setOpaque(false);
        text.add(titleRow, BorderLayout.NORTH);
        text.add(description, BorderLayout.CENTER);
        text.add(metadata, BorderLayout.SOUTH);
        details.add(text, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        String statusText = item.aktif ? "Aktif" : "Nonaktif";
        String visibilityText = item.tampilPublik ? "Tampil di layanan publik" : "Tidak tampil di publik";
        JLabel visibility = new JLabel(statusText + " | " + visibilityText);
        visibility.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        visibility.setForeground(item.aktif ? new Color(42, 133, 87) : ABU);
        JButton manage = buatTombol("Kelola", BIRU);
        manage.setPreferredSize(new Dimension(92, 32));
        manage.setFont(new Font("Segoe UI", Font.BOLD, 12));
        manage.addActionListener(e -> form_Kelola_Layanan.buka());
        footer.add(visibility, BorderLayout.CENTER);
        footer.add(manage, BorderLayout.EAST);
        details.add(footer, BorderLayout.SOUTH);
        card.add(details, BorderLayout.CENTER);

        return card;
    }

    public static void buka() {
        JFrame frame = new JFrame("SIMASIF - Dashboard");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(900, 650));
        frame.setSize(1000, 720);
        frame.setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(LATAR);
        frame.setContentPane(root);

        JPanel sidebar = buatSidebar(frame);
        root.add(sidebar, BorderLayout.WEST);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(LATAR);
        content.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));
        root.add(content, BorderLayout.CENTER);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JLabel title = new JLabel("Manajemen Katalog Layanan Foto Studio");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(TEKS);
        JLabel subtitle = new JLabel("Kelola daftar layanan, harga, durasi, dan informasi untuk pelanggan.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(ABU);
        top.add(title);
        top.add(Box.createVerticalStrut(3));
        top.add(subtitle);
        top.add(Box.createVerticalStrut(14));

        JPanel metrics = new JPanel(new java.awt.GridLayout(1, 3, 10, 0));
        metrics.setOpaque(false);
        lblTotal = new JLabel("0");
        lblAktif = new JLabel("0");
        lblNonaktif = new JLabel("0");
        metrics.add(buatKartuRingkasan("Total Layanan", lblTotal, "Semua layanan"));
        metrics.add(buatKartuRingkasan("Layanan Aktif", lblAktif, "Tersedia untuk dikelola"));
        metrics.add(buatKartuRingkasan("Nonaktif", lblNonaktif, "Tidak ditampilkan aktif"));
        top.add(metrics);
        top.add(Box.createVerticalStrut(12));

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setBackground(Color.WHITE);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(224, 227, 235)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        txtCari = new JTextField();
        txtCari.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtCari.setToolTipText("Cari nama atau deskripsi layanan");
        txtCari.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(220, 225, 232)),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        cmbStatus = new JComboBox<>(new String[]{"Semua", "Aktif", "Nonaktif"});
        cmbStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbStatus.setPreferredSize(new Dimension(120, 34));
        toolbar.add(txtCari, BorderLayout.CENTER);
        toolbar.add(cmbStatus, BorderLayout.EAST);
        top.add(toolbar);
        top.add(Box.createVerticalStrut(12));

        JPanel section = new JPanel(new BorderLayout(8, 5));
        section.setOpaque(false);
        JPanel sectionTitles = new JPanel();
        sectionTitles.setLayout(new BoxLayout(sectionTitles, BoxLayout.Y_AXIS));
        sectionTitles.setOpaque(false);
        JLabel sectionTitle = new JLabel("Daftar Layanan Studio");
        sectionTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        sectionTitle.setForeground(TEKS);
        JLabel sectionDescription = new JLabel("Pilih layanan untuk mengelola detail dan harga.");
        sectionDescription.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sectionDescription.setForeground(ABU);
        sectionTitles.add(sectionTitle);
        sectionTitles.add(sectionDescription);
        section.add(sectionTitles, BorderLayout.CENTER);

        JPanel sectionButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        sectionButtons.setOpaque(false);
        JButton btnLayanan = buatTombol("+ Tambah / Kelola", BIRU);
        btnLayanan.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnLayanan.addActionListener(e -> form_Kelola_Layanan.buka());
        JButton btnPelanggan = buatTombol("Pelanggan", new Color(75, 85, 99));
        btnPelanggan.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnPelanggan.addActionListener(e -> form_kelola_pelanggan.buka());
        sectionButtons.add(btnLayanan);
        sectionButtons.add(btnPelanggan);
        section.add(sectionButtons, BorderLayout.EAST);
        top.add(section);
        content.add(top, BorderLayout.NORTH);

        serviceGrid = new JPanel(new GridBagLayout());
        serviceGrid.setBackground(LATAR);
        serviceScroll = new JScrollPane(serviceGrid);
        serviceScroll.setBorder(BorderFactory.createEmptyBorder());
        serviceScroll.getViewport().setBackground(LATAR);
        serviceScroll.getVerticalScrollBar().setUnitIncrement(18);
        content.add(serviceScroll, BorderLayout.CENTER);

        lblInfo = new JLabel("Memuat layanan...");
        lblInfo.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblInfo.setForeground(ABU);
        content.add(lblInfo, BorderLayout.SOUTH);

        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                renderCards();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                renderCards();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                renderCards();
            }
        });
        cmbStatus.addActionListener(e -> renderCards());

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                muatLayanan(frame);
            }
        });

        frame.setVisible(true);
    }

    private static JPanel buatSidebar(JFrame frame) {
        JPanel sidebar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, new Color(16, 63, 219),
                        0, getHeight(), new Color(61, 126, 255)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        sidebar.setPreferredSize(new Dimension(205, 0));

        JPanel sideContent = new JPanel(new BorderLayout(0, 20));
        sideContent.setOpaque(false);
        sideContent.setBorder(BorderFactory.createEmptyBorder(18, 12, 16, 12));
        sidebar.add(sideContent, BorderLayout.CENTER);

        JLabel logo = new JLabel("SIMASIF");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 19));
        logo.setForeground(Color.WHITE);
        logo.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));

        String username = LoginSession.getUsername();
        String displayName = "Pegawai";
        if (username != null && !username.trim().isEmpty()) {
            int emailSeparator = username.indexOf('@');
            if (emailSeparator != 0) {
                displayName = username.substring(0,
                        emailSeparator > 0 ? emailSeparator : username.length());
            }
        }
        JPanel profile = new JPanel();
        profile.setOpaque(false);
        profile.setLayout(new BoxLayout(profile, BoxLayout.Y_AXIS));
        JLabel avatar = new JLabel(displayName.substring(0, 1).toUpperCase(Locale.ROOT), SwingConstants.CENTER);
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 24));
        avatar.setForeground(BIRU);
        avatar.setOpaque(true);
        avatar.setBackground(Color.WHITE);
        avatar.setBorder(BorderFactory.createLineBorder(new Color(225, 232, 255), 2));
        avatar.setPreferredSize(new Dimension(62, 62));
        avatar.setMaximumSize(new Dimension(62, 62));
        avatar.setAlignmentX(0.5f);
        JLabel name = new JLabel(displayName, SwingConstants.CENTER);
        name.setFont(new Font("Segoe UI", Font.BOLD, 14));
        name.setForeground(Color.WHITE);
        name.setAlignmentX(0.5f);
        JLabel role = new JLabel("Pegawai", SwingConstants.CENTER);
        role.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        role.setForeground(new Color(220, 230, 255));
        role.setAlignmentX(0.5f);
        profile.add(avatar);
        profile.add(Box.createVerticalStrut(8));
        profile.add(name);
        profile.add(role);

        JPanel top = new JPanel(new BorderLayout(0, 22));
        top.setOpaque(false);
        top.add(logo, BorderLayout.NORTH);
        top.add(profile, BorderLayout.CENTER);
        sideContent.add(top, BorderLayout.NORTH);

        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.add(navButton("Dashboard", true));
        navigation.add(Box.createVerticalStrut(6));
        JButton layananButton = navButton("Layanan", false);
        layananButton.addActionListener(e -> form_Kelola_Layanan.buka());
        navigation.add(layananButton);
        navigation.add(Box.createVerticalStrut(6));
        JButton pelangganButton = navButton("Pelanggan", false);
        pelangganButton.addActionListener(e -> form_kelola_pelanggan.buka());
        navigation.add(pelangganButton);
        sideContent.add(navigation, BorderLayout.CENTER);

        JButton logout = navButton("Keluar", false);
        logout.addActionListener(e -> {
            LoginSession.logout();
            frame.dispose();
            form_login.main(new String[0]);
        });
        sideContent.add(logout, BorderLayout.SOUTH);
        return sidebar;
    }

    private static JButton navButton(String text, boolean selected) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        button.setForeground(Color.WHITE);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBackground(selected ? new Color(255, 255, 255, 55) : new Color(255, 255, 255, 24));
        button.setOpaque(true);
        button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 8));
        button.setFocusPainted(false);
        button.setAlignmentX(0.0f);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setPreferredSize(new Dimension(180, 42));
        return button;
    }

    private static JPanel buatKartuRingkasan(String title, JLabel value, String footer) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(KUNING, 1),
                BorderFactory.createEmptyBorder(8, 11, 8, 11)));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(TEKS);
        value.setFont(new Font("Segoe UI", Font.BOLD, 21));
        value.setForeground(TEKS);
        JLabel note = new JLabel(footer);
        note.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        note.setForeground(ABU);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(heading, BorderLayout.NORTH);
        body.add(value, BorderLayout.CENTER);
        body.add(note, BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);
        JPanel accent = new JPanel();
        accent.setBackground(KUNING);
        accent.setPreferredSize(new Dimension(1, 5));
        card.add(accent, BorderLayout.SOUTH);
        return card;
    }

    private static JButton buatTombol(String teks, Color warna) {
        JButton btn = new JButton(teks);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(Color.WHITE);
        btn.setBackground(warna);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return btn;
    }
}
