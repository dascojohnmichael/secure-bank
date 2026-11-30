package com.securebank.model;

import java.io.Serializable;

public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;

    private String referenceId;
    private String userId;
    private String type;
    private String category;
    private String academicYear;
    private String disbursementDate;
    private double amount;
    private String notes;

    public Transaction(
            String referenceId,
            String userId,
            String type,
            String category,
            String academicYear,
            String disbursementDate,
            double amount,
            String notes
    ) {
        this.referenceId = referenceId;
        this.userId = userId;
        this.type = type;
        this.category = category;
        this.academicYear = academicYear;
        this.disbursementDate = disbursementDate;
        this.amount = amount;
        this.notes = notes;
    }

    public String getReferenceId() { return referenceId; }
    public String getUserId() { return userId; }
    public String getType() { return type; }
    public String getCategory() { return category; }
    public String getAcademicYear() { return academicYear; }
    public String getDisbursementDate() { return disbursementDate; }
    public double getAmount() { return amount; }
    public String getNotes() { return notes; }
}
