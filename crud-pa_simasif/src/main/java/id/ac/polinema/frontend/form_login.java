package id.ac.polinema.frontend;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import at.favre.lib.crypto.bcrypt.BCrypt;
import id.ac.polinema.backend.DBHelper;

public class form_login {

    private static Runnable pendingAction;

    public static void requireLogin(Runnable onLoginSuccess) {//memeriksa apakah pengguna sudah login, jika belum maka akan menampilkan form login
        if (LoginSession.isAuthenticated()) {
            if (onLoginSuccess != null) {
                onLoginSuccess.run();
            }
            return;
        }

        pendingAction = onLoginSuccess;
        main(new String[0]);
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("SIMASIF - Login");
        frame.setSize(1000, 720);
        frame.setMinimumSize(new Dimension(560, 480));
        frame.setResizable(true);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.getContentPane().setBackground(new Color(245, 247, 250));
        frame.setLayout(new GridBagLayout());

        JPanel card = new JPanel();
        card.setPreferredSize(new Dimension(340, 330));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 225, 232)),
            BorderFactory.createEmptyBorder(20, 25, 20, 25)
        ));
        card.setLayout(null);
        frame.add(card);

        JLabel lblJudul = new JLabel("SIMASIF", SwingConstants.CENTER);
        lblJudul.setBounds(25, 15, 290, 35);
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblJudul.setForeground(new Color(41, 98, 255));
        card.add(lblJudul);

        JLabel lblSubJudul = new JLabel("Silakan masuk ke akun Anda", SwingConstants.CENTER);
        lblSubJudul.setBounds(25, 50, 290, 25);
        lblSubJudul.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblSubJudul.setForeground(new Color(110, 115, 125));
        card.add(lblSubJudul);

        JLabel lblUsername = new JLabel("Username / Email");
        lblUsername.setBounds(25, 90, 290, 20);
        lblUsername.setFont(new Font("Segoe UI", Font.BOLD, 13));
        card.add(lblUsername);

        JTextField txtUsername = new JTextField();
        txtUsername.setBounds(25, 112, 290, 38);
        txtUsername.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtUsername.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(190, 196, 205)),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        card.add(txtUsername);

        JLabel lblPassword = new JLabel("Password");
        lblPassword.setBounds(25, 160, 290, 20);
        lblPassword.setFont(new Font("Segoe UI", Font.BOLD, 13));
        card.add(lblPassword);

        JPasswordField txtPassword = new JPasswordField();
        txtPassword.setBounds(25, 182, 290, 38);
        txtPassword.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtPassword.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(190, 196, 205)),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        card.add(txtPassword);

        JCheckBox chkPassword = new JCheckBox("Tampilkan password");
        chkPassword.setBounds(20, 225, 180, 24);
        chkPassword.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkPassword.setBackground(Color.WHITE);
        chkPassword.setForeground(new Color(90, 95, 105));
        card.add(chkPassword);

        chkPassword.addActionListener(e -> {
            txtPassword.setEchoChar(chkPassword.isSelected() ? (char) 0 : '•');
        });

        JButton btnLogin = new JButton("Login");
        btnLogin.setBounds(25, 260, 290, 42);
        btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnLogin.setBackground(new Color(41, 98, 255));
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setFocusPainted(false);
        btnLogin.setBorderPainted(false);
        btnLogin.setOpaque(true);
        card.add(btnLogin);

        btnLogin.addActionListener(e -> {
            String username = txtUsername.getText().trim();
            char[] password = txtPassword.getPassword();

            if (username.isEmpty() || password.length == 0) {//validasi input kosong
                Arrays.fill(password, '\0');

                JOptionPane.showMessageDialog(frame,
                    "Username dan password wajib diisi.",
                    "Login Gagal",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }

            try (Connection connection = DBHelper.getConnection()) {//membuat koneksi ke database

                String table = DBHelper.getProperty("login.table", "users");
                String usernameColumn = DBHelper.getProperty("login.username_column", "email");
                String passwordColumn = DBHelper.getProperty("login.password_column", "password_hash");

                if (!table.matches("[a-zA-Z_][a-zA-Z0-9_]*")//validasi nama tabel dan kolom login agar sesuai dengan format yang diizinkan
                    || !usernameColumn.matches("[a-zA-Z_][a-zA-Z0-9_]*")
                    || !passwordColumn.matches("[a-zA-Z_][a-zA-Z0-9_]*")) {
                    throw new SQLException("Nama tabel atau kolom login tidak valid pada config.properties");
                }

                String sql = "SELECT " + passwordColumn
                    + " FROM " + table
                    + " WHERE " + usernameColumn + " = ?";

                try (PreparedStatement statement = connection.prepareStatement(sql)) {

                    statement.setString(1, username);

                    try (ResultSet result = statement.executeQuery()) {

                        if (result.next()) {//jika username ditemukan di database

                            String passwordHash = result.getString(passwordColumn);

                            BCrypt.Result verification = BCrypt.verifyer().verify(//validasi password yang dimasukkan dengan hash password yang tersimpan di database
                                password,
                                passwordHash
                            );

                            if (verification.verified) {

                                LoginSession.login(username);

                                JOptionPane.showMessageDialog(frame,
                                    "Login berhasil untuk pengguna: " + username,
                                    "Login Berhasil",
                                    JOptionPane.INFORMATION_MESSAGE);

                                frame.dispose();

                                Runnable action = pendingAction;
                                pendingAction = null;

                                if (action != null) {
                                    action.run();
                                } else {
                                    form_dashboard.buka();
                                }

                            } else {
                                JOptionPane.showMessageDialog(frame,
                                    "Username atau password salah.",
                                    "Login Gagal",
                                    JOptionPane.ERROR_MESSAGE);
                            }

                        } else {
                            JOptionPane.showMessageDialog(frame,
                                "Username atau password salah.",
                                "Login Gagal",
                                JOptionPane.ERROR_MESSAGE);
                        }
                    }
                }

            } catch (SQLException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(frame,
                    "Terjadi kesalahan saat login: " + ex.getMessage(),
                    "Login Error",
                    JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();

            } finally {
                Arrays.fill(password, '\0');
            }
        });

        frame.getRootPane().setDefaultButton(btnLogin);
        frame.setVisible(true);
    }
}