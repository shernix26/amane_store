package Utils;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.util.Iterator;

public class BannerImageUtil {

    private static final long MAX_SIZE = 5L * 1024L * 1024L;

    public static class HasilGambar {

        private final byte[] data;
        private final String mimeType;
        private final String namaFile;

        public HasilGambar(byte[] data, String mimeType, String namaFile) {
            this.data = data;
            this.mimeType = mimeType;
            this.namaFile = namaFile;
        }

        public byte[] getData() {
            return data;
        }

        public String getMimeType() {
            return mimeType;
        }

        public String getNamaFile() {
            return namaFile;
        }
    }

    public static HasilGambar validasiDanBaca(File file)
            throws IOException {

        if (file == null || !file.isFile()) {
            throw new IOException("File gambar tidak ditemukan.");
        }

        long ukuran = file.length();

        if (ukuran <= 0) {
            throw new IOException("File gambar kosong.");
        }

        if (ukuran > MAX_SIZE) {
            throw new IOException("Ukuran gambar maksimal 5 MB.");
        }

        byte[] bytes = Files.readAllBytes(file.toPath());

        String format = deteksiFormat(bytes);

        String mimeType;

        if ("jpeg".equals(format)) {
            mimeType = "image/jpeg";
        } else if ("png".equals(format)) {
            mimeType = "image/png";
        } else {
            throw new IOException(
                    "Format gambar hanya boleh JPG, JPEG, atau PNG."
            );
        }

        BufferedImage gambar = ImageIO.read(
                new ByteArrayInputStream(bytes)
        );

        if (gambar == null) {
            throw new IOException("File bukan gambar yang valid.");
        }

        if (gambar.getWidth() <= 0 || gambar.getHeight() <= 0) {
            throw new IOException("Dimensi gambar tidak valid.");
        }

        return new HasilGambar(
                bytes,
                mimeType,
                file.getName()
        );
    }

    private static String deteksiFormat(byte[] bytes)
            throws IOException {

        try (ImageInputStream input = ImageIO.createImageInputStream(
                new ByteArrayInputStream(bytes))) {

            if (input == null) {
                throw new IOException("Gambar tidak dapat dibaca.");
            }

            Iterator<ImageReader> readers
                    = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new IOException(
                        "Signature file gambar tidak dikenali."
                );
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(input, true, true);

                String format = reader.getFormatName()
                        .toLowerCase();

                if ("jpg".equals(format)) {
                    format = "jpeg";
                }

                return format;

            } finally {
                reader.dispose();
            }
        }
    }
}
