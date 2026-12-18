package component;


import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import skema.transaksi.LaporanDAO;

public class IsiLaporan {
    public final JPanel pendapatan = new JPanel();
    public final StatusPanel status = new StatusPanel();
    public final HarianPanel harian = new HarianPanel();
    
    public final JLabel totalTransaksi = buatAngka();
    public final JLabel totalPendapatan = buatAngka();
    public final JLabel totalCustomer = buatAngka();
    
    private final LaporanDAO dao = new LaporanDAO();

    public IsiLaporan() {
        pendapatan.setOpaque(false);
        pendapatan.setLayout(new BoxLayout(pendapatan, BoxLayout.Y_AXIS));
    }

    /**
     * getDataLaporan() membuka 4 koneksi database SECARA BERURUTAN
     * (ringkasan, pendapatan per game, status transaksi, transaksi
     * harian). Kalau dipanggil langsung di sini (EDT/thread Swing
     * utama), seluruh aplikasi membeku selama keempatnya berjalan --
     * itu sebabnya Laporan terasa jauh lebih lama dibanding menu lain.
     *
     * SwingWorker memindahkan bagian yang lambat (doInBackground,
     * query ke database) ke thread TERPISAH, supaya EDT tetap bisa
     * menggambar ulang tampilan selagi menunggu. Hasilnya baru
     * diterapkan ke komponen Swing lewat done(), yang otomatis
     * dijalankan kembali di EDT -- aman untuk mengubah teks/label.
     */
    public void muat() {
        totalTransaksi.setText("Memuat...");
        totalPendapatan.setText("Memuat...");
        totalCustomer.setText("Memuat...");

        new SwingWorker<LaporanDAO.DataLaporan, Void>() {
            @Override
            protected LaporanDAO.DataLaporan doInBackground() throws Exception {
                return dao.getDataLaporan();   // berjalan di thread lain, EDT tidak ikut menunggu
            }

            @Override
            protected void done() {
                try {
                    dataLaporan = get();   // melempar ulang exception dari doInBackground(), kalau ada
                    pesanKesalahanMuat = null;

                    skema.transaksi.DashboardDAO.RingkasanDashboard ringkasan = dataLaporan.ringkasan;
                    java.text.NumberFormat angka = java.text.NumberFormat.getIntegerInstance(new java.util.Locale("id", "ID"));
                    java.text.NumberFormat rupiah = java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("id", "ID"));
                    totalTransaksi.setText(angka.format(ringkasan.totalTransaksi));
                    totalPendapatan.setText(rupiah.format(ringkasan.totalPendapatan));
                    totalCustomer.setText(angka.format(ringkasan.totalCustomer));
                    isiPendapatan(dataLaporan.pendapatanPerGame);
                    status.tampilkan(dataLaporan.statusTransaksi);
                    harian.tampilkan(dataLaporan.transaksiHarian);

                } catch (Exception ex) {
                    dataLaporan = null;
                    pesanKesalahanMuat = ex.getMessage();
                    totalTransaksi.setText("-");
                    totalPendapatan.setText("-");
                    totalCustomer.setText("-");
                    isiPendapatan(List.of());
                    status.tampilkan(List.of());
                    harian.tampilkan(List.of());
                }
            }
        }.execute();
    }

    private void isiPendapatan(List<LaporanDAO.PendapatanGame> data) {
        pendapatan.removeAll();
        NumberFormat rupiah = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
        if (data.isEmpty()) {
            pendapatan.add(baris("Belum ada data", ""));
        }
        for (LaporanDAO.PendapatanGame item : data) {
            pendapatan.add(baris(item.namaGame, rupiah.format(item.pendapatan)));
            pendapatan.add(Box.createVerticalStrut(8));
        }
        pendapatan.revalidate();
        pendapatan.repaint();
    }

    private JPanel baris(String kiri, String kanan) {
        JPanel baris = new JPanel(new BorderLayout());
        baris.setOpaque(false);
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        JLabel a = new JLabel(kiri);
        a.setForeground(Color.WHITE);
        a.setFont(new Font("Segoe UI", Font.BOLD, 15));
        JLabel b = new JLabel(kanan);
        b.setForeground(new Color(250, 204, 21));
        b.setFont(new Font("Segoe UI", Font.BOLD, 15));
        baris.add(a, BorderLayout.WEST);
        baris.add(b, BorderLayout.EAST);
        baris.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        return baris;
    }

    public static class StatusPanel extends JPanel {
        private List<LaporanDAO.StatusTransaksi> data = List.of();

        public StatusPanel() { setOpaque(false); }

        public void tampilkan(List<LaporanDAO.StatusTransaksi> dataBaru) {
            this.data = dataBaru;
            repaint();
        }

        private Color warna(String status) {
            switch (status) {
                case "SUCCESS": return new Color(40, 210, 145);
                case "FAILED": return new Color(255, 105, 105);
                case "PENDING": return new Color(250, 204, 21);
                case "PROCESSING": return new Color(34, 211, 238);
                default: return new Color(150, 170, 190);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
            FontMetrics fm = g2.getFontMetrics();
            int diameter = Math.max(36, (int) (getHeight() * 0.72));
            int x = 8;
            int y = 0;
            long total = 0;
            for (LaporanDAO.StatusTransaksi item : data) total += item.jumlah;

            if (total == 0) {
                g2.setColor(new Color(20, 50, 80));
                g2.fillOval(x, y, diameter, diameter);
            } else {
                int sudut = 90;
                int sisa = 360;
                for (int i = 0; i < data.size(); i++) {
                    long jumlah = data.get(i).jumlah;
                    if (jumlah == 0) continue;
                    int busur = (i == data.size() - 1) ? sisa
                            : (int) Math.round(jumlah * 360.0 / total);
                    busur = Math.min(busur, sisa);
                    g2.setColor(warna(data.get(i).status));
                    g2.fillArc(x, y, diameter, diameter, sudut, -busur);
                    sudut -= busur;
                    sisa -= busur;
                }
            }

            int teksX = x + diameter + 18;
            int teksY = 18;
            for (LaporanDAO.StatusTransaksi item : data) {
                int persen = total == 0 ? 0 : (int) Math.round(item.jumlah * 100.0 / total);
                g2.setColor(warna(item.status));
                g2.fillRect(teksX, teksY - 10, 12, 12);
                g2.setColor(Color.WHITE);
                g2.drawString(item.status + "  " + persen + "%", teksX + 18, teksY);
                teksY += fm.getHeight() + 6;
            }
            g2.dispose();
        }
    }
    
    
    
    public static class HarianPanel extends JPanel {

        private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM");
        private static final int JARAK_HARI = 56;
        private List<LaporanDAO.TransaksiHarian> data = List.of();
        private int geser = 0;
        private final javax.swing.JScrollBar bar
                = new javax.swing.JScrollBar(javax.swing.JScrollBar.HORIZONTAL);

        public HarianPanel() {
            setOpaque(false);
            setLayout(new java.awt.BorderLayout());
            bar.setUnitIncrement(JARAK_HARI);
            bar.addAdjustmentListener(e -> {
                geser = bar.getValue();
                repaint();
            });
            add(bar, java.awt.BorderLayout.SOUTH);
            addMouseWheelListener(e
                    -> bar.setValue(bar.getValue() + e.getWheelRotation() * JARAK_HARI));
            addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentResized(java.awt.event.ComponentEvent e) {
                    aturScroll(false);
                }
            });
        }

        public void tampilkan(List<LaporanDAO.TransaksiHarian> dataBaru) {
            this.data = dataBaru;
            aturScroll(true);
            repaint();
        }

        private int lebarIsi() {
            return 16 + Math.max(data.size(), 1) * JARAK_HARI;
        }

        private void aturScroll(boolean keHariTerbaru) {
            int terlihat = Math.max(1, getWidth());
            int isi = Math.max(lebarIsi(), terlihat);
            int nilai = keHariTerbaru
                    ? Math.max(0, isi - terlihat)
                    : Math.min(geser, Math.max(0, isi - terlihat));
            bar.setValues(nilai, terlihat, 0, isi);
            bar.setVisible(isi > terlihat + 4);
            geser = bar.getValue();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (data.isEmpty() || getWidth() <= 0) {
                return;
            }
            int tinggiBar = bar.isVisible() ? bar.getHeight() : 0;
            int tinggi = getHeight() - tinggiBar;
            if (tinggi <= 20) {
                return;
            }

            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                FontMetrics fm = g2.getFontMetrics();

                long maks = 1;
                for (LaporanDAO.TransaksiHarian d : data) {
                    maks = Math.max(maks, d.jumlah);
                }

                int bawah = tinggi - fm.getHeight() - 4;
                
                long langkah = Math.max(1, (long) Math.ceil(maks / 4.0));
                long puncak = ((maks + langkah - 1) / langkah) * langkah;
                int kiri = fm.stringWidth(String.valueOf(puncak)) + 14;
                int plotTinggi = (int) ((bawah - 18) * 0.55);
                if (plotTinggi <= 0) {
                    return;
                }
                
                g2.setStroke(new BasicStroke(1f));
                for (long nilaiGaris = 0; nilaiGaris <= puncak; nilaiGaris += langkah) {
                    int y = bawah - (int) Math.round(nilaiGaris * (double) plotTinggi / puncak);
                    g2.setColor(new Color(255, 255, 255, 45));
                    g2.drawLine(kiri, y, getWidth() - 6, y);
                    String teks = String.valueOf(nilaiGaris);
                    g2.setColor(new Color(190, 210, 235));
                    g2.drawString(teks, kiri - 6 - fm.stringWidth(teks), y + 4);
                }
                
                
                
                int n = data.size();
                int[] xs = new int[n];
                int[] ys = new int[n];
                for (int i = 0; i < n; i++) {
                    xs[i] = kiri + 8 + i * JARAK_HARI + JARAK_HARI / 2;
                    ys[i] = bawah - (int) Math.round(data.get(i).jumlah * (double) plotTinggi / puncak);
                }

                g2.setClip(kiri, 0, getWidth() - kiri, tinggi);
                g2.translate(-geser, 0);
                g2.setColor(new Color(0, 220, 255));
                g2.setStroke(new BasicStroke(2f));
                g2.drawPolyline(xs, ys, n);
                for (int i = 0; i < n; i++) {
                    g2.setColor(new Color(0, 220, 255));
                    g2.fillOval(xs[i] - 3, ys[i] - 3, 6, 6);
                    
                    String nilai = String.valueOf(data.get(i).jumlah);
                    g2.setColor(Color.WHITE);
                    g2.drawString(nilai, xs[i] - fm.stringWidth(nilai) / 2, ys[i] - 8);
                    
                    String tanggal = FORMAT.format(data.get(i).tanggal);
                    g2.setColor(new Color(190, 210, 235));
                    g2.drawString(tanggal, xs[i] - fm.stringWidth(tanggal) / 2, tinggi - 2);
                }
            } finally {
                g2.dispose();
            }
        }        
    }
    
    
    
    private JLabel buatAngka() {
        JLabel label = new JLabel("-");
        label.setOpaque(false);
        label.setForeground(Color.WHITE);
        label.setFont(new Font("Segoe UI", Font.BOLD, 28));
        label.setVerticalAlignment(JLabel.CENTER);
        return label;
    }
    
    
    
    private LaporanDAO.DataLaporan dataLaporan;
    private String pesanKesalahanMuat;
    
    public LaporanDAO.DataLaporan getDataLaporan() {
        return dataLaporan;
    }
    public String getPesanKesalahanMuat() {
        return pesanKesalahanMuat;
    }
}