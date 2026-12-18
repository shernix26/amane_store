/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package component;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

/**
 *
 * @author user7
 */
public class ResponsiveImagePanel extends JPanel {
    private final BufferedImage backgroundImage;
    private final int lebarAsli;
    private final int tinggiAsli;
    private final Map<Component, Rectangle> posisiAsli = new HashMap<>();
    
    
    
    public ResponsiveImagePanel(String resourcePath) {
        backgroundImage = muatGambar(resourcePath);
        lebarAsli = backgroundImage.getWidth();
        tinggiAsli = backgroundImage.getHeight();
        setLayout(new ResponsiveLayout());
        setPreferredSize(new Dimension(lebarAsli, tinggiAsli));
        setOpaque(true);
    }
    
    
    
    public void addResponsive(Component komponen, int x, int y, int lebar, int tinggi) {
        posisiAsli.put(komponen, new Rectangle(x, y, lebar, tinggi));
        add(komponen);
    }
    
    
    
    private static BufferedImage muatGambar(String resourcePath) {
        URL url = ResponsiveImagePanel.class.getResource(resourcePath);
        if (url == null) {
            throw new IllegalArgumentException("Resource gambar tidak ditemukan: " + resourcePath);
        } try {
            BufferedImage gambar = ImageIO.read(url);
            if (gambar == null) {
                throw new IllegalStateException("Format gambar tidak didukung: " + resourcePath);
            }
            return gambar;
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Gagal membaca gambar: " + resourcePath, ex);
        }
    }
    
    
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), null);
        g2.dispose();
    }
    
    
    
    private class ResponsiveLayout implements LayoutManager {
        @Override
        public void addLayoutComponent(String name, Component comp) {
        }
        @Override
        public void removeLayoutComponent(Component comp) {
        }
        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return new Dimension(lebarAsli, tinggiAsli);
        }
        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(200, 150);
        }
        @Override
        public void layoutContainer(Container parent) {
            double skalaX = parent.getWidth() / (double) lebarAsli;
            double skalaY = parent.getHeight() / (double) tinggiAsli;
            for (Map.Entry<Component, Rectangle> entri : posisiAsli.entrySet()) {
                Rectangle asli = entri.getValue();
                entri.getKey().setBounds(
                        (int) Math.round(asli.x * skalaX),
                        (int) Math.round(asli.y * skalaY),
                        (int) Math.round(asli.width * skalaX),
                        (int) Math.round(asli.height * skalaY));
            }
        }
    }
}