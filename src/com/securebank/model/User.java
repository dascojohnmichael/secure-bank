package com.securebank.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Role {
        SCHOLAR("DOST Scholar"),
        FINANCE_OFFICER("Finance Officer"),
        SCHOLARSHIP_COORDINATOR("Scholarship Coordinator"),
        SYSTEM_ADMIN("System Administrator");

        private final String displayName;

        Role(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private String userId;
    private String password;
    private String fullName;
    private Role role;
    private boolean active;
    private String transactionPin;

    private double livingAllowance;
    private double bookAllowance;
    private double tuitionCoreFee;
    private double tuitionMiscFee;

    private List<String> uploadedDocuments;

    public User(String userId, String password, String fullName, Role role, boolean active) {
        this.userId = userId;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
        this.transactionPin = "1234";
        this.uploadedDocuments = new ArrayList<>();

        // Bagong scholar = PHP 0.00 starting funds
        this.livingAllowance = 0.0;
        this.bookAllowance = 0.0;
        this.tuitionCoreFee = 0.0;
        this.tuitionMiscFee = 0.0;
    }

    public String getUserId() { return userId; }
    public String getPassword() { return password; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getTransactionPin() { return transactionPin; }
    public void setTransactionPin(String transactionPin) { this.transactionPin = transactionPin; }

    public double getLivingAllowance() { return livingAllowance; }
    public void setLivingAllowance(double livingAllowance) { this.livingAllowance = livingAllowance; }

    public double getBookAllowance() { return bookAllowance; }
    public void setBookAllowance(double bookAllowance) { this.bookAllowance = bookAllowance; }

    public double getTuitionCoreFee() { return tuitionCoreFee; }
    public void setTuitionCoreFee(double tuitionCoreFee) { this.tuitionCoreFee = tuitionCoreFee; }

    public double getTuitionMiscFee() { return tuitionMiscFee; }
    public void setTuitionMiscFee(double tuitionMiscFee) { this.tuitionMiscFee = tuitionMiscFee; }

    public double getTuitionTotal() {
        return tuitionCoreFee + tuitionMiscFee;
    }

    public double getTotalBalance() {
        return livingAllowance + bookAllowance + getTuitionTotal();
    }

    public List<String> getUploadedDocuments() {
        if (uploadedDocuments == null) {
            uploadedDocuments = new ArrayList<>();
        }
        return uploadedDocuments;
    }

    public void addDocument(String docEntry) {
        getUploadedDocuments().add(docEntry);
    }
}