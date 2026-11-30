package com.securebank.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.swing.*;

public class LogoHelper {
    private static final String[] CANDIDATE_PATHS = {
            "resources/logo.jpg",
            "resources/logo.png",
            "resources/securebank_logo.jpg",
            "resources/securebank_logo.png",
            "assets/logo.jpg",
            "assets/logo.png"
    };

    private static final String[] CANDIDATE_RESOURCES = {
            "/logo.jpg",
            "/logo.png",
            "/securebank_logo.jpg",
            "/securebank_logo.png"
    };

    private static BufferedImage cachedLogo;
    private static boolean attemptedLoad = false;

    private LogoHelper() {
        // Utility class
    }

    public static Image getAppIconImage() {
        if (!attemptedLoad) {
            attemptedLoad = true;
            cachedLogo = loadLogoImage();
        }
        return cachedLogo;
    }

    public static ImageIcon getScaledLogoIcon(int width, int height) {
        Image raw = getAppIconImage();
        if (raw == null || width <= 0 || height <= 0) {
            return null;
        }
        Image scaled = raw.getScaledInstance(width, height, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    public static JPanel createWatermarkBackgroundPanel(Component content) {
        return createWatermarkBackgroundPanel(content, 0.07f, 280);
    }

    public static JPanel createWatermarkBackgroundPanel(Component content, float alpha, int maxSize) {
        JPanel panel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Image raw = getAppIconImage();
                if (raw == null) {
                    return;
                }

                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    int imgW = raw.getWidth(null);
                    int imgH = raw.getHeight(null);
                    if (imgW <= 0 || imgH <= 0) {
                        return;
                    }

                    int effectiveMax = Math.max(40, Math.min(maxSize, Math.min(getWidth(), getHeight()) - 40));
                    double scale = Math.min((double) effectiveMax / imgW, (double) effectiveMax / imgH);
                    int drawW = Math.max(1, (int) Math.round(imgW * scale));
                    int drawH = Math.max(1, (int) Math.round(imgH * scale));

                    int x = (getWidth() - drawW) / 2;
                    int y = (getHeight() - drawH) / 2;

                    float safeAlpha = Math.max(0.02f, Math.min(1.0f, alpha));
                    g2.drawImage(raw, x, y, drawW, drawH, null);
                } finally {
                    g2.dispose();
                }
            }
        };

        panel.setOpaque(true);
        panel.setBackground(Theme.BG_LIGHT);
        if (content != null) {
            panel.add(content, BorderLayout.CENTER);
        }
        return panel;
    }

    private static BufferedImage loadLogoImage() {
        for (String path : CANDIDATE_PATHS) {
            try {
                File file = new File(path);
                if (file.exists() && file.isFile()) {
                    BufferedImage img = ImageIO.read(file);
                    if (img != null && img.getWidth() > 0 && img.getHeight() > 0) {
                        return img;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        for (String resourcePath : CANDIDATE_RESOURCES) {
            try (InputStream is = LogoHelper.class.getResourceAsStream(resourcePath)) {
                if (is != null) {
                    BufferedImage img = ImageIO.read(is);
                    if (img != null && img.getWidth() > 0 && img.getHeight() > 0) {
                        return img;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        return null;
    }
}
