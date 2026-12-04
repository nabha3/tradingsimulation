package gui;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.Icon;

/** Displays the supplied BullRun bull-and-market logo at any UI size. */
public final class BullRunLogo implements Icon {
    private static final BufferedImage LOGO = loadLogo();
    private final int size;

    public BullRunLogo(int size) {
        this.size = Math.max(16, size);
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(LOGO, x, y, size, size, component);
        g.dispose();
    }

    /** Creates a square image for the operating system's window icon. */
    public static BufferedImage image(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        new BullRunLogo(size).paintIcon(null, graphics, 0, 0);
        graphics.dispose();
        return image;
    }

    private static BufferedImage loadLogo() {
        try {
            BufferedImage logo = ImageIO.read(new File("docs/bullrun-logo.png"));
            if (logo != null) {
                return logo;
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not load docs/bullrun-logo.png", e);
        }
        throw new IllegalStateException("Could not load docs/bullrun-logo.png");
    }
}
