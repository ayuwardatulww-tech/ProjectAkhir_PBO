package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.DatabaseMetaData;

public class TestConnection {
    public static void main(String[] args) {
        try (Connection conn = DBHelper.getConnection()) {

            if (conn.isValid(5)) {
                DatabaseMetaData meta = conn.getMetaData();

                System.out.println("Koneksi database berhasil!");
                System.out.println("Database: " + meta.getDatabaseProductName());
                System.out.println("Versi: " + meta.getDatabaseProductVersion());
                System.out.println("URL: " + meta.getURL());
            }

        } catch (Exception e) {
            System.out.println("Koneksi database gagal!");
            System.out.println("Penyebab: " + e.getMessage());
            e.printStackTrace();
        }
    }
}