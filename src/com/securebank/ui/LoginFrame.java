package com.securebank.ui;

import com.securebank.data.DataStore;
import com.securebank.model.User;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class LoginFrame extends JFrame {
    private JTextField userIdField;
    private JPasswordField passwordField;
    private JCheckBox showPasswordBox;
    private char defaultEchoChar;
    private int failedAttempts = 0;

    public LoginFrame() {
        setTitle("SecureBank Offline — DOST Scholar Portal");
        setSize(470, 610);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        Image appIcon = LogoHelper.getAppIconImage();
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);

        JPanel header = new JPanel();
        header.setBackground(Theme.PRIMARY_NAVY);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(new EmptyBorder(20, 24, 20, 24));

        ImageIcon loginLogo = LogoHelper.getScaledLogoIcon(56, 56);
        if (loginLogo != null) {
            JLabel loginLogoLbl = new JLabel(loginLogo);
            loginLogoLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
            header.add(loginLogoLbl);
            header.add(Box.createVerticalStrut(8));
        }

        JLabel title = new JLabel("SECUREBANK");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Offline Desktop Banking for DOST Scholars");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(new Color(200, 215, 235));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        root.add(header, BorderLayout.NORTH);

        // Semi-transparent card para makita sa likod ang background watermark logo
        JPanel formCard = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setColor(new Color(255, 255, 255, 220));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        formCard.setOpaque(false);
        formCard.setBorder(new EmptyBorder(22, 32, 22, 32));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        JLabel lblId = new JLabel("Account / Scholar ID");
        lblId.setFont(Theme.FONT_BOLD);
        gbc.gridy = 0;
        formCard.add(lblId, gbc);

        userIdField = new JTextField();
        userIdField.setFont(Theme.FONT_BODY);
        userIdField.setPreferredSize(new Dimension(200, 35));
        gbc.gridy = 1;
        gbc.insets = new Insets(5, 0, 14, 0);
        formCard.add(userIdField, gbc);

        JLabel lblPass = new JLabel("Password");
        lblPass.setFont(Theme.FONT_BOLD);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 0, 0);
        formCard.add(lblPass, gbc);

        passwordField = new JPasswordField();
        defaultEchoChar = passwordField.getEchoChar();
        passwordField.setFont(Theme.FONT_BODY);
        passwordField.setPreferredSize(new Dimension(200, 35));
        gbc.gridy = 3;
        gbc.insets = new Insets(5, 0, 6, 0);
        formCard.add(passwordField, gbc);

        showPasswordBox = new JCheckBox("Show Password");
        showPasswordBox.setOpaque(false);
        showPasswordBox.setFont(Theme.FONT_BODY);
        showPasswordBox.addActionListener(e -> {
            if (showPasswordBox.isSelected()) {
                passwordField.setEchoChar((char) 0);
            } else {
                passwordField.setEchoChar(defaultEchoChar);
            }
        });
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 16, 0);
        formCard.add(showPasswordBox, gbc);

        JButton loginBtn = createNavyTextButton("Sign In Securely");
        loginBtn.setPreferredSize(new Dimension(200, 38));
        loginBtn.addActionListener(e -> handleLogin());
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 14, 0);
        formCard.add(loginBtn, gbc);

        JPanel demoPanel = new JPanel(new GridLayout(2, 2, 6, 6));
        demoPanel.setBackground(new Color(241, 245, 249, 235));
        demoPanel.setBorder(BorderFactory.createTitledBorder("Quick Fill Offline Demo Accounts"));

        demoPanel.add(createQuickBtn("Scholar", "2026-0001", "scholar123"));
        demoPanel.add(createQuickBtn("Finance Officer", "FIN-01", "finance123"));
        demoPanel.add(createQuickBtn("Coordinator", "SFAU-01", "coord123"));
        demoPanel.add(createQuickBtn("Sys Admin", "ADMIN-01", "admin123"));

        gbc.gridy = 6;
        gbc.insets = new Insets(6, 0, 0, 0);
        formCard.add(demoPanel, gbc);

        root.add(formCard, BorderLayout.CENTER);
        JPanel watermarkBg = LogoHelper.createWatermarkBackgroundPanel(root, 0.16f, 260);
        setContentPane(watermarkBg);
    }

    private JButton createNavyTextButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(new Color(226, 234, 245));
        b.setForeground(Theme.PRIMARY_NAVY);
        b.setFont(Theme.FONT_BOLD);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorder(BorderFactory.createLineBorder(Theme.PRIMARY_NAVY, 2));
        return b;
    }

    private JButton createQuickBtn(String label, String id, String pass) {
        JButton b = createNavyTextButton(label);
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setBorder(BorderFactory.createLineBorder(Theme.PRIMARY_NAVY, 1));
        b.addActionListener(e -> {
            userIdField.setText(id);
            passwordField.setText(pass);
        });
        return b;
    }

    private void handleLogin() {
        String id = userIdField.getText().trim();
        String pass = new String(passwordField.getPassword());

        DataStore store = DataStore.getInstance();
        User user = store.getUsers().get(id);

        if (user == null || !user.getPassword().equals(pass)) {
            failedAttempts++;
            store.logSecurity(id.isEmpty() ? "UNKNOWN" : id, "Failed login attempt #" + failedAttempts);
            if (user != null && failedAttempts >= 3) {
                store.logSecurity(user.getUserId(), "Failed login attempt #" + failedAttempts + " (Account locked/inactive).");
            }
            JOptionPane.showMessageDialog(this, "Invalid User ID or Password.", "Authentication Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!user.isActive()) {
            JOptionPane.showMessageDialog(this, "Account is inactive/suspended. Contact System Administrator.", "Access Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }

        store.logSecurity(user.getUserId(), "Successful offline login (" + user.getRole().getDisplayName() + ").");
        dispose();
        new MainDashboardFrame(user).setVisible(true);
    }
}