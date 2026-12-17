package component;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.JFrame;

public final class ResponsifikasiHelper {
    private ResponsifikasiHelper() {}

    public static ResponsiveImagePanel terapkan(JFrame frame, Component labelBackground, String pathGambar) {
        Container lama = frame.getContentPane();
        lama.doLayout();
        ResponsiveImagePanel background = new ResponsiveImagePanel(pathGambar);
        for (Component c : lama.getComponents()) {
            if (c == labelBackground) {
                continue;
            }
            Rectangle posisi = c.getBounds();
            lama.remove(c);
            background.addResponsive(c, posisi.x, posisi.y, posisi.width, posisi.height);
        }
        frame.setContentPane(background);
        frame.setMinimumSize(new Dimension(800, 500));
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        background.revalidate();
        background.repaint();
        return background;
    }
}