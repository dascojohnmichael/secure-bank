package com.securebank.security;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public class FaceBiometricService {
    private static final String BIOMETRIC_DIR = "vault_storage/biometrics";
    private static final int TEMPLATE_SIZE = 128;
    private static final double MATCH_THRESHOLD = 0.70;

    public FaceBiometricService() {
        new File(BIOMETRIC_DIR).mkdirs();
    }

    /**
     * Normalizes a captured or uploaded portrait image to a 128x128 grayscale template.
     */
    public BufferedImage normalizeTemplate(BufferedImage source) {
        if (source == null) {
            return null;
        }
        BufferedImage normalized = new BufferedImage(TEMPLATE_SIZE, TEMPLATE_SIZE, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g2d = normalized.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.drawImage(source, 0, 0, TEMPLATE_SIZE, TEMPLATE_SIZE, null);
        g2d.dispose();
        return normalized;
    }

    /**
     * Saves the user's enrolled biometric template to vault_storage/biometrics/<userId>_biometric.png
     */
    public String enrollUserFace(String userId, BufferedImage image) throws Exception {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID is required for biometric enrollment.");
        }
        BufferedImage template = normalizeTemplate(image);
        if (template == null) {
            throw new IllegalStateException("Unable to process biometric image.");
        }
        Files.createDirectories(Path.of(BIOMETRIC_DIR));
        File outFile = new File(BIOMETRIC_DIR, userId + "_biometric.png");
        ImageIO.write(template, "png", outFile);
        return outFile.getPath();
    }

    /**
     * Compares a verification image against the enrolled template using normalized pixel correlation.
     */
    public VerificationResult verifyUserFace(String templatePath, BufferedImage candidateImage) {
        if (templatePath == null || templatePath.isBlank()) {
            return new VerificationResult(false, 0.0, "No enrolled biometric template found.");
        }
        File templateFile = new File(templatePath);
        if (!templateFile.exists()) {
            return new VerificationResult(false, 0.0, "Enrolled biometric file is missing on disk.");
        }
        BufferedImage candidateNorm = normalizeTemplate(candidateImage);
        if (candidateNorm == null) {
            return new VerificationResult(false, 0.0, "Unable to read verification image.");
        }

        try {
            BufferedImage stored = normalizeTemplate(ImageIO.read(templateFile));
            if (stored == null) {
                return new VerificationResult(false, 0.0, "Stored biometric template is unreadable.");
            }

            long sumA = 0;
            long sumB = 0;
            int totalPixels = TEMPLATE_SIZE * TEMPLATE_SIZE;
            int[] a = new int[totalPixels];
            int[] b = new int[totalPixels];

            int idx = 0;
            for (int y = 0; y < TEMPLATE_SIZE; y++) {
                for (int x = 0; x < TEMPLATE_SIZE; x++) {
                    int pa = stored.getRGB(x, y) & 0xFF;
                    int pb = candidateNorm.getRGB(x, y) & 0xFF;
                    a[idx] = pa;
                    b[idx] = pb;
                    sumA += pa;
                    sumB += pb;
                    idx++;
                }
            }

            double meanA = (double) sumA / totalPixels;
            double meanB = (double) sumB / totalPixels;
            double num = 0.0;
            double denA = 0.0;
            double denB = 0.0;

            for (int i = 0; i < totalPixels; i++) {
                double da = a[i] - meanA;
                double db = b[i] - meanB;
                num += da * db;
                denA += da * da;
                denB += db * db;
            }

            double denom = Math.sqrt(denA * denB);
            double similarity = (denom > 0.0) ? Math.max(0.0, Math.min(1.0, (num / denom + 1.0) / 2.0)) : 0.0;

            boolean matched = similarity >= MATCH_THRESHOLD;
            String msg = matched
                    ? String.format("Biometric verified (Similarity: %.1f%%)", similarity * 100.0)
                    : String.format("Biometric mismatch (Similarity: %.1f%% — threshold %.0f%%)", similarity * 100.0, MATCH_THRESHOLD * 100.0);
            return new VerificationResult(matched, similarity, msg);
        } catch (Exception ex) {
            return new VerificationResult(false, 0.0, "Verification error: " + ex.getMessage());
        }
    }

    public static class VerificationResult {
        private final boolean verified;
        private final double confidence;
        private final String message;

        public VerificationResult(boolean verified, double confidence, String message) {
            this.verified = verified;
            this.confidence = confidence;
            this.message = message;
        }

        public boolean isVerified() {
            return verified;
        }

        public double getConfidence() {
            return confidence;
        }

        public String getMessage() {
            return message;
        }
    }
}