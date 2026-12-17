package component;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import skema.transaksi.LaporanDAO;

/**
 * Membuat file PDF dan XLSX dari data yang memang ditampilkan di menu Laporan.
 * XLSX ditulis menggunakan format Office Open XML sehingga tidak membutuhkan
 * library Excel tambahan. PDF menggunakan struktur PDF 1.4 dan font standar.
 */
public final class LaporanExporter {

    private static final Locale LOKAL_ID = new Locale("id", "ID");
    private static final DateTimeFormatter FORMAT_WAKTU
            = DateTimeFormatter.ofPattern("dd MMMM yyyy, HH:mm:ss", LOKAL_ID);
    private static final DateTimeFormatter FORMAT_TANGGAL
            = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private LaporanExporter() {
    }

    public static void eksporPdf(LaporanDAO.DataLaporan data, File tujuan)
            throws IOException {
        validasi(data, tujuan);

        PdfComposer pdf = new PdfComposer();
        NumberFormat angka = NumberFormat.getIntegerInstance(LOKAL_ID);
        NumberFormat rupiah = NumberFormat.getCurrencyInstance(LOKAL_ID);

        pdf.bagian("RINGKASAN LAPORAN");
        pdf.tabel(
                new String[]{"Indikator", "Nilai"},
                new float[]{430f, 328f},
                baris(
                        new String[]{"Total Transaksi", angka.format(data.ringkasan.totalTransaksi)},
                        new String[]{"Total Pendapatan", rupiah.format(data.ringkasan.totalPendapatan)},
                        new String[]{"Total Customer", angka.format(data.ringkasan.totalCustomer)}
                )
        );

        pdf.bagian("PENDAPATAN PER GAME");
        List<String[]> pendapatan = new ArrayList<>();
        for (LaporanDAO.PendapatanGame item : data.pendapatanPerGame) {
            pendapatan.add(new String[]{item.namaGame, rupiah.format(item.pendapatan)});
        }
        if (pendapatan.isEmpty()) {
            pendapatan.add(new String[]{"Belum ada data", "-"});
        }
        pdf.tabel(
                new String[]{"Nama Game", "Pendapatan"},
                new float[]{590f, 168f},
                pendapatan
        );

        pdf.bagian("STATUS TRANSAKSI");
        long totalStatus = 0;
        for (LaporanDAO.StatusTransaksi item : data.statusTransaksi) {
            totalStatus += item.jumlah;
        }
        List<String[]> status = new ArrayList<>();
        for (LaporanDAO.StatusTransaksi item : data.statusTransaksi) {
            double persentase = totalStatus == 0
                    ? 0.0 : item.jumlah * 100.0 / totalStatus;
            status.add(new String[]{
                item.status,
                angka.format(item.jumlah),
                String.format(LOKAL_ID, "%.1f%%", persentase)
            });
        }
        if (status.isEmpty()) {
            status.add(new String[]{"Belum ada data", "-", "-"});
        }
        pdf.tabel(
                new String[]{"Status", "Jumlah Transaksi", "Persentase"},
                new float[]{390f, 190f, 178f},
                status
        );

        pdf.bagian("TRANSAKSI PER HARI");
        List<String[]> harian = new ArrayList<>();
        for (LaporanDAO.TransaksiHarian item : data.transaksiHarian) {
            harian.add(new String[]{
                item.tanggal.format(FORMAT_TANGGAL),
                angka.format(item.jumlah)
            });
        }
        if (harian.isEmpty()) {
            harian.add(new String[]{"Belum ada data", "-"});
        }
        pdf.tabel(
                new String[]{"Tanggal", "Jumlah Transaksi"},
                new float[]{590f, 168f},
                harian
        );

        tulisPdfKeFile(pdf.selesaikan(), tujuan);
    }

    public static void eksporXlsx(LaporanDAO.DataLaporan data, File tujuan)
            throws IOException {
        validasi(data, tujuan);

        SheetBuilder sheet = new SheetBuilder();
        NumberFormat angka = NumberFormat.getIntegerInstance(LOKAL_ID);

        sheet.addRow(XCell.teks("LAPORAN AMANE STORE", 1));
        sheet.merge("A1:C1");
        sheet.addRow(XCell.teks(
                "Diekspor pada: " + LocalDateTime.now().format(FORMAT_WAKTU), 0));
        sheet.addBlankRow();

        sheet.addSection("RINGKASAN LAPORAN");
        sheet.addRow(XCell.teks("Indikator", 2), XCell.teks("Nilai", 2));
        sheet.addRow(
                XCell.teks("Total Transaksi", 0),
                XCell.angka(data.ringkasan.totalTransaksi, 5));
        sheet.addRow(
                XCell.teks("Total Pendapatan", 0),
                XCell.angka(data.ringkasan.totalPendapatan, 4));
        sheet.addRow(
                XCell.teks("Total Customer", 0),
                XCell.angka(data.ringkasan.totalCustomer, 5));
        sheet.addBlankRow();

        sheet.addSection("PENDAPATAN PER GAME");
        sheet.addRow(XCell.teks("Nama Game", 2), XCell.teks("Pendapatan (Rp)", 2));
        if (data.pendapatanPerGame.isEmpty()) {
            sheet.addRow(XCell.teks("Belum ada data", 0), XCell.kosong(0));
        } else {
            for (LaporanDAO.PendapatanGame item : data.pendapatanPerGame) {
                sheet.addRow(
                        XCell.teks(item.namaGame, 0),
                        XCell.angka(item.pendapatan, 4));
            }
        }
        sheet.addBlankRow();

        sheet.addSection("STATUS TRANSAKSI");
        sheet.addRow(
                XCell.teks("Status", 2),
                XCell.teks("Jumlah Transaksi", 2),
                XCell.teks("Persentase", 2));
        long totalStatus = 0;
        for (LaporanDAO.StatusTransaksi item : data.statusTransaksi) {
            totalStatus += item.jumlah;
        }
        if (data.statusTransaksi.isEmpty()) {
            sheet.addRow(XCell.teks("Belum ada data", 0), XCell.kosong(0), XCell.kosong(0));
        } else {
            for (LaporanDAO.StatusTransaksi item : data.statusTransaksi) {
                double persentase = totalStatus == 0
                        ? 0.0 : item.jumlah / (double) totalStatus;
                sheet.addRow(
                        XCell.teks(item.status, 0),
                        XCell.angka(item.jumlah, 5),
                        XCell.desimal(persentase, 6));
            }
        }
        sheet.addBlankRow();

        sheet.addSection("TRANSAKSI PER HARI");
        sheet.addRow(
                XCell.teks("Tanggal", 2),
                XCell.teks("Jumlah Transaksi", 2));
        if (data.transaksiHarian.isEmpty()) {
            sheet.addRow(XCell.teks("Belum ada data", 0), XCell.kosong(0));
        } else {
            for (LaporanDAO.TransaksiHarian item : data.transaksiHarian) {
                sheet.addRow(
                        XCell.teks(item.tanggal.format(FORMAT_TANGGAL), 0),
                        XCell.angka(item.jumlah, 5));
            }
        }

        tulisXlsxKeFile(sheet, tujuan);
    }

    private static void validasi(LaporanDAO.DataLaporan data, File tujuan) {
        if (data == null || data.ringkasan == null) {
            throw new IllegalArgumentException("Data laporan belum tersedia.");
        }
        if (tujuan == null) {
            throw new IllegalArgumentException("Lokasi file ekspor belum dipilih.");
        }
    }

    private static List<String[]> baris(String[]... isi) {
        List<String[]> hasil = new ArrayList<>();
        for (String[] item : isi) {
            hasil.add(item);
        }
        return hasil;
    }

    // ---------------------------------------------------------------------
    // PDF 1.4 - menggunakan font standar Helvetica/Helvetica-Bold.
    // ---------------------------------------------------------------------

    private static void tulisPdfKeFile(List<byte[]> halaman, File tujuan)
            throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        tulisAscii(output, "%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n");

        int jumlahObjek = 4 + halaman.size() * 2;
        long[] offset = new long[jumlahObjek + 1];

        offset[1] = output.size();
        tulisObjek(output, 1,
                "<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.US_ASCII));

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < halaman.size(); i++) {
            int nomorHalaman = 5 + (i * 2);
            kids.append(nomorHalaman).append(" 0 R ");
        }
        offset[2] = output.size();
        tulisObjek(output, 2, ("<< /Type /Pages /Kids [" + kids
                + "] /Count " + halaman.size() + " >>").getBytes(StandardCharsets.US_ASCII));

        offset[3] = output.size();
        tulisObjek(output, 3,
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"
                        .getBytes(StandardCharsets.US_ASCII));
        offset[4] = output.size();
        tulisObjek(output, 4,
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"
                        .getBytes(StandardCharsets.US_ASCII));

        for (int i = 0; i < halaman.size(); i++) {
            int nomorObjekHalaman = 5 + (i * 2);
            int nomorObjekKonten = nomorObjekHalaman + 1;

            String isiHalaman = "<< /Type /Page /Parent 2 0 R "
                    + "/MediaBox [0 0 842 595] "
                    + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> "
                    + "/Contents " + nomorObjekKonten + " 0 R >>";
            offset[nomorObjekHalaman] = output.size();
            tulisObjek(output, nomorObjekHalaman,
                    isiHalaman.getBytes(StandardCharsets.US_ASCII));

            byte[] isi = halaman.get(i);
            ByteArrayOutputStream streamObject = new ByteArrayOutputStream();
            tulisAscii(streamObject, "<< /Length " + isi.length + " >>\nstream\n");
            streamObject.write(isi);
            tulisAscii(streamObject, "\nendstream");
            offset[nomorObjekKonten] = output.size();
            tulisObjek(output, nomorObjekKonten, streamObject.toByteArray());
        }

        long posisiXref = output.size();
        tulisAscii(output, "xref\n0 " + (jumlahObjek + 1) + "\n");
        tulisAscii(output, "0000000000 65535 f \n");
        for (int i = 1; i <= jumlahObjek; i++) {
            tulisAscii(output, String.format(Locale.US, "%010d 00000 n \n", offset[i]));
        }
        tulisAscii(output, "trailer\n<< /Size " + (jumlahObjek + 1)
                + " /Root 1 0 R >>\nstartxref\n" + posisiXref + "\n%%EOF");

        try (OutputStream file = new FileOutputStream(tujuan)) {
            output.writeTo(file);
        }
    }

    private static void tulisObjek(OutputStream output, int nomor, byte[] isi)
            throws IOException {
        tulisAscii(output, nomor + " 0 obj\n");
        output.write(isi);
        tulisAscii(output, "\nendobj\n");
    }

    private static void tulisAscii(OutputStream output, String teks) {
        try {
            output.write(teks.getBytes(StandardCharsets.ISO_8859_1));
        } catch (IOException ex) {
            throw new IllegalStateException("Gagal menulis konten dokumen.", ex);
        }
    }

    private static final class PdfComposer {

        private static final float KIRI = 42f;
        private static final float LEBAR = 758f;
        private static final float BAWAH = 48f;
        private final List<ByteArrayOutputStream> halaman = new ArrayList<>();
        private ByteArrayOutputStream aktif;
        private float y;

        PdfComposer() {
            halamanBaru();
        }

        void bagian(String judul) {
            if (y < BAWAH + 48f) {
                halamanBaru();
            }
            teks(judul, KIRI, y, 12f, true, 31, 78, 121);
            y -= 9f;
            garis(KIRI, y, KIRI + LEBAR, y, 0.74f, 0.82f, 0.89f);
            y -= 15f;
        }

        void tabel(String[] judulKolom, float[] lebarKolom, List<String[]> data) {
            headerTabel(judulKolom, lebarKolom);
            for (String[] baris : data) {
                if (y < BAWAH + 12f) {
                    halamanBaru();
                    teks("LAPORAN AMANE STORE - LANJUTAN", KIRI, y, 11f,
                            true, 31, 78, 121);
                    y -= 25f;
                    headerTabel(judulKolom, lebarKolom);
                }
                float x = KIRI;
                for (int i = 0; i < judulKolom.length; i++) {
                    String nilai = i < baris.length ? baris[i] : "";
                    teks(potong(nilai, lebarKolom[i], 8.5f), x + 7f, y,
                            8.5f, false, 44, 55, 67);
                    x += lebarKolom[i];
                }
                garis(KIRI, y - 5f, KIRI + LEBAR, y - 5f,
                        0.90f, 0.92f, 0.94f);
                y -= 19f;
            }
            y -= 12f;
        }

        private void headerTabel(String[] judulKolom, float[] lebarKolom) {
            if (y < BAWAH + 30f) {
                halamanBaru();
            }
            persegi(KIRI, y - 6f, LEBAR, 21f, 31, 78, 121);
            float x = KIRI;
            for (int i = 0; i < judulKolom.length; i++) {
                teks(potong(judulKolom[i], lebarKolom[i], 8.5f),
                        x + 7f, y + 1f, 8.5f, true, 255, 255, 255);
                x += lebarKolom[i];
            }
            y -= 24f;
        }

        private void halamanBaru() {
            aktif = new ByteArrayOutputStream();
            halaman.add(aktif);
            teks("LAPORAN AMANE STORE", KIRI, 558f, 17f, true, 31, 78, 121);
            teks("Ekspor data menu Laporan | Dicetak: "
                    + LocalDateTime.now().format(FORMAT_WAKTU),
                    KIRI, 539f, 8.5f, false, 100, 111, 122);
            garis(KIRI, 529f, KIRI + LEBAR, 529f, 0.12f, 0.30f, 0.48f);
            y = 510f;
        }

        List<byte[]> selesaikan() throws IOException {
            List<byte[]> hasil = new ArrayList<>();
            for (int i = 0; i < halaman.size(); i++) {
                ByteArrayOutputStream page = halaman.get(i);
                tulisTeks(page, "Halaman " + (i + 1) + " dari " + halaman.size(),
                        KIRI, 27f, 8f, false, 120, 130, 140);
                garis(page, KIRI, 39f, KIRI + LEBAR, 39f,
                        0.85f, 0.88f, 0.91f);
                hasil.add(page.toByteArray());
            }
            return hasil;
        }

        private void teks(String teks, float x, float y, float ukuran,
                boolean tebal, int r, int g, int b) {
            tulisTeks(aktif, teks, x, y, ukuran, tebal, r, g, b);
        }

        private void garis(float x1, float y1, float x2, float y2,
                float r, float g, float b) {
            garis(aktif, x1, y1, x2, y2, r, g, b);
        }

        private static void garis(OutputStream output,
                float x1, float y1, float x2, float y2,
                float r, float g, float b) {
            tulisAscii(output, String.format(Locale.US,
                    "q %.3f %.3f %.3f RG 0.55 w %.2f %.2f m %.2f %.2f l S Q\n",
                    r, g, b, x1, y1, x2, y2));
        }

        private void persegi(float x, float y, float w, float h,
                int r, int g, int b) {
            tulisAscii(aktif, String.format(Locale.US,
                    "q %.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f Q\n",
                    r / 255f, g / 255f, b / 255f, x, y, w, h));
        }

        private static String potong(String teks, float lebar, float ukuran) {
            if (teks == null) {
                return "";
            }
            int maksimal = Math.max(3, (int) (lebar / (ukuran * 0.53f)));
            if (teks.length() <= maksimal) {
                return teks;
            }
            return teks.substring(0, Math.max(1, maksimal - 3)) + "...";
        }
    }

    private static void tulisTeks(OutputStream output, String teks,
            float x, float y, float ukuran, boolean tebal,
            int r, int g, int b) {
        try {
            tulisAscii(output, String.format(Locale.US,
                    "BT /%s %.2f Tf %.3f %.3f %.3f rg 1 0 0 1 %.2f %.2f Tm (",
                    tebal ? "F2" : "F1", ukuran,
                    r / 255f, g / 255f, b / 255f, x, y));
            byte[] byteTeks = teks == null ? new byte[0]
                    : teks.getBytes(Charset.forName("windows-1252"));
            for (byte nilai : byteTeks) {
                int c = nilai & 0xff;
                if (c == '(' || c == ')' || c == '\\') {
                    output.write('\\');
                }
                if (c == '\n' || c == '\r') {
                    output.write(' ');
                } else {
                    output.write(c);
                }
            }
            tulisAscii(output, ") Tj ET\n");
        } catch (IOException ex) {
            throw new IllegalStateException("Gagal menyusun konten PDF.", ex);
        }
    }

    // ---------------------------------------------------------------------
    // XLSX - Office Open XML minimal, tanpa Apache POI.
    // ---------------------------------------------------------------------

    private static void tulisXlsxKeFile(SheetBuilder sheet, File tujuan)
            throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(tujuan))) {
            tambahEntry(zip, "[Content_Types].xml", contentTypesXml());
            tambahEntry(zip, "_rels/.rels", rootRelsXml());
            tambahEntry(zip, "xl/workbook.xml", workbookXml());
            tambahEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml());
            tambahEntry(zip, "xl/styles.xml", stylesXml());
            tambahEntry(zip, "xl/worksheets/sheet1.xml", sheet.toXml());
        }
    }

    private static void tambahEntry(ZipOutputStream zip, String nama, String isi)
            throws IOException {
        zip.putNextEntry(new ZipEntry(nama));
        zip.write(isi.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String contentTypesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
                + "</Types>";
    }

    private static String rootRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>";
    }

    private static String workbookXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"Data Laporan\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                + "</workbook>";
    }

    private static String workbookRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                + "</Relationships>";
    }

    private static String stylesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<numFmts count=\"2\">"
                + "<numFmt numFmtId=\"164\" formatCode=\"[$Rp-421] #,##0.00\"/>"
                + "<numFmt numFmtId=\"165\" formatCode=\"0.0%\"/>"
                + "</numFmts>"
                + "<fonts count=\"3\">"
                + "<font><sz val=\"11\"/><name val=\"Calibri\"/><family val=\"2\"/></font>"
                + "<font><b/><sz val=\"16\"/><color rgb=\"FF1F4E79\"/><name val=\"Calibri\"/><family val=\"2\"/></font>"
                + "<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/><family val=\"2\"/></font>"
                + "</fonts>"
                + "<fills count=\"4\">"
                + "<fill><patternFill patternType=\"none\"/></fill>"
                + "<fill><patternFill patternType=\"gray125\"/></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF1F4E78\"/><bgColor indexed=\"64\"/></patternFill></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFD9EAF7\"/><bgColor indexed=\"64\"/></patternFill></fill>"
                + "</fills>"
                + "<borders count=\"2\">"
                + "<border><left/><right/><top/><bottom/><diagonal/></border>"
                + "<border><left style=\"thin\"><color rgb=\"FFD9E2F3\"/></left><right style=\"thin\"><color rgb=\"FFD9E2F3\"/></right><top style=\"thin\"><color rgb=\"FFD9E2F3\"/></top><bottom style=\"thin\"><color rgb=\"FFD9E2F3\"/></bottom><diagonal/></border>"
                + "</borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"7\">"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
                + "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"3\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>"
                + "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                + "<xf numFmtId=\"3\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                + "<xf numFmtId=\"165\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"
                + "</cellXfs>"
                + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
                + "</styleSheet>";
    }

    private static String xmlEscape(String teks) {
        if (teks == null) {
            return "";
        }
        StringBuilder karakterValid = new StringBuilder();
        for (int i = 0; i < teks.length();) {
            int kode = teks.codePointAt(i);
            i += Character.charCount(kode);
            boolean validXml = kode == 0x9 || kode == 0xA || kode == 0xD
                    || (kode >= 0x20 && kode <= 0xD7FF)
                    || (kode >= 0xE000 && kode <= 0xFFFD)
                    || (kode >= 0x10000 && kode <= 0x10FFFF);
            if (validXml) {
                karakterValid.appendCodePoint(kode);
            }
        }
        return karakterValid.toString()
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static String kolomExcel(int nomor) {
        StringBuilder hasil = new StringBuilder();
        while (nomor > 0) {
            int sisa = (nomor - 1) % 26;
            hasil.insert(0, (char) ('A' + sisa));
            nomor = (nomor - 1) / 26;
        }
        return hasil.toString();
    }

    private static final class XCell {

        final String nilai;
        final boolean numerik;
        final int gaya;

        private XCell(String nilai, boolean numerik, int gaya) {
            this.nilai = nilai;
            this.numerik = numerik;
            this.gaya = gaya;
        }

        static XCell teks(String nilai, int gaya) {
            return new XCell(nilai == null ? "" : nilai, false, gaya);
        }

        static XCell angka(long nilai, int gaya) {
            return new XCell(String.valueOf(nilai), true, gaya);
        }

        static XCell angka(BigDecimal nilai, int gaya) {
            return new XCell(nilai == null ? "0" : nilai.toPlainString(), true, gaya);
        }

        static XCell desimal(double nilai, int gaya) {
            return new XCell(BigDecimal.valueOf(nilai).toPlainString(), true, gaya);
        }

        static XCell kosong(int gaya) {
            return new XCell("", false, gaya);
        }

        String toXml(String referensi) {
            if (numerik) {
                return "<c r=\"" + referensi + "\" s=\"" + gaya + "\"><v>"
                        + xmlEscape(nilai) + "</v></c>";
            }
            return "<c r=\"" + referensi + "\" s=\"" + gaya
                    + "\" t=\"inlineStr\"><is><t xml:space=\"preserve\">"
                    + xmlEscape(nilai) + "</t></is></c>";
        }
    }

    private static final class SheetBuilder {

        private final List<String> baris = new ArrayList<>();
        private final List<String> gabungan = new ArrayList<>();
        private int nomorBaris = 0;

        void addRow(XCell... sel) {
            nomorBaris++;
            StringBuilder xml = new StringBuilder();
            xml.append("<row r=\"").append(nomorBaris).append("\">");
            for (int i = 0; i < sel.length; i++) {
                if (sel[i] != null) {
                    xml.append(sel[i].toXml(kolomExcel(i + 1) + nomorBaris));
                }
            }
            xml.append("</row>");
            baris.add(xml.toString());
        }

        void addBlankRow() {
            nomorBaris++;
            baris.add("<row r=\"" + nomorBaris + "\"/>");
        }

        void addSection(String judul) {
            int barisBagian = nomorBaris + 1;
            addRow(XCell.teks(judul, 3));
            gabungan.add("A" + barisBagian + ":C" + barisBagian);
        }

        void merge(String referensi) {
            gabungan.add(referensi);
        }

        String toXml() {
            StringBuilder xml = new StringBuilder();
            xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                    .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
                    .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
                    .append("<sheetViews><sheetView workbookViewId=\"0\"/></sheetViews>")
                    .append("<sheetFormatPr defaultRowHeight=\"19\"/>")
                    .append("<cols>")
                    .append("<col min=\"1\" max=\"1\" width=\"52\" customWidth=\"1\"/>")
                    .append("<col min=\"2\" max=\"2\" width=\"26\" customWidth=\"1\"/>")
                    .append("<col min=\"3\" max=\"3\" width=\"20\" customWidth=\"1\"/>")
                    .append("</cols><sheetData>");
            for (String row : baris) {
                xml.append(row);
            }
            xml.append("</sheetData>");
            if (!gabungan.isEmpty()) {
                xml.append("<mergeCells count=\"").append(gabungan.size()).append("\">");
                for (String range : gabungan) {
                    xml.append("<mergeCell ref=\"").append(range).append("\"/>");
                }
                xml.append("</mergeCells>");
            }
            xml.append("<pageMargins left=\"0.35\" right=\"0.35\" top=\"0.50\" bottom=\"0.50\" header=\"0.20\" footer=\"0.20\"/>")
                    .append("</worksheet>");
            return xml.toString();
        }
    }
}