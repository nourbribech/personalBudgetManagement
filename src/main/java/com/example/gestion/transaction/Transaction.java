package com.example.gestion.transaction;

import com.example.gestion.budgetisation.Category;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Transaction {
    private String transactionId;
    private String accountId;
    private LocalDateTime date;
    private BigDecimal amount;
    private String description;
    private TransactionStatus status;
    private Category category;
    private ArrayList<String> tags;
    private String notes;
    private String toAccountId;
    private BigDecimal transferFees;
    private boolean isTransfer;

    // Fixed constructor
    public Transaction(String transactionId, String accountId, LocalDateTime date,
                       BigDecimal amount, String description, TransactionStatus status,
                       Category category, List<String> tags, String notes, boolean isTransfer,
                       String toAccountId, BigDecimal transferFees) {
        this.transactionId = transactionId;
        this.accountId = accountId;
        this.date = date;
        this.amount = amount;
        this.description = description;
        this.status = status;
        this.category = category;

        // Initialize tags properly
        if (tags != null) {
            this.tags = new ArrayList<>(tags);
        } else {
            this.tags = new ArrayList<>();
        }

        this.notes = notes;
        this.isTransfer = isTransfer;
        this.toAccountId = toAccountId;
        this.transferFees = transferFees != null ? transferFees : BigDecimal.ZERO;
    }

    // Alternative constructor without tags parameter
    public Transaction(String transactionId, String accountId, LocalDateTime date,
                       BigDecimal amount, String description, TransactionStatus status,
                       Category category, String notes, boolean isTransfer,
                       String toAccountId, BigDecimal transferFees) {
        this(transactionId, accountId, date, amount, description, status, category,
                new ArrayList<>(), notes, isTransfer, toAccountId, transferFees);
    }

    // Getters
    public String getTransactionId() {
        return transactionId;
    }

    public String getAccountId() {
        return accountId;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public Category getCategory() {
        return category;
    }

    public ArrayList<String> getTags() {
        return new ArrayList<>(tags); // Return defensive copy
    }

    public String getNotes() {
        return notes;
    }

    public BigDecimal getTransferFee() {
        return transferFees;
    }

    public boolean isTransfer() {
        return isTransfer;
    }

    public String getToAccountId() {
        return toAccountId;
    }

    public BigDecimal getTransferFees() {
        return transferFees;
    }

    public String getType() {
        if (isTransfer) return "Transfert";
        return amount.compareTo(BigDecimal.ZERO) < 0 ? "Dépense" : "Revenu";
    }

    /** Cancelled and failed transactions are ignored in totals and reports. */
    public boolean isEffective() {
        return status != TransactionStatus.CANCELLED && status != TransactionStatus.FAILED;
    }

    /** Real expense (negative amount, not an internal transfer). */
    public boolean isExpense() {
        return !isTransfer && amount != null && amount.signum() < 0;
    }

    /** Real income (positive amount, not an internal transfer). */
    public boolean isIncome() {
        return !isTransfer && amount != null && amount.signum() > 0;
    }

    // Setters
    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public void setTags(ArrayList<String> tags) {
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setTransfer(boolean transfer) {
        isTransfer = transfer;
    }

    public void setToAccountId(String toAccountId) {
        this.toAccountId = toAccountId;
    }

    public void setTransferFees(BigDecimal transferFees) {
        this.transferFees = transferFees;
    }

    // Helper method to add a tag
    public void addTag(String tag) {
        if (tag != null && !tag.trim().isEmpty()) {
            tags.add(tag.trim());
        }
    }

    // Helper method to remove a tag
    public void removeTag(String tag) {
        tags.remove(tag);
    }

    // Helper method to check if has tags
    public boolean hasTags() {
        return !tags.isEmpty();
    }

    // Get tags as comma-separated string
    public String getTagsAsString() {
        return String.join(", ", tags);
    }

    /** Parses a comma separated tag string. */
    public static List<String> parseTags(String value) {
        List<String> result = new ArrayList<>();
        if (value == null) return result;
        for (String tag : value.split(",")) {
            String t = tag.trim();
            if (!t.isEmpty()) result.add(t);
        }
        return result;
    }
}