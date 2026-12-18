package controller;

import java.awt.Component;
import javax.swing.JFrame;
import javax.swing.JOptionPane;

import model.Akun;

import view.Home;
import view.frontpage;
import view.login;
import view.register;

import view_admin.dashboard;
import view.forgot_password;
import view_admin.kelola_game;
import view_admin.laporan;
import view_admin.transaksi;

import controller.BannerController;

public class page {

    // ==========================================
    // VIEW UTAMA DAN AUTENTIKASI
    // ==========================================
    private final frontpage fp = new frontpage();
    private final login lg = new login();
    private final register rg = new register();
    private final Home home = new Home();

    // ==========================================
    // VIEW ADMIN
    // ==========================================
    private final dashboard da = new dashboard();
    private final kelola_game kg = new kelola_game();
    private final transaksi tr = new transaksi();
    private final laporan lp = new laporan();

    // FORGOT PASSWORD
    private final forgot_password forgot = new forgot_password();

    // ==========================================
    // CONTROLLER MENU ADMIN
    // ==========================================
    private final BarangController barangController
            = new BarangController(kg.DSget_topup_panel());

    // ==========================================
    // CONTROLLER AUTENTIKASI
    // ==========================================
    private final LoginController loginController;
    private final RegisterController registerController;

    // Akun yang sedang login
    private Akun akunAktif;

    // Controller Transaksi
    private final TransaksiController transaksiController
            = new TransaksiController(
                    tr,
                    () -> akunAktif == null
                            ? null
                            : akunAktif.getIdPengguna()
            );

    private final BannerController bannerController
            = new BannerController(
                    () -> akunAktif == null
                            ? null
                            : akunAktif.getIdPengguna()
            );

    // ==========================================
    // CONSTRUCTOR
    // ==========================================
    public page() {

        // ======================================
        // LOGIN CONTROLLER
        // ======================================
        loginController = new LoginController(
                lg,
                this::prosesLoginBerhasil,
                this::tampilkanRegister,
                this::tampilkanFrontpage,
                this::tampilkanForgotPassword
        );

        // ======================================
        // REGISTER CONTROLLER
        // ======================================
        registerController = new RegisterController(
                rg,
                this::tampilkanLogin,
                this::tampilkanLoginSetelahRegister
        );

        // Navigasi Admin
        initNavigasiAdmin();

        // Navigasi Customer dan Frontpage
        initNavigasiCustomer();

        // Navigasi Forgot Password
        initNavigasiForgotPassword();

        // Kondisi awal aplikasi
        sembunyikanSemuaHalaman();

        fp.setExtendedState(JFrame.MAXIMIZED_BOTH);
        fp.setVisible(true);
    }

    // ==========================================
    // NAVIGASI ADMIN
    // ==========================================
    private void initNavigasiAdmin() {

        // DASHBOARD
        da.KGget_topup_btn().addActionListener(
                e -> tampilkanKelolaGame()
        );

        da.getTransaksiButton().addActionListener(
                e -> tampilkanTransaksi()
        );

        da.getLaporanButton().addActionListener(
                e -> tampilkanLaporan()
        );

        // KELOLA GAME
        kg.getDashboardButton().addActionListener(
                e -> tampilkanDashboard()
        );

        kg.getTransaksiButton().addActionListener(
                e -> tampilkanTransaksi()
        );

        kg.getLaporanButton().addActionListener(
                e -> tampilkanLaporan()
        );

        // TRANSAKSI
        tr.getDashboardButton().addActionListener(
                e -> tampilkanDashboard()
        );

        tr.getKelolaGameButton().addActionListener(
                e -> tampilkanKelolaGame()
        );

        tr.getLaporanButton().addActionListener(
                e -> tampilkanLaporan()
        );

        // LAPORAN
        lp.getDashboardButton().addActionListener(
                e -> tampilkanDashboard()
        );

        lp.KGget_topup_btn().addActionListener(
                e -> tampilkanKelolaGame()
        );

        lp.getTransaksiButton().addActionListener(
                e -> tampilkanTransaksi()
        );

        // LOGOUT ADMIN
        da.getLogoutButton().addActionListener(
                e -> prosesLogoutAdmin()
        );

        kg.getLogoutButton().addActionListener(
                e -> prosesLogoutAdmin()
        );

        tr.getLogoutButton().addActionListener(
                e -> prosesLogoutAdmin()
        );

        lp.getLogoutButton().addActionListener(
                e -> prosesLogoutAdmin()
        );
    }

    // ==========================================
    // NAVIGASI CUSTOMER
    // ==========================================
    private void initNavigasiCustomer() {

        // Satu tombol Login dari Frontpage
        fp.get_btn_login().addActionListener(
                e -> tampilkanLogin()
        );

        // Logout Customer
        home.getLogoutButtonCustomer().addActionListener(
                e -> prosesLogoutCustomer()
        );
    }

    // ==========================================
    // FORGOT PASSWORD
    // ==========================================
    private void initNavigasiForgotPassword() {

        forgot.getBackToLoginButton().addActionListener(
                e -> tampilkanLogin()
        );
    }

    // ==========================================
    // PROSES LOGIN BERHASIL
    // ==========================================
    private void prosesLoginBerhasil(Akun pengguna) {

        akunAktif = pengguna;

        if (pengguna.isAdmin()) {

            // Login sebagai ADMIN
            tampilkanDashboard();

        } else if (pengguna.isCustomer()) {

            // Login sebagai CUSTOMER
            tampilkanHomeCustomer();

        } else {

            akunAktif = null;

            JOptionPane.showMessageDialog(
                    lg,
                    "Role akun tidak dikenali.",
                    "Akses Ditolak",
                    JOptionPane.WARNING_MESSAGE
            );

            tampilkanLogin();
        }
    }

    // ==========================================
    // SEMBUNYIKAN SELURUH HALAMAN
    // ==========================================
    private void sembunyikanSemuaHalaman() {

        fp.setVisible(false);
        lg.setVisible(false);
        rg.setVisible(false);
        home.setVisible(false);

        da.setVisible(false);
        kg.setVisible(false);
        tr.setVisible(false);
        lp.setVisible(false);

        forgot.setVisible(false);
    }

    // ==========================================
    // NAVIGASI FRONTPAGE
    // ==========================================
    private void tampilkanFrontpage() {

        sembunyikanSemuaHalaman();

        fp.setExtendedState(JFrame.MAXIMIZED_BOTH);
        fp.setVisible(true);
    }

    // ==========================================
    // NAVIGASI LOGIN
    // ==========================================
    private void tampilkanLogin() {

        tampilkanLogin(null);
    }

    private void tampilkanLogin(String usernameBaru) {

        sembunyikanSemuaHalaman();

        if (usernameBaru == null
                || usernameBaru.trim().isEmpty()) {

            lg.resetLoginForm();

        } else {

            lg.setUsernameForLogin(usernameBaru);
        }

        lg.setExtendedState(JFrame.MAXIMIZED_BOTH);
        lg.setVisible(true);
    }

    // Setelah registrasi berhasil
    private void tampilkanLoginSetelahRegister(String usernameBaru) {

        tampilkanLogin(usernameBaru);
    }

    // ==========================================
    // NAVIGASI REGISTER
    // ==========================================
    private void tampilkanRegister() {

        sembunyikanSemuaHalaman();

        rg.setExtendedState(JFrame.MAXIMIZED_BOTH);
        rg.setVisible(true);
    }

    // ==========================================
    // NAVIGASI FORGOT PASSWORD
    // ==========================================
    private void tampilkanForgotPassword() {

        sembunyikanSemuaHalaman();

        forgot.setExtendedState(JFrame.MAXIMIZED_BOTH);
        forgot.setVisible(true);
    }

    // ==========================================
    // NAVIGASI HOME CUSTOMER
    // ==========================================
    private void tampilkanHomeCustomer() {

        sembunyikanSemuaHalaman();

        home.setExtendedState(JFrame.MAXIMIZED_BOTH);
        home.setVisible(true);
    }

    // ==========================================
    // LOGOUT CUSTOMER
    // ==========================================
    private void prosesLogoutCustomer() {

        int pilihan = JOptionPane.showConfirmDialog(
                home,
                "Apakah Anda yakin ingin logout?",
                "Konfirmasi Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }

        akunAktif = null;

        tampilkanLogin();
    }

    // ==========================================
    // NAVIGASI DASHBOARD ADMIN
    // ==========================================
    private void tampilkanDashboard() {

        sembunyikanSemuaHalaman();

        da.refreshDashboard();

        da.setExtendedState(JFrame.MAXIMIZED_BOTH);
        da.setVisible(true);
    }

    // ==========================================
    // NAVIGASI KELOLA GAME
    // ==========================================
    private void tampilkanKelolaGame() {

        sembunyikanSemuaHalaman();

        kg.setExtendedState(JFrame.MAXIMIZED_BOTH);
        kg.setVisible(true);
    }

    // ==========================================
    // NAVIGASI TRANSAKSI
    // ==========================================
    private void tampilkanTransaksi() {

        sembunyikanSemuaHalaman();

        tr.setExtendedState(JFrame.MAXIMIZED_BOTH);
        tr.setVisible(true);
    }

    // ==========================================
    // NAVIGASI LAPORAN
    // ==========================================
    private void tampilkanLaporan() {

        sembunyikanSemuaHalaman();

        lp.setExtendedState(JFrame.MAXIMIZED_BOTH);
        lp.setVisible(true);
    }

    // ==========================================
    // LOGOUT ADMIN
    // ==========================================
    private void prosesLogoutAdmin() {

        Component parent = getHalamanAdminAktif();

        int pilihan = JOptionPane.showConfirmDialog(
                parent,
                "Apakah Anda yakin ingin logout?",
                "Konfirmasi Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }

        akunAktif = null;

        tampilkanLogin();
    }

    // ==========================================
    // DETEKSI HALAMAN ADMIN AKTIF
    // ==========================================
    private Component getHalamanAdminAktif() {

        if (kg.isVisible()) {
            return kg;
        }

        if (tr.isVisible()) {
            return tr;
        }

        if (lp.isVisible()) {
            return lp;
        }

        return da;
    }
}
