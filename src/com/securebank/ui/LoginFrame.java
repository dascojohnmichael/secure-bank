package com.securebank.ui;

import com.securebank.data.DataStore;
import com.securebank.model.User;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.Map;

public class LoginFrame extends JFrame {

    private final DataStore dataStore;

    private JTextField userIdField;
    private JPasswordField passwordField;
    private JCheckBox showPasswordBox;
    private JButton signInBtn;

    public LoginFrame() {
        this(DataStore.getInstance());
    }

    public LoginFrame(DataStore dataStore) {
        super("SecureBank Offline - DOST Scholar Portal");
        this.dataStore = (dataStore != null) ? dataStore : DataStore.getInstance();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(520, 650);
        setMinimumSize(new Dimension(480, 600));
        setLocationRelativeTo(null);

        initUI();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setBackground(Theme.PRIMARY_NAVY);
        headerPanel.setBorder(new EmptyBorder(24, 20, 24, 20));

        JLabel titleLabel = new JLabel("SECUREBANK", SwingConstants.CENTER);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        titleLabel.setForeground(Color.WHITE);

        JLabel subtitleLabel = new JLabel("Offline Desktop Banking for DOST Scholars", SwingConstants.CENTER);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(215, 225, 240));
        subtitleLabel.setBorder(new EmptyBorder(6, 0, 0, 0));

        headerPanel.add(titleLabel);
        headerPanel.add(subtitleLabel);
        root.add(headerPanel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(24, 48, 24, 48));

        JLabel idLabel = new JLabel("Account / Scholar ID");
        idLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        idLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        idLabel.setForeground(new Color(20, 28, 40));

        userIdField = new JTextField();
        userIdField.setAlignmentX(Component.LEFT_ALIGNMENT);
        userIdField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        userIdField.setPreferredSize(new Dimension(400, 38));
        userIdField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        userIdField.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 194, 206), 1),
                new EmptyBorder(6, 10, 6, 10)
        ));

        JLabel passLabel = new JLabel("Password");
        passLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        passLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        passLabel.setForeground(new Color(20, 28, 40));
        passLabel.setBorder(new EmptyBorder(14, 0, 0, 0));

        passwordField = new JPasswordField();
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        passwordField.setPreferredSize(new Dimension(400, 38));
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 194, 206), 1),
                new EmptyBorder(6, 10, 6, 10)
        ));
        final char defaultEchoChar = passwordField.getEchoChar();

        showPasswordBox = new JCheckBox("Show Password");
        showPasswordBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        showPasswordBox.setBackground(Color.WHITE);
        showPasswordBox.setForeground(new Color(30, 38, 50));
        showPasswordBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        showPasswordBox.setFocusPainted(false);
        showPasswordBox.addActionListener(e ->
                passwordField.setEchoChar(showPasswordBox.isSelected() ? (char) 0 : defaultEchoChar));

        JPanel passCheckRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 6));
        passCheckRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passCheckRow.setBackground(Color.WHITE);
        passCheckRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        passCheckRow.add(showPasswordBox);

        signInBtn = new JButton("Sign In Securely");
        signInBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        signInBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        signInBtn.setPreferredSize(new Dimension(400, 42));
        signInBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        signInBtn.setBackground(new Color(225, 236, 248));
        signInBtn.setForeground(Theme.PRIMARY_NAVY);
        signInBtn.setOpaque(true);
        signInBtn.setContentAreaFilled(true);
        signInBtn.setFocusPainted(false);
        signInBtn.setBorder(new LineBorder(Theme.PRIMARY_NAVY, 2));
        signInBtn.addActionListener(e -> attemptLogin());
        passwordField.addActionListener(e -> attemptLogin());

        JPanel demoPanel = new JPanel(new GridLayout(2, 2, 10, 8));
        demoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        demoPanel.setBackground(Color.WHITE);
        demoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 86));
        demoPanel.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(new Color(195, 203, 214), 1),
                "Quick Fill Offline Demo Accounts",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Segoe UI", Font.PLAIN, 12),
                new Color(45, 55, 70)
        ));

        JButton scholarDemoBtn = createDemoBtn("Scholar", "SCHOLAR");
        JButton financeDemoBtn = createDemoBtn("Finance Officer", "FINANCE");
        JButton coordDemoBtn = createDemoBtn("Coordinator", "COORDINATOR");
        JButton adminDemoBtn = createDemoBtn("Sys Admin", "ADMIN");

        demoPanel.add(scholarDemoBtn);
        demoPanel.add(financeDemoBtn);
        demoPanel.add(coordDemoBtn);
        demoPanel.add(adminDemoBtn);

        JPanel demoWrapper = new JPanel(new BorderLayout());
        demoWrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        demoWrapper.setBackground(Color.WHITE);
        demoWrapper.setBorder(new EmptyBorder(18, 0, 0, 0));
        demoWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        demoWrapper.add(demoPanel, BorderLayout.CENTER);

        formPanel.add(idLabel);
        formPanel.add(Box.createVerticalStrut(6));
        formPanel.add(userIdField);
        formPanel.add(passLabel);
        formPanel.add(Box.createVerticalStrut(6));
        formPanel.add(passwordField);
        formPanel.add(passCheckRow);
        formPanel.add(Box.createVerticalStrut(10));
        formPanel.add(signInBtn);
        formPanel.add(demoWrapper);

        root.add(formPanel, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JButton createDemoBtn(String label, String roleKey) {
        JButton btn = new JButton(label);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(new Color(244, 247, 251));
        btn.setForeground(new Color(20, 28, 40));
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setFocusPainted(false);
        btn.setBorder(new LineBorder(new Color(145, 160, 180), 1));
        btn.addActionListener(e -> quickFillByRole(roleKey));
        return btn;
    }

    private void quickFillByRole(String roleKey) {
        Map<String, User> users = dataStore.getUsers();
        if (users != null) {
            for (User u : users.values()) {
                String r = String.valueOf(u.getRole()).toUpperCase();
                if (r.contains(roleKey)) {
                    userIdField.setText(u.getUserId());
                    passwordField.setText(u.getPassword());
                    return;
                }
            }
        }
        JOptionPane.showMessageDialog(this,
                "No demo account found for role: " + roleKey,
                "Demo Account", JOptionPane.INFORMATION_MESSAGE);
    }

    private void attemptLogin() {
        String id = userIdField.getText().trim();
        String pass = new String(passwordField.getPassword());

        if (id.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please enter both Account / Scholar ID and Password.",
                    "Login Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        User matched = null;
        Map<String, User> users = dataStore.getUsers();
        if (users != null) {
            User candidate = users.get(id);
            if (candidate != null && pass.equals(candidate.getPassword())) {
                matched = candidate;
            } else {
                for (User u : users.values()) {
                    if (id.equalsIgnoreCase(u.getUserId()) && pass.equals(u.getPassword())) {
                        matched = u;
                        break;
                    }
                }
            }
        }

        if (matched == null) {
            JOptionPane.showMessageDialog(this,
                    "Invalid Account / Scholar ID or Password.",
                    "Authentication Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }

        dispose();
        MainDashboardFrame dashboard = new MainDashboardFrame(matched);
        dashboard.setVisible(true);
    }
}
