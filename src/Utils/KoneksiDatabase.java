/*
 * Class KoneksiDatabase digunakan untuk membuat koneksi
 * ke database PostgreSQL.
 */
package Utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class KoneksiDatabase {

    // URL database:
    // format umum JDBC PostgreSQL:
    // jdbc:postgresql://host:port/nama_database
    private static final String URL = "jdbc:postgresql://localhost:5432/amane_store_v5";

    // Username database PostgreSQL
    private static final String USER = "postgres";

    // Password database PostgreSQL
    private static final String PASSWORD = "mboh maneh iki";

    private KoneksiDatabase() {
        // mencegah pembuatan objek, kelas ini hanya berisi metode static
    }

    /*
     * Method static agar bisa dipanggil langsung tanpa membuat objek
     * contoh:
     * Connection conn = KoneksiDatabase.getConnection();
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void tutupKoneksi(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                System.err.println("Gagal menutup koneksi: " + e.getMessage());
            }
        }
    }

    public static boolean testKoneksi() {
        try (Connection conn = getConnection()) {
            System.out.println("Koneksi berhasil! Database: "
                    + conn.getMetaData().getDatabaseProductName() + " "
                    + conn.getMetaData().getDatabaseProductVersion());
            return true;
        } catch (SQLException e) {
            System.err.println("Koneksi GAGAL: " + e.getMessage());
            return false;
        }
    }
}
