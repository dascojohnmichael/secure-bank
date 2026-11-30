package com.securebank.ui;

import com.securebank.security.FaceBiometricService;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class BiometricCaptureDialog extends JDialog {

    private static final double REQUIRED_CONFIDENCE = 0.70;

    private final String userId;
    private final boolean enrollMode;
    private final String enrolledTemplatePath;
    private final FaceBiometricService biometricService = new FaceBiometricService();

    private BufferedImage loadedImage;
    private File tempCapturedFile;
    private boolean succeeded = false;
    private String enrolledPathResult;

    private JLabel previewLabel;
    private JLabel statusLabel;
    private JButton actionBtn;

    public BiometricCaptureDialog(Window owner, String userId, boolean enrollMode, String enrolledTemplatePath) {
        super(owner,
                enrollMode ? "Enroll Facial Biometrics — " + userId : "Facial Biometric Verification — " + userId,
                ModalityType.APPLICATION_MODAL);
        this.userId = userId;
        this.enrollMode = enrollMode;
        this.enrolledTemplatePath = enrolledTemplatePath;

        initUI();
        pack();
        setMinimumSize(new Dimension(560, 450));
        setLocationRelativeTo(owner);
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));
        root.setBackground(Theme.BG_LIGHT);

        JLabel header = new JLabel(
                enrollMode
                        ? "Capture from camera or select a clear front-facing photo to enroll " + userId
                        : "Capture live from camera or select a face image to verify " + userId,
                SwingConstants.CENTER
        );
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setForeground(Theme.PRIMARY_NAVY);
        root.add(header, BorderLayout.NORTH);

        previewLabel = new JLabel("No image loaded yet. Click 'Capture from Camera' or 'Select Face Image'.", SwingConstants.CENTER);
        previewLabel.setOpaque(true);
        previewLabel.setBackground(new Color(24, 28, 36));
        previewLabel.setForeground(Color.LIGHT_GRAY);
        previewLabel.setPreferredSize(new Dimension(460, 250));
        previewLabel.setBorder(BorderFactory.createLineBorder(new Color(70, 80, 95), 1));
        root.add(previewLabel, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout(6, 8));
        southPanel.setOpaque(false);

        statusLabel = new JLabel(
                enrollMode
                        ? "Ready for live camera capture or file selection."
                        : "Click 'Capture from Camera' to take a live snapshot.",
                SwingConstants.CENTER
        );
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(Color.BLACK);
        southPanel.add(statusLabel, BorderLayout.NORTH);

        JButton cameraBtn = styleBtn("Capture from Camera", Theme.PRIMARY_NAVY);
        JButton chooseBtn = styleBtn("Select Face Image", Theme.SECONDARY_BLUE);
        actionBtn = styleBtn(enrollMode ? "Save Biometric" : "Verify Biometrics", new Color(22, 120, 74));
        actionBtn.setEnabled(false);
        JButton cancelBtn = styleBtn("Cancel", new Color(90, 98, 110));

        cameraBtn.addActionListener(e -> captureFromCamera());
        chooseBtn.addActionListener(e -> chooseImage());
        actionBtn.addActionListener(e -> performAction());
        cancelBtn.addActionListener(e -> {
            cleanupTempFile();
            dispose();
        });

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        btnRow.setOpaque(false);
        btnRow.add(cameraBtn);
        btnRow.add(chooseBtn);
        btnRow.add(actionBtn);
        btnRow.add(cancelBtn);

        southPanel.add(btnRow, BorderLayout.SOUTH);
        root.add(southPanel, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JButton styleBtn(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(Color.BLACK);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(true);
        b.setFocusPainted(false);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setBorder(new EmptyBorder(7, 12, 7, 12));
        return b;
    }

    private void captureFromCamera() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win")) {
            statusLabel.setText("Live camera capture is configured for Windows; use 'Select Face Image'.");
            return;
        }

        cameraCaptureProgress(true);
        new SwingWorker<BufferedImage, Void>() {
            private String errorMessage;
            private File outFile;

            @Override
            protected BufferedImage doInBackground() {
                try {
                    Path bioDir = Path.of("vault_storage", "biometrics");
                    Files.createDirectories(bioDir);
                    outFile = bioDir.resolve(userId + "_live_" + System.currentTimeMillis() + ".jpg").toFile();

                    String escapedPath = outFile.getAbsolutePath().replace("'", "''");
                    String psScript =
                            "$ErrorActionPreference = 'Stop'; " +
                            "try { " +
                            "  Add-Type -AssemblyName System.Runtime.WindowsRuntime; " +
                            "  $mcType = [Windows.Media.Capture.MediaCapture, Windows.Media.Capture, ContentType=WindowsRuntime]; " +
                            "  $setType = [Windows.Media.Capture.MediaCaptureInitializationSettings, Windows.Media.Capture, ContentType=WindowsRuntime]; " +
                            "  $modeType = [Windows.Media.Capture.StreamingCaptureMode, Windows.Media.Capture, ContentType=WindowsRuntime]; " +
                            "  $propType = [Windows.Media.MediaProperties.ImageEncodingProperties, Windows.Media.MediaProperties, ContentType=WindowsRuntime]; " +
                            "  $folderType = [Windows.Storage.StorageFolder, Windows.Storage, ContentType=WindowsRuntime]; " +
                            "  $fileType = [Windows.Storage.StorageFile, Windows.Storage, ContentType=WindowsRuntime]; " +
                            "  $colType = [Windows.Storage.CreationCollisionOption, Windows.Storage, ContentType=WindowsRuntime]; " +
                            "  $extType = [System.WindowsRuntimeSystemExtensions]; " +
                            "  $asTaskAction = $extType.GetMethods() | Where-Object { " +
                            "    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.FullName -eq 'Windows.Foundation.IAsyncAction' " +
                            "  } | Select-Object -First 1; " +
                            "  $asTaskGen = $extType.GetMethods() | Where-Object { " +
                            "    $_.Name -eq 'AsTask' -and $_.IsGenericMethodDefinition -and $_.GetParameters().Count -eq 1 " +
                            "  } | Select-Object -First 1; " +
                            "  $asTaskFolder = $asTaskGen.MakeGenericMethod($folderType); " +
                            "  $asTaskFile = $asTaskGen.MakeGenericMethod($fileType); " +
                            "  $mc = New-Object $mcType; " +
                            "  $settings = New-Object $setType; " +
                            "  $settings.StreamingCaptureMode = $modeType::Video; " +
                            "  $initAsync = $mc.InitializeAsync($settings); " +
                            "  $asTaskAction.Invoke($null, @($initAsync)).GetAwaiter().GetResult(); " +
                            "  [string]$fullPath = '" + escapedPath + "'; " +
                            "  [string]$dir = [System.IO.Path]::GetDirectoryName($fullPath); " +
                            "  [string]$name = [System.IO.Path]::GetFileName($fullPath); " +
                            "  $getFolderM = $folderType.GetMethod('GetFolderFromPathAsync', [type[]]@([string])); " +
                            "  $folderAsync = $getFolderM.Invoke($null, ([object[]]@($dir))); " +
                            "  $folder = $asTaskFolder.Invoke($null, ([object[]]@($folderAsync))).GetAwaiter().GetResult(); " +
                            "  $createFileM = $folderType.GetMethod('CreateFileAsync', [type[]]@([string], $colType)); " +
                            "  $createAsync = $createFileM.Invoke($folder, ([object[]]@($name, $colType::ReplaceExisting))); " +
                            "  $file = $asTaskFile.Invoke($null, ([object[]]@($createAsync))).GetAwaiter().GetResult(); " +
                            "  $createJpegM = $propType.GetMethod('CreateJpeg', [type[]]@()); " +
                            "  $props = $createJpegM.Invoke($null, ([object[]]@())); " +
                            "  $capM = $mcType.GetMethod('CapturePhotoToStorageFileAsync', [type[]]@($propType, $fileType)); " +
                            "  $capAsync = $capM.Invoke($mc, ([object[]]@($props, $file))); " +
                            "  $asTaskAction.Invoke($null, ([object[]]@($capAsync))).GetAwaiter().GetResult(); " +
                            "  $mc.Dispose(); " +
                            "  Write-Output 'CAPTURED'; " +
                            "} catch { " +
                            "  Write-Output ('ERR: ' + $_.Exception.Message); exit 1 " +
                            "}";

                    ProcessBuilder pb = new ProcessBuilder(
                            "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", psScript
                    );
                    pb.redirectErrorStream(true);
                    Process proc = pb.start();

                    StringBuilder output = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            output.append(line.trim()).append(" ");
                        }
                    }

                    int exitCode = proc.waitFor();
                    String rawOut = output.toString().trim();

                    if (exitCode != 0 || !outFile.exists() || outFile.length() == 0) {
                        if (outFile.exists()) outFile.delete();
                        errorMessage = rawOut.isEmpty()
                                ? "Camera capture failed. Check Windows Camera privacy settings."
                                : rawOut;
                        return null;
                    }

                    BufferedImage img = ImageIO.read(outFile);
                    if (img == null) {
                        outFile.delete();
                        errorMessage = "Captured camera image could not be decoded.";
                        return null;
                    }
                    return img;
                } catch (Exception ex) {
                    if (outFile != null && outFile.exists()) outFile.delete();
                    errorMessage = "Camera capture error: " + ex.getMessage();
                    return null;
                }
            }

            @Override
            protected void done() {
                cameraCaptureProgress(false);
                try {
                    BufferedImage img = get();
                    if (img != null) {
                        cleanupTempFile();
                        tempCapturedFile = outFile;
                        applyLoadedImage(img, "Live Camera Snapshot (" + outFile.getName() + ")");
                    } else {
                        statusLabel.setText(errorMessage != null ? errorMessage : "Camera capture unsuccessful.");
                        JOptionPane.showMessageDialog(BiometricCaptureDialog.this,
                                (errorMessage != null ? errorMessage : "Camera capture unsuccessful.")
                                        + "\n\nCheck Windows Settings > Privacy & security > Camera, or use 'Select Face Image'.",
                                "Camera Notice", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Error reading camera result: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void cameraCaptureProgress(boolean capturing) {
        setCursor(Cursor.getPredefinedCursor(capturing ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        statusLabel.setText(capturing ? "Capturing from ASUS HD webcam... look at the camera." : statusLabel.getText());
    }

    private void chooseImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Face Biometric Image");
        int res = chooser.showOpenDialog(this);
        if (res != JFileChooser.APPROVE_OPTION || chooser.getSelectedFile() == null) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            BufferedImage img = ImageIO.read(file);
            if (img == null) {
                JOptionPane.showMessageDialog(this, "Unsupported or unreadable image file.", "Image Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            cleanupTempFile();
            applyLoadedImage(img, file.getName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load image: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void applyLoadedImage(BufferedImage img, String sourceName) {
        this.loadedImage = img;
        Image scaled = img.getScaledInstance(440, 240, Image.SCALE_SMOOTH);
        previewLabel.setText(null);
        previewLabel.setIcon(new ImageIcon(scaled));
        statusLabel.setText("Loaded: " + sourceName + " (" + img.getWidth() + "x" + img.getHeight() + ")");
        actionBtn.setEnabled(true);
    }

    private void performAction() {
        if (loadedImage == null) {
            JOptionPane.showMessageDialog(this, "Capture from camera or select a face image first.");
            return;
        }

        if (enrollMode) {
            try {
                String savedPath = biometricService.enrollUserFace(userId, loadedImage);
                this.enrolledPathResult = savedPath;
                this.succeeded = true;
                cleanupTempFile();
                JOptionPane.showMessageDialog(this,
                        "Facial biometric enrolled for " + userId + ".\nSaved template: " + enrolledPathResult,
                        "Enrollment Complete", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Failed to save biometric template: " + ex.getMessage(),
                        "Enrollment Error", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            FaceBiometricService.VerificationResult result =
                    biometricService.verifyUserFace(enrolledTemplatePath, loadedImage);

            if (result.isVerified()) {
                this.succeeded = true;
                cleanupTempFile();
                JOptionPane.showMessageDialog(this,
                        String.format("Biometric verified! Confidence: %.1f%% (Threshold: %.1f%%)",
                                result.getConfidence() * 100.0,
                                REQUIRED_CONFIDENCE * 100.0),
                        "Verification Passed", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } else {
                this.succeeded = false;
                statusLabel.setText(String.format("Mismatch (%.1f%% < %.1f%%). Try again.",
                        result.getConfidence() * 100.0,
                        REQUIRED_CONFIDENCE * 100.0));
                JOptionPane.showMessageDialog(this,
                        String.format("Face verification failed.\nConfidence: %.1f%% (Required: %.1f%%)\n%s",
                                result.getConfidence() * 100.0,
                                REQUIRED_CONFIDENCE * 100.0,
                                result.getMessage()),
                        "Verification Failed", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void cleanupTempFile() {
        if (tempCapturedFile != null && tempCapturedFile.exists()) {
            tempCapturedFile.delete();
        }
        tempCapturedFile = null;
    }

    public boolean isSucceeded() {
        return succeeded;
    }

    public String getEnrolledPathResult() {
        return enrolledPathResult;
    }
}