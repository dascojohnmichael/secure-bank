package com.securebank.ui;

import com.securebank.data.DataStore;
import com.securebank.model.Transaction;
import com.securebank.model.User;
import java.awt.*;
import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class MainDashboardFrame extends JFrame {
    private final User currentUser;
    private final DataStore store;

    private JLabel totalBalanceLbl;
    private JLabel livingAllowanceLbl;
    private JLabel bookAllowanceLbl;
    private JLabel tuitionTotalLbl;
    private JLabel tuitionBreakdownLbl;

    private DefaultTableModel txTableModel;
    private JTextField txSearchField;
    private JComboBox<String> txLimitBox;

    private JTextField customAmountField;
    private JComboBox<String> fixedAmountBox;
    private JComboBox<String> categoryBox;
    private JTextField notesField;

    public MainDashboardFrame(User user) {
        this.currentUser = user;
        this.store = DataStore.getInstance();

        String safeName = (user != null && user.getFullName() != null) ? user.getFullName() : "User";
        String safeRole = (user != null && user.getRole() != null) ? user.getRole().getDisplayName() : "Account";

        setTitle("SecureBank Offline — " + safeName + " (" + safeRole + ")");
        setSize(1080, 720);
        setMinimumSize(new Dimension(920, 620));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        try {
            initUI();
        } catch (Throwable t) {
            t.printStackTrace();
            showFallbackError(t);
        }
    }

    private void showFallbackError(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        JTextArea area = new JTextArea("Dashboard error details:\n\n" + sw.toString());
        area.setEditable(false);
        area.setFont(new Font("Consolas", Font.PLAIN, 12));
        setContentPane(new JScrollPane(area));
        revalidate();
        repaint();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG_LIGHT);

        // Top Header Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Theme.PRIMARY_NAVY);
        topBar.setBorder(new EmptyBorder(12, 20, 12, 20));

        JLabel brandLbl = new JLabel("SECUREBANK OFFLINE  |  " + currentUser.getRole().getDisplayName().toUpperCase());
        brandLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
        brandLbl.setForeground(Color.WHITE);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightControls.setOpaque(false);

        JLabel userInfoLbl = new JLabel(currentUser.getFullName() + " (" + currentUser.getUserId() + ")");
        userInfoLbl.setFont(Theme.FONT_BOLD);
        userInfoLbl.setForeground(new Color(220, 232, 248));

        JButton logoutBtn = styleButton("Logout", Color.WHITE, Theme.PRIMARY_NAVY);
        logoutBtn.addActionListener(e -> {
            store.logSecurity(currentUser.getUserId(), "Logged out of offline session.");
            store.saveToDisk();
            dispose();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        });

        rightControls.add(userInfoLbl);
        rightControls.add(logoutBtn);

        topBar.add(brandLbl, BorderLayout.WEST);
        topBar.add(rightControls, BorderLayout.EAST);
        root.add(topBar, BorderLayout.NORTH);

        // Role-based Tabs
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.FONT_BOLD);

        if (currentUser.getRole() == User.Role.SCHOLAR) {
            tabs.addTab("Stipend & Withdraw", buildScholarPortalPanel());
            tabs.addTab("Scholarship Document Vault", buildDocumentVaultPanel());
            tabs.addTab("Security Settings", buildSecuritySettingsPanel());
        } else if (currentUser.getRole() == User.Role.FINANCE_OFFICER) {
            tabs.addTab("Stipend Disbursement", buildFinanceDisbursementPanel());
            tabs.addTab("Scholar Directory", buildScholarDirectoryPanel());
        } else if (currentUser.getRole() == User.Role.SCHOLARSHIP_COORDINATOR) {
            tabs.addTab("Scholar Monitoring", buildCoordinatorPanel());
            tabs.addTab("See Scholar Uploaded Document", createSeeScholarUploadedDocumentPanel());
        } else if (currentUser.getRole() == User.Role.SYSTEM_ADMIN) {
            tabs.addTab("User & Account Admin", buildAdminPanel());
            tabs.addTab("System Audit Log", buildAuditLogPanel());
            tabs.addTab("See Scholar Uploaded Document", createSeeScholarUploadedDocumentPanel());
        }

        root.add(tabs, BorderLayout.CENTER);
        setContentPane(root);
        revalidate();
        repaint();
    }

    // SCHOLAR PORTAL: Balances, Withdrawal, Receipt Export, and Search/Filter
    private JPanel buildScholarPortalPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        panel.setBackground(Theme.BG_LIGHT);

        JPanel cardsPanel = new JPanel(new GridLayout(1, 4, 12, 12));
        cardsPanel.setOpaque(false);

        totalBalanceLbl = new JLabel();
        livingAllowanceLbl = new JLabel();
        bookAllowanceLbl = new JLabel();
        tuitionTotalLbl = new JLabel();
        tuitionBreakdownLbl = new JLabel();

        cardsPanel.add(createStatCard("Total Balance", totalBalanceLbl, null));
        cardsPanel.add(createStatCard("Living Allowance", livingAllowanceLbl, null));
        cardsPanel.add(createStatCard("Book Allowance", bookAllowanceLbl, null));
        cardsPanel.add(createStatCard("Tuition Allocation", tuitionTotalLbl, tuitionBreakdownLbl));

        panel.add(cardsPanel, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setDividerLocation(360);
        split.setOpaque(false);

        JPanel withdrawCard = new JPanel();
        withdrawCard.setLayout(new BoxLayout(withdrawCard, BoxLayout.Y_AXIS));
        withdrawCard.setBackground(Color.WHITE);
        withdrawCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Withdraw Stipend / Allowance"),
                new EmptyBorder(12, 14, 12, 14)
        ));

        categoryBox = new JComboBox<>(new String[]{
                "Living Allowance",
                "Book Allowance",
                "Tuition"
        });
        categoryBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        fixedAmountBox = new JComboBox<>(new String[]{
                "",
                "500.00",
                "1000.00",
                "2000.00",
                "5000.00",
                "8000.00"
        });
        fixedAmountBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        customAmountField = new JTextField();
        customAmountField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        notesField = new JTextField();
        notesField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JButton withdrawBtn = styleButton("Withdraw & Confirm PIN", Theme.PRIMARY_NAVY, Color.WHITE);
        withdrawBtn.setAlignmentX(Component.LEFT_ALIGNMENT);

        withdrawCard.add(createFieldLabel("Allowance Category:"));
        withdrawCard.add(Box.createVerticalStrut(4));
        withdrawCard.add(categoryBox);
        withdrawCard.add(Box.createVerticalStrut(10));

        withdrawCard.add(createFieldLabel("Fixed Amount Box (Optional):"));
        withdrawCard.add(Box.createVerticalStrut(4));
        withdrawCard.add(fixedAmountBox);
        withdrawCard.add(Box.createVerticalStrut(10));

        withdrawCard.add(createFieldLabel("Custom Amount (PHP):"));
        withdrawCard.add(Box.createVerticalStrut(4));
        withdrawCard.add(customAmountField);
        withdrawCard.add(Box.createVerticalStrut(10));

        withdrawCard.add(createFieldLabel("Purpose / Notes:"));
        withdrawCard.add(Box.createVerticalStrut(4));
        withdrawCard.add(notesField);
        withdrawCard.add(Box.createVerticalStrut(14));
        withdrawCard.add(withdrawBtn);

        withdrawBtn.addActionListener(e -> handleScholarWithdrawal());

        JPanel txPanel = new JPanel(new BorderLayout(8, 8));
        txPanel.setBackground(Color.WHITE);
        txPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Transaction History"),
                new EmptyBorder(10, 10, 10, 10)
        ));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filterBar.setOpaque(false);

        txSearchField = new JTextField(16);
        txLimitBox = new JComboBox<>(new String[]{"First 20", "First 50", "See All"});
        JButton searchBtn = styleButton("Search / Apply", Theme.SECONDARY_BLUE, Color.WHITE);
        JButton receiptBtn = styleButton("Export Selected Receipt (.txt)", Theme.PRIMARY_NAVY, Color.WHITE);

        filterBar.add(new JLabel("Search:"));
        filterBar.add(txSearchField);
        filterBar.add(new JLabel("Show:"));
        filterBar.add(txLimitBox);
        filterBar.add(searchBtn);

        String[] cols = {"Ref ID", "Date", "Type", "Category", "Academic Year", "Amount (PHP)", "Notes"};
        txTableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable txTable = new JTable(txTableModel);
        txTable.setRowHeight(24);

        searchBtn.addActionListener(e -> refreshTransactionTable());
        txLimitBox.addActionListener(e -> refreshTransactionTable());
        txSearchField.addActionListener(e -> refreshTransactionTable());

        receiptBtn.addActionListener(e -> {
            int row = txTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Select a transaction row first to export a receipt.");
                return;
            }
            exportReceipt(row);
        });

        JPanel txBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        txBottom.setOpaque(false);
        txBottom.add(receiptBtn);

        txPanel.add(filterBar, BorderLayout.NORTH);
        txPanel.add(new JScrollPane(txTable), BorderLayout.CENTER);
        txPanel.add(txBottom, BorderLayout.SOUTH);

        split.setLeftComponent(withdrawCard);
        split.setRightComponent(txPanel);
        panel.add(split, BorderLayout.CENTER);

        refreshScholarBalances();
        refreshTransactionTable();

        return panel;
    }

    private void handleScholarWithdrawal() {
        String category = (String) categoryBox.getSelectedItem();
        String customText = customAmountField.getText().trim();
        String fixedText = fixedAmountBox.getSelectedItem() != null ? fixedAmountBox.getSelectedItem().toString().trim() : "";
        String notes = notesField.getText().trim();

        double amount = 0.0;
        try {
            if (!customText.isEmpty()) {
                amount = Double.parseDouble(customText);
            } else if (!fixedText.isEmpty()) {
                amount = Double.parseDouble(fixedText);
            } else {
                JOptionPane.showMessageDialog(this, "Enter a custom amount or select from the Fixed Amount Box.");
                return;
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric amount.");
            return;
        }

        if (amount <= 0) {
            JOptionPane.showMessageDialog(this, "Withdrawal amount must be greater than PHP 0.00.");
            return;
        }

        double available = 0.0;
        if ("Living Allowance".equals(category)) {
            available = currentUser.getLivingAllowance();
        } else if ("Book Allowance".equals(category)) {
            available = currentUser.getBookAllowance();
        } else if ("Tuition".equals(category)) {
            available = currentUser.getTuitionTotal();
        }

        if (amount > available) {
            JOptionPane.showMessageDialog(
                    this,
                    "Insufficient " + category + " balance. Available: PHP " + String.format("%,.2f", available),
                    "Withdrawal Denied",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        JPasswordField pinField = new JPasswordField(6);
        int pinOk = JOptionPane.showConfirmDialog(
                this,
                new Object[]{"Enter your 4-digit Transaction PIN to confirm withdrawal:", pinField},
                "Transaction PIN Verification",
                JOptionPane.OK_CANCEL_OPTION
        );
        if (pinOk != JOptionPane.OK_OPTION) return;

        String enteredPin = new String(pinField.getPassword());
        if (!currentUser.getTransactionPin().equals(enteredPin)) {
            store.logSecurity(currentUser.getUserId(), "Failed Transaction PIN attempt during withdrawal.");
            JOptionPane.showMessageDialog(this, "Incorrect 4-digit Transaction PIN.", "PIN Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (currentUser.isFaceEnrolled()) {
            BiometricCaptureDialog bioDialog = new BiometricCaptureDialog(
                    this, currentUser.getUserId(), false, currentUser.getFaceTemplatePath()
            );
            bioDialog.setVisible(true);
            if (!bioDialog.isSucceeded()) {
                store.logSecurity(currentUser.getUserId(), "Blocked withdrawal: Facial biometric verification failed.");
                store.saveToDisk();
                return;
            }
        }

        if ("Living Allowance".equals(category)) {
            currentUser.setLivingAllowance(currentUser.getLivingAllowance() - amount);
        } else if ("Book Allowance".equals(category)) {
            currentUser.setBookAllowance(currentUser.getBookAllowance() - amount);
        } else if ("Tuition".equals(category)) {
            double remaining = amount;
            double miscDeduct = Math.min(currentUser.getTuitionMiscFee(), remaining);
            currentUser.setTuitionMiscFee(currentUser.getTuitionMiscFee() - miscDeduct);
            remaining -= miscDeduct;
            if (remaining > 0) {
                currentUser.setTuitionCoreFee(Math.max(0.0, currentUser.getTuitionCoreFee() - remaining));
            }
        }

        String refId = "TXN-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String finalNotes = notes.isEmpty() ? "Offline scholar withdrawal" : notes;

        Transaction tx = new Transaction(
                refId, currentUser.getUserId(), "WITHDRAWAL", category,
                "AY 2026-2027", dateStr, amount, finalNotes
        );
        store.getTransactions().add(0, tx);
        store.logSecurity(currentUser.getUserId(), "Withdrew PHP " + String.format("%,.2f", amount) + " (" + category + ") [" + refId + "]");
        store.saveToDisk();

        customAmountField.setText("");
        fixedAmountBox.setSelectedIndex(0);
        notesField.setText("");

        refreshScholarBalances();
        refreshTransactionTable();
        JOptionPane.showMessageDialog(this, "Withdrawal successful! Reference ID: " + refId);
    }

    private void exportReceipt(int row) {
        String refId = txTableModel.getValueAt(row, 0).toString();
        String date = txTableModel.getValueAt(row, 1).toString();
        String type = txTableModel.getValueAt(row, 2).toString();
        String category = txTableModel.getValueAt(row, 3).toString();
        String ay = txTableModel.getValueAt(row, 4).toString();
        String amount = txTableModel.getValueAt(row, 5).toString();
        String notes = txTableModel.getValueAt(row, 6).toString();

        String receiptContent =
                "========================================\n" +
                "        SECUREBANK OFFLINE RECEIPT\n" +
                "========================================\n" +
                "Reference ID : " + refId + "\n" +
                "Date         : " + date + "\n" +
                "Scholar      : " + currentUser.getFullName() + " (" + currentUser.getUserId() + ")\n" +
                "Type         : " + type + "\n" +
                "Category     : " + category + "\n" +
                "Academic Yr  : " + ay + "\n" +
                "Amount (PHP) : " + amount + "\n" +
                "Notes        : " + notes + "\n" +
                "========================================\n";

        try {
            File dir = new File("receipts");
            if (!dir.exists()) dir.mkdirs();
            File outFile = new File(dir, refId + "_receipt.txt");
            Files.write(outFile.toPath(), receiptContent.getBytes());
            JOptionPane.showMessageDialog(this, "Receipt saved to:\n" + outFile.getAbsolutePath());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to export receipt: " + ex.getMessage());
        }
    }

    private void refreshScholarBalances() {
        if (totalBalanceLbl == null) return;
        totalBalanceLbl.setText("PHP " + String.format("%,.2f", currentUser.getTotalBalance()));
        livingAllowanceLbl.setText("PHP " + String.format("%,.2f", currentUser.getLivingAllowance()));
        bookAllowanceLbl.setText("PHP " + String.format("%,.2f", currentUser.getBookAllowance()));
        tuitionTotalLbl.setText("PHP " + String.format("%,.2f", currentUser.getTuitionTotal()));
        if (tuitionBreakdownLbl != null) {
            tuitionBreakdownLbl.setText(
                    "Core: " + String.format("%,.2f", currentUser.getTuitionCoreFee())
                            + " | Misc: " + String.format("%,.2f", currentUser.getTuitionMiscFee())
            );
        }
    }

    private void refreshTransactionTable() {
        if (txTableModel == null) return;
        txTableModel.setRowCount(0);

        String query = (txSearchField != null) ? txSearchField.getText().trim().toLowerCase() : "";
        String selectedLimit = (txLimitBox != null && txLimitBox.getSelectedItem() != null)
                ? txLimitBox.getSelectedItem().toString()
                : "First 20";

        int maxRows = Integer.MAX_VALUE;
        if ("First 20".equals(selectedLimit)) {
            maxRows = 20;
        } else if ("First 50".equals(selectedLimit)) {
            maxRows = 50;
        }

        int added = 0;
        for (Transaction t : store.getTransactions()) {
            if (!t.getUserId().equals(currentUser.getUserId())) continue;

            String combined = (t.getReferenceId() + " " + t.getType() + " " + t.getCategory() + " "
                    + t.getAcademicYear() + " " + t.getDisbursementDate() + " " + t.getNotes()).toLowerCase();

            if (query.isEmpty() || combined.contains(query)) {
                txTableModel.addRow(new Object[]{
                        t.getReferenceId(), t.getDisbursementDate(), t.getType(),
                        t.getCategory(), t.getAcademicYear(),
                        String.format("%,.2f", t.getAmount()), t.getNotes()
                });
                added++;
                if (added >= maxRows) break;
            }
        }
    }

    // SCHOLARSHIP DOCUMENT VAULT (Upload, See Document, Remove Document)
    private JPanel buildDocumentVaultPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        panel.setBackground(Theme.BG_LIGHT);

        try {
            if (currentUser.getUploadedDocuments() == null) {
                return panel;
            }

            JPanel uploadBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
            uploadBar.setBackground(Color.WHITE);
            uploadBar.setBorder(BorderFactory.createTitledBorder("Upload Compliance Document (Offline Vault)"));

            JComboBox<String> docTypeBox = new JComboBox<>(new String[]{
                    "Certificate of Registration (COR)",
                    "Semestral Grades / Report Card",
                    "LandBank Payroll Form",
                    "Other Compliance Document"
            });
            JButton uploadBtn = styleButton("Choose File & Upload", Theme.SECONDARY_BLUE, Color.WHITE);

            uploadBar.add(new JLabel("Document Type:"));
            uploadBar.add(docTypeBox);
            uploadBar.add(uploadBtn);

            panel.add(uploadBar, BorderLayout.NORTH);

            String[] cols = {"Document Entry", "File Path", "Size (KB)"};
            DefaultTableModel vaultModel = new DefaultTableModel(cols, 0) {
                public boolean isCellEditable(int r, int c) { return false; }
            };

            File vaultDir = new File("vault_storage" + File.separator + currentUser.getUserId());
            if (!vaultDir.exists()) {
                vaultDir.mkdirs();
            }

            Runnable reloadVault = () -> {
                vaultModel.setRowCount(0);
                for (String entry : currentUser.getUploadedDocuments()) {
                    String fileName = entry.contains("] ") ? entry.substring(entry.indexOf("] ") + 2) : entry;
                    File f = new File(vaultDir, fileName);
                    String sizeKb = f.exists() ? String.format("%.1f KB", f.length() / 1024.0) : "Saved";
                    vaultModel.addRow(new Object[]{entry, f.getAbsolutePath(), sizeKb});
                }
            };
            reloadVault.run();

            JTable vaultTable = new JTable(vaultModel);
            vaultTable.setRowHeight(25);
            JScrollPane scrollPane = new JScrollPane(vaultTable);
            scrollPane.setBorder(BorderFactory.createTitledBorder("My Uploaded Scholarship Documents"));
            panel.add(scrollPane, BorderLayout.CENTER);

            JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
            bottomBar.setBackground(Theme.BG_LIGHT);

            JButton seeDocBtn = styleButton("See Document", Theme.SUCCESS_GREEN, Color.WHITE);
            JButton removeDocBtn = styleButton("Remove Document", Theme.DANGER_RED, Color.WHITE);

            uploadBtn.addActionListener(e -> {
                JFileChooser chooser = new JFileChooser();
                chooser.setDialogTitle("Select Scholarship Document to Upload");
                int result = chooser.showOpenDialog(this);

                if (result == JFileChooser.APPROVE_OPTION) {
                    File selected = chooser.getSelectedFile();
                    String docType = (String) docTypeBox.getSelectedItem();

                    try {
                        if (!vaultDir.exists()) vaultDir.mkdirs();
                        File dest = new File(vaultDir, selected.getName());
                        Files.copy(selected.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);

                        String recordEntry = "[" + docType + "] " + selected.getName();
                        if (!currentUser.getUploadedDocuments().contains(recordEntry)) {
                            currentUser.addDocument(recordEntry);
                        }

                        store.saveToDisk();
                        store.logSecurity(currentUser.getUserId(), "Uploaded " + recordEntry + " to local vault.");
                        reloadVault.run();
                        JOptionPane.showMessageDialog(this, "Document uploaded successfully to offline vault!");
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Failed to upload file: " + ex.getMessage(), "Upload Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            });

            seeDocBtn.addActionListener(e -> {
                int row = vaultTable.getSelectedRow();
                if (row == -1) {
                    JOptionPane.showMessageDialog(this, "Select a document first to see it.");
                    return;
                }
                String entry = vaultModel.getValueAt(row, 0).toString();
                File fileToSee = new File(vaultModel.getValueAt(row, 1).toString());
                if (!fileToSee.exists()) {
                    JOptionPane.showMessageDialog(this, "Document file not found on disk.");
                    return;
                }

                String lower = fileToSee.getName().toLowerCase();
                String previewText;
                if (lower.endsWith(".txt") || lower.endsWith(".csv") || lower.endsWith(".log") || lower.endsWith(".md")) {
                    try {
                        List<String> lines = Files.readAllLines(fileToSee.toPath());
                        previewText = String.join("\n", lines);
                    } catch (Exception ex) {
                        previewText = "(Unable to read text preview: " + ex.getMessage() + ")";
                    }
                } else {
                    previewText = "Document     : " + entry + "\n"
                            + "File Name    : " + fileToSee.getName() + "\n"
                            + "File Path    : " + fileToSee.getAbsolutePath() + "\n"
                            + "File Size    : " + String.format("%.2f KB", fileToSee.length() / 1024.0) + "\n\n"
                            + "Click 'Open External Viewer' below to view this file in your default app.";
                }

                JTextArea viewerArea = new JTextArea(previewText, 16, 52);
                viewerArea.setEditable(false);
                viewerArea.setFont(new Font("Consolas", Font.PLAIN, 12));
                JScrollPane viewerScroll = new JScrollPane(viewerArea);

                Object[] options = {"Open External Viewer", "Close"};
                int choice = JOptionPane.showOptionDialog(
                        this,
                        viewerScroll,
                        "See Document — " + entry,
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.PLAIN_MESSAGE,
                        null,
                        options,
                        options[1]
                );

                if (choice == 0) {
                    openFileInDesktop(fileToSee);
                }
            });

            removeDocBtn.addActionListener(e -> {
                int row = vaultTable.getSelectedRow();
                if (row == -1) {
                    JOptionPane.showMessageDialog(this, "Select a document to remove.");
                    return;
                }
                String entry = vaultModel.getValueAt(row, 0).toString();
                File fileToRemove = new File(vaultModel.getValueAt(row, 1).toString());

                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Remove document:\n" + entry + "?",
                        "Confirm Remove Document",
                        JOptionPane.YES_NO_OPTION
                );
                if (confirm == JOptionPane.YES_OPTION) {
                    if (fileToRemove.exists()) {
                        fileToRemove.delete();
                    }
                    currentUser.getUploadedDocuments().remove(entry);
                    store.saveToDisk();
                    store.logSecurity(currentUser.getUserId(), "Removed document from vault: " + entry);
                    reloadVault.run();
                    JOptionPane.showMessageDialog(this, "Document removed from vault.");
                }
            });

            bottomBar.add(seeDocBtn);
            bottomBar.add(removeDocBtn);
            panel.add(bottomBar, BorderLayout.SOUTH);

        } catch (Exception ex) {
            panel.add(new JLabel("Vault error: " + ex.getMessage()), BorderLayout.CENTER);
        }

        return panel;
    }

    // SECURITY SETTINGS: Change 4-Digit Transaction PIN
    private JPanel buildSecuritySettingsPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        panel.setBackground(Theme.BG_LIGHT);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("4-Digit Transaction PIN Settings"),
                new EmptyBorder(16, 20, 16, 20)
        ));

        JPasswordField currentPinField = new JPasswordField(10);
        currentPinField.setMaximumSize(new Dimension(240, 32));

        JPasswordField newPinField = new JPasswordField(10);
        newPinField.setMaximumSize(new Dimension(240, 32));

        JButton updatePinBtn = styleButton("Update Transaction PIN", Theme.PRIMARY_NAVY, Color.WHITE);
        updatePinBtn.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(createFieldLabel("Current 4-Digit PIN:"));
        card.add(Box.createVerticalStrut(4));
        card.add(currentPinField);
        card.add(Box.createVerticalStrut(12));

        card.add(createFieldLabel("New 4-Digit PIN:"));
        card.add(Box.createVerticalStrut(4));
        card.add(newPinField);
        card.add(Box.createVerticalStrut(16));
        card.add(updatePinBtn);

        updatePinBtn.addActionListener(e -> {
            String curPin = new String(currentPinField.getPassword()).trim();
            String nextPin = new String(newPinField.getPassword()).trim();

            if (!currentUser.getTransactionPin().equals(curPin)) {
                JOptionPane.showMessageDialog(this, "Current PIN is incorrect.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (!nextPin.matches("\\d{4}")) {
                JOptionPane.showMessageDialog(this, "New PIN must be exactly 4 digits (0-9).", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            currentUser.setTransactionPin(nextPin);
            store.logSecurity(currentUser.getUserId(), "Updated 4-digit Transaction PIN.");
            store.saveToDisk();
            currentPinField.setText("");
            newPinField.setText("");
            JOptionPane.showMessageDialog(this, "Transaction PIN updated successfully!");
        });

        panel.add(card, BorderLayout.NORTH);
        return panel;
    }

    // FINANCE OFFICER: Disburse Stipends (Add only, no deduction)
    private JPanel buildFinanceDisbursementPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        panel.setBackground(Theme.BG_LIGHT);

        JPanel form = new JPanel(new GridLayout(2, 5, 10, 8));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Disburse Stipend / Allowance to Scholar"),
                new EmptyBorder(10, 12, 10, 12)
        ));

        List<String> scholarIds = new ArrayList<>();
        for (User u : store.getUsers().values()) {
            if (u.getRole() == User.Role.SCHOLAR) {
                scholarIds.add(u.getUserId() + " - " + u.getFullName());
            }
        }

        JComboBox<String> scholarBox = new JComboBox<>(scholarIds.toArray(new String[0]));
        JComboBox<String> typeBox = new JComboBox<>(new String[]{
                "Living Allowance",
                "Book Allowance",
                "Tuition (Core)",
                "Tuition (Misc)"
        });
        JTextField amountField = new JTextField();
        JTextField dateField = new JTextField(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        JTextField ayField = new JTextField("AY 2026-2027");
        JTextField remarksField = new JTextField("Stipend release");
        JButton disburseBtn = styleButton("Release Stipend", Theme.PRIMARY_NAVY, Color.WHITE);

        form.add(new JLabel("Scholar:"));
        form.add(new JLabel("Allowance Type:"));
        form.add(new JLabel("Minimum Amount (PHP:8000.00):"));
        form.add(new JLabel("Date:"));
        form.add(new JLabel("Academic Year:"));

        form.add(scholarBox);
        form.add(typeBox);
        form.add(amountField);
        form.add(dateField);
        form.add(ayField);

        JPanel subBar = new JPanel(new BorderLayout(10, 0));
        subBar.setBackground(Color.WHITE);
        subBar.setBorder(new EmptyBorder(0, 12, 10, 12));
        subBar.add(new JLabel("Remarks: "), BorderLayout.WEST);
        subBar.add(remarksField, BorderLayout.CENTER);
        subBar.add(disburseBtn, BorderLayout.EAST);

        JPanel northWrap = new JPanel(new BorderLayout());
        northWrap.add(form, BorderLayout.CENTER);
        northWrap.add(subBar, BorderLayout.SOUTH);

        String[] cols = {"Ref ID", "Scholar ID", "Date", "Category", "Academic Year", "Amount (PHP)", "Remarks"};
        DefaultTableModel logModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Transaction t : store.getTransactions()) {
            if ("DISBURSEMENT".equals(t.getType())) {
                logModel.addRow(new Object[]{
                        t.getReferenceId(), t.getUserId(), t.getDisbursementDate(),
                        t.getCategory(), t.getAcademicYear(), String.format("%,.2f", t.getAmount()), t.getNotes()
                });
            }
        }

        disburseBtn.addActionListener(e -> {
            if (scholarBox.getSelectedItem() == null) return;
            String selectedScholar = scholarBox.getSelectedItem().toString();
            String uid = selectedScholar.split(" - ")[0].trim();
            User target = store.getUsers().get(uid);
            if (target == null) return;

            double amt;
            try {
                amt = Double.parseDouble(amountField.getText().trim());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "Enter a valid numeric amount (minimum PHP 8,000.00).",
                        "Invalid Amount",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }
            if (amt < 8000.00) {
                JOptionPane.showMessageDialog(
                        this,
                        "Minimum disbursement per release is PHP 8,000.00.",
                        "Minimum Amount Required",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            if (currentUser.isFaceEnrolled()) {
                BiometricCaptureDialog bioDialog = new BiometricCaptureDialog(
                        this, currentUser.getUserId(), false, currentUser.getFaceTemplatePath()
                );
                bioDialog.setVisible(true);
                if (!bioDialog.isSucceeded()) {
                    store.logSecurity(currentUser.getUserId(), "Blocked disbursement: Facial verification failed.");
                    store.saveToDisk();
                    return;
                }
            }

            String cat = typeBox.getSelectedItem().toString();
            if ("Living Allowance".equals(cat)) {
                target.setLivingAllowance(target.getLivingAllowance() + amt);
            } else if ("Book Allowance".equals(cat)) {
                target.setBookAllowance(target.getBookAllowance() + amt);
            } else if ("Tuition (Core)".equals(cat)) {
                target.setTuitionCoreFee(target.getTuitionCoreFee() + amt);
            } else if ("Tuition (Misc)".equals(cat)) {
                target.setTuitionMiscFee(target.getTuitionMiscFee() + amt);
            }

            String ref = "DISB-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            String dt = dateField.getText().trim();
            String ay = ayField.getText().trim();
            String rem = remarksField.getText().trim().isEmpty() ? "Disbursement" : remarksField.getText().trim();

            Transaction tx = new Transaction(ref, uid, "DISBURSEMENT", cat, ay, dt, amt, rem);
            store.getTransactions().add(0, tx);
            store.logSecurity(currentUser.getUserId(), "Disbursed PHP " + String.format("%,.2f", amt) + " (" + cat + ") to " + uid);
            store.saveToDisk();

            logModel.insertRow(0, new Object[]{ref, uid, dt, cat, ay, String.format("%,.2f", amt), rem});
            amountField.setText("");
            JOptionPane.showMessageDialog(this, "Stipend disbursed to " + uid + "!");
        });

        panel.add(northWrap, BorderLayout.NORTH);
        panel.add(new JScrollPane(new JTable(logModel)), BorderLayout.CENTER);
        return panel;
    }

    // FINANCE OFFICER: Scholar Directory with Search & Sort
    private JPanel buildScholarDirectoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        panel.setBackground(Theme.BG_LIGHT);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(Color.WHITE);
        JTextField searchField = new JTextField(18);
        JComboBox<String> sortBox = new JComboBox<>(new String[]{
                "Name (Asc)", "Name (Desc)", "ID (Asc)", "ID (Desc)"
        });
        JButton applyBtn = styleButton("Search / Sort", Theme.PRIMARY_NAVY, Color.WHITE);

        bar.add(new JLabel("Search:"));
        bar.add(searchField);
        bar.add(new JLabel("Sort By:"));
        bar.add(sortBox);
        bar.add(applyBtn);

        String[] cols = {"Scholar ID", "Full Name", "Status", "Living (PHP)", "Book (PHP)", "Tuition (PHP)", "Total Balance (PHP)"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };

        Runnable refreshDir = () -> {
            model.setRowCount(0);
            String q = searchField.getText().trim().toLowerCase();
            List<User> list = new ArrayList<>();
            for (User u : store.getUsers().values()) {
                if (u.getRole() == User.Role.SCHOLAR) {
                    if (q.isEmpty() || u.getUserId().toLowerCase().contains(q) || u.getFullName().toLowerCase().contains(q)) {
                        list.add(u);
                    }
                }
            }
            String s = sortBox.getSelectedItem().toString();
            if ("Name (Asc)".equals(s)) list.sort(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER));
            else if ("Name (Desc)".equals(s)) list.sort(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER).reversed());
            else if ("ID (Asc)".equals(s)) list.sort(Comparator.comparing(User::getUserId));
            else if ("ID (Desc)".equals(s)) list.sort(Comparator.comparing(User::getUserId).reversed());

            for (User u : list) {
                model.addRow(new Object[]{
                        u.getUserId(), u.getFullName(), u.isActive() ? "Active" : "Inactive",
                        String.format("%,.2f", u.getLivingAllowance()),
                        String.format("%,.2f", u.getBookAllowance()),
                        String.format("%,.2f", u.getTuitionTotal()),
                        String.format("%,.2f", u.getTotalBalance())
                });
            }
        };
        refreshDir.run();
        applyBtn.addActionListener(e -> refreshDir.run());

        panel.add(bar, BorderLayout.NORTH);
        panel.add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        return panel;
    }

    // SCHOLARSHIP COORDINATOR (SFAU): Timestamped Monitoring Log (No Security Flag)
    private JPanel buildCoordinatorPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        panel.setBackground(Theme.BG_LIGHT);

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createEtchedBorder());

        JTextField filterField = new JTextField(22);
        JButton filterBtn = styleButton("Filter / Refresh", Theme.SECONDARY_BLUE, Color.WHITE);
        JButton clearFilterBtn = styleButton("Show All Logs", Theme.PRIMARY_NAVY, Color.WHITE);

        topBar.add(new JLabel("Search Monitoring Log:"));
        topBar.add(filterField);
        topBar.add(filterBtn);
        topBar.add(clearFilterBtn);

        panel.add(topBar, BorderLayout.NORTH);

        JTextArea monitoringArea = new JTextArea();
        monitoringArea.setEditable(false);
        monitoringArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        monitoringArea.setBackground(Color.WHITE);
        monitoringArea.setForeground(Theme.TEXT_DARK);

        Runnable reloadMonitoring = () -> {
            monitoringArea.setText("");
            String query = filterField.getText().trim().toLowerCase();

            for (User u : store.getUsers().values()) {
                if (u.getRole() == User.Role.SCHOLAR) {
                    String status = u.isActive() ? "Active" : "Inactive";
                    int docCount = (u.getUploadedDocuments() != null) ? u.getUploadedDocuments().size() : 0;
                    String scholarLine = "[SCHOLAR MONITOR] [" + u.getUserId() + "] " + u.getFullName()
                            + " | Status: " + status
                            + " | Balance: PHP " + String.format("%,.2f", u.getTotalBalance())
                            + " | Vault Docs: " + docCount;

                    if (query.isEmpty() || scholarLine.toLowerCase().contains(query)) {
                        monitoringArea.append(scholarLine + "\n");
                    }
                }
            }

            monitoringArea.append("--------------------------------------------------------------------------------\n");

            for (String log : store.getSecurityLogs()) {
                String lowerLog = log.toLowerCase();
                if (lowerLog.contains("flagged") || lowerLog.contains("cleared flag")) {
                    continue;
                }
                if (query.isEmpty() || lowerLog.contains(query)) {
                    monitoringArea.append(log + "\n");
                }
            }
            monitoringArea.setCaretPosition(0);
        };

        reloadMonitoring.run();
        filterBtn.addActionListener(e -> reloadMonitoring.run());
        filterField.addActionListener(e -> reloadMonitoring.run());
        clearFilterBtn.addActionListener(e -> {
            filterField.setText("");
            reloadMonitoring.run();
        });

        JScrollPane monitorScroll = new JScrollPane(monitoringArea);
        monitorScroll.setBorder(BorderFactory.createTitledBorder("SFAU Scholar Monitoring Log"));
        panel.add(monitorScroll, BorderLayout.CENTER);

        return panel;
    }

    // SYSTEM ADMIN: Create & Delete Accounts + Biometrics Enrollment
    private JPanel buildAdminPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        panel.setBackground(Theme.BG_LIGHT);

        JPanel createCard = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        createCard.setBackground(Color.WHITE);
        createCard.setBorder(BorderFactory.createTitledBorder("Add New Scholar Account"));

        JTextField idField = new JTextField(10);
        JTextField nameField = new JTextField(16);
        JPasswordField passField = new JPasswordField(10);
        JComboBox<String> statusBox = new JComboBox<>(new String[]{"Active", "Inactive"});
        JButton addBtn = styleButton("Add Scholar", Theme.PRIMARY_NAVY, Color.WHITE);

        createCard.add(new JLabel("Scholar ID:"));
        createCard.add(idField);
        createCard.add(new JLabel("Full Name:"));
        createCard.add(nameField);
        createCard.add(new JLabel("Password:"));
        createCard.add(passField);
        createCard.add(new JLabel("Status:"));
        createCard.add(statusBox);
        createCard.add(addBtn);

        String[] cols = {"User ID", "Full Name", "Role", "Status", "Total Balance (PHP)"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return c == 3;
            }
        };

        Runnable reloadUsers = () -> {
            model.setRowCount(0);
            for (User u : store.getUsers().values()) {
                model.addRow(new Object[]{
                        u.getUserId(),
                        u.getFullName(),
                        u.getRole().getDisplayName(),
                        u.isActive() ? "Active" : "Inactive",
                        String.format("%,.2f", u.getTotalBalance())
                });
            }
        };
        reloadUsers.run();

        addBtn.addActionListener(e -> {
            String uid = idField.getText().trim();
            String fullName = nameField.getText().trim();
            String pwd = new String(passField.getPassword()).trim();
            boolean isActive = "Active".equals(statusBox.getSelectedItem());

            if (uid.isEmpty() || fullName.isEmpty() || pwd.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Complete Scholar ID, Full Name, and Password.");
                return;
            }
            if (store.getUsers().containsKey(uid)) {
                JOptionPane.showMessageDialog(this, "User ID already exists.");
                return;
            }

            User created = new User(uid, pwd, fullName, User.Role.SCHOLAR, isActive);
            store.getUsers().put(uid, created);
            store.logSecurity(currentUser.getUserId(),
                    "Added scholar " + uid + " (" + fullName + ") with status: " + (isActive ? "Active" : "Inactive"));
            store.saveToDisk();

            idField.setText("");
            nameField.setText("");
            passField.setText("");
            reloadUsers.run();
            JOptionPane.showMessageDialog(this, "Scholar account created with PHP 0.00 starting balance!");
        });

        JTable userTable = new JTable(model);
        userTable.setRowHeight(26);

        JComboBox<String> statusEditorCombo = new JComboBox<>(new String[]{"Active", "Inactive"});
        userTable.getColumnModel().getColumn(3).setCellEditor(new DefaultCellEditor(statusEditorCombo));

        model.addTableModelListener(e -> {
            if (e.getType() == javax.swing.event.TableModelEvent.UPDATE && e.getColumn() == 3) {
                int row = e.getFirstRow();
                if (row < 0 || row >= model.getRowCount()) return;

                String uid = model.getValueAt(row, 0).toString();
                Object val = model.getValueAt(row, 3);
                if (val == null) return;

                String newStatusStr = val.toString();
                boolean newActive = "Active".equalsIgnoreCase(newStatusStr);

                User target = store.getUsers().get(uid);
                if (target != null && target.isActive() != newActive) {
                    if (uid.equals(currentUser.getUserId()) && !newActive) {
                        JOptionPane.showMessageDialog(this, "You cannot set your own active admin account to Inactive.");
                        reloadUsers.run();
                        return;
                    }
                    target.setActive(newActive);
                    store.logSecurity(currentUser.getUserId(),
                            "Updated status of " + uid + " (" + target.getFullName() + ") to " + (newActive ? "Active" : "Inactive"));
                    store.saveToDisk();
                }
            }
        });

        JButton enrollFaceBtn = styleButton("Enroll Face Biometrics", Theme.PRIMARY_NAVY, Color.WHITE);
        enrollFaceBtn.addActionListener(e -> {
            int row = userTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Select an account row first.");
                return;
            }
            String uid = model.getValueAt(row, 0).toString();
            BiometricCaptureDialog dialog = new BiometricCaptureDialog(this, uid, true, null);
            dialog.setVisible(true);
            if (dialog.isSucceeded()) {
                User target = store.getUsers().get(uid);
                if (target != null) {
                    target.setFaceEnrolled(true);
                    target.setFaceTemplatePath(dialog.getEnrolledPathResult());
                    store.logSecurity(currentUser.getUserId(), "Enrolled facial biometric profile for " + uid);
                    store.saveToDisk();
                }
            }
        });

        JButton toggleStatusBtn = styleButton("Toggle Active / Inactive", Theme.SECONDARY_BLUE, Color.WHITE);
        toggleStatusBtn.addActionListener(e -> {
            int row = userTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Select an account row first.");
                return;
            }
            String uid = model.getValueAt(row, 0).toString();
            User target = store.getUsers().get(uid);
            if (target == null) return;

            boolean nextActive = !target.isActive();
            if (uid.equals(currentUser.getUserId()) && !nextActive) {
                JOptionPane.showMessageDialog(this, "You cannot set your own active admin account to Inactive.");
                return;
            }

            target.setActive(nextActive);
            store.logSecurity(currentUser.getUserId(),
                    "Updated status of " + uid + " (" + target.getFullName() + ") to " + (nextActive ? "Active" : "Inactive"));
            store.saveToDisk();
            reloadUsers.run();
        });

        JButton deleteBtn = styleButton("Delete Selected Account", Theme.DANGER_RED, Color.WHITE);
        deleteBtn.addActionListener(e -> {
            int row = userTable.getSelectedRow();
            if (row == -1) return;
            String uid = model.getValueAt(row, 0).toString();
            if (uid.equals(currentUser.getUserId())) {
                JOptionPane.showMessageDialog(this, "You cannot delete your own active admin account.");
                return;
            }
            int ok = JOptionPane.showConfirmDialog(this, "Delete account " + uid + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                store.getUsers().remove(uid);
                store.logSecurity(currentUser.getUserId(), "Deleted account " + uid);
                store.saveToDisk();
                reloadUsers.run();
            }
        });

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bottom.setOpaque(false);
        bottom.add(enrollFaceBtn);
        bottom.add(toggleStatusBtn);
        bottom.add(deleteBtn);

        panel.add(createCard, BorderLayout.NORTH);
        panel.add(new JScrollPane(userTable), BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    // SYSTEM ADMIN: System Audit Log
    private JPanel buildAuditLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        panel.setBackground(Theme.BG_LIGHT);

        JTextArea logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        for (String line : store.getSecurityLogs()) {
            logArea.append(line + "\n");
        }
        logArea.setCaretPosition(0);

        JScrollPane sp = new JScrollPane(logArea);
        sp.setBorder(BorderFactory.createTitledBorder("System Audit Log (Admin Only)"));
        panel.add(sp, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createStatCard(String title, JLabel valueLbl, JLabel subLbl) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 226, 235)),
                new EmptyBorder(12, 14, 12, 14)
        ));

        JLabel tLbl = new JLabel(title);
        tLbl.setFont(Theme.FONT_BODY);
        tLbl.setForeground(Theme.TEXT_MUTED);

        valueLbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        valueLbl.setForeground(Theme.PRIMARY_NAVY);

        card.add(tLbl);
        card.add(Box.createVerticalStrut(4));
        card.add(valueLbl);

        if (subLbl != null) {
            subLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            subLbl.setForeground(Theme.SECONDARY_BLUE);
            card.add(Box.createVerticalStrut(3));
            card.add(subLbl);
        }
        return card;
    }

    private JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(Theme.FONT_BOLD);
        lbl.setForeground(Theme.TEXT_DARK);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private JButton styleButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setBackground(new Color(226, 234, 245));
        btn.setForeground(Theme.PRIMARY_NAVY);
        btn.setFont(Theme.FONT_BOLD);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PRIMARY_NAVY, 1),
                new EmptyBorder(5, 10, 5, 10)
        ));
        return btn;
    }

    private JPanel createSeeScholarUploadedDocumentPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel topControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        topControls.setBackground(new Color(255, 255, 255, 235));
        topControls.setBorder(BorderFactory.createTitledBorder("See Scholar Uploaded Document (Vault Storage)"));

        JComboBox<String> scholarSelector = new JComboBox<>();
        scholarSelector.setFont(Theme.FONT_BODY);

        for (User u : DataStore.getInstance().getUsers().values()) {
            if (u.getRole() == User.Role.SCHOLAR) {
                scholarSelector.addItem(u.getUserId() + " - " + u.getFullName());
            }
        }

        JButton refreshBtn = new JButton("Refresh Documents");
        refreshBtn.setFont(Theme.FONT_BOLD);

        topControls.add(new JLabel("Select Scholar:"));
        topControls.add(scholarSelector);
        topControls.add(refreshBtn);

        DefaultListModel<File> docListModel = new DefaultListModel<>();
        JList<File> docList = new JList<>(docListModel);
        docList.setFont(Theme.FONT_BODY);
        docList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        Runnable loadScholarDocs = () -> {
            docListModel.clear();
            String selectedEntry = (String) scholarSelector.getSelectedItem();
            if (selectedEntry == null || selectedEntry.isBlank()) {
                return;
            }
            String scholarId = selectedEntry.split(" - ")[0].trim();
            for (File f : findDocumentsForScholar(scholarId)) {
                docListModel.addElement(f);
            }
        };

        scholarSelector.addActionListener(e -> loadScholarDocs.run());
        refreshBtn.addActionListener(e -> loadScholarDocs.run());
        loadScholarDocs.run();

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        bottomBar.setOpaque(false);

        JButton openDocBtn = new JButton("Open Selected Document");
        openDocBtn.setFont(Theme.FONT_BOLD);
        openDocBtn.setBackground(Theme.PRIMARY_NAVY);
        openDocBtn.setForeground(Color.BLACK);
        openDocBtn.setFocusPainted(false);

        openDocBtn.addActionListener(e -> {
            File chosen = docList.getSelectedValue();
            if (chosen == null) {
                JOptionPane.showMessageDialog(
                        this,
                        "Walang napiling dokumento o walang naka-upload na file ang scholar na ito.",
                        "No Document Selected",
                        JOptionPane.INFORMATION_MESSAGE
                );
                return;
            }
            openFileInDesktop(chosen);
        });

        bottomBar.add(openDocBtn);

        JScrollPane listScroll = new JScrollPane(docList);
        listScroll.setOpaque(false);
        listScroll.getViewport().setBackground(new Color(255, 255, 255, 230));

        panel.add(topControls, BorderLayout.NORTH);
        panel.add(listScroll, BorderLayout.CENTER);
        panel.add(bottomBar, BorderLayout.SOUTH);
        return panel;
    }

    private List<File> findDocumentsForScholar(String scholarId) {
        List<File> found = new ArrayList<>();
        File vaultRoot = new File("vault_storage");
        if (!vaultRoot.exists() || !vaultRoot.isDirectory()) {
            return found;
        }

        File scholarFolder = new File(vaultRoot, scholarId);
        if (scholarFolder.exists() && scholarFolder.isDirectory()) {
            File[] subFiles = scholarFolder.listFiles(File::isFile);
            if (subFiles != null) {
                found.addAll(Arrays.asList(subFiles));
            }
        }

        File[] rootFiles = vaultRoot.listFiles(File::isFile);
        if (rootFiles != null) {
            for (File f : rootFiles) {
                if (f.getName().contains(scholarId) && !found.contains(f)) {
                    found.add(f);
                }
            }
        }
        return found;
    }

    private void openFileInDesktop(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(file);
            } else {
                JOptionPane.showMessageDialog(this, "File path:\n" + file.getAbsolutePath());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Hindi mabuksan ang file: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
