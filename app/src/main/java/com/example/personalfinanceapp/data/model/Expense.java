package com.example.personalfinanceapp.data.model;

/**
 * Representa un gasto individual (puntual o aplicado desde un gasto recurrente).
 */
public class Expense {
    private long id;
    private long userId;
    private String title;
    private double amountOriginal;
    private String currencyCode;
    private double amountConverted;
    private String category;
    private String description;
    private String imageUri;
    private long dateTimestamp;
    private boolean recurring;

    public Expense() {
    }

    public Expense(long id, long userId, String title, double amountOriginal, String currencyCode,
                   double amountConverted, String category, String description, String imageUri,
                   long dateTimestamp, boolean recurring) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.amountOriginal = amountOriginal;
        this.currencyCode = currencyCode;
        this.amountConverted = amountConverted;
        this.category = category;
        this.description = description;
        this.imageUri = imageUri;
        this.dateTimestamp = dateTimestamp;
        this.recurring = recurring;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getAmountOriginal() {
        return amountOriginal;
    }

    public void setAmountOriginal(double amountOriginal) {
        this.amountOriginal = amountOriginal;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public double getAmountConverted() {
        return amountConverted;
    }

    public void setAmountConverted(double amountConverted) {
        this.amountConverted = amountConverted;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUri() {
        return imageUri;
    }

    public void setImageUri(String imageUri) {
        this.imageUri = imageUri;
    }

    public long getDateTimestamp() {
        return dateTimestamp;
    }

    public void setDateTimestamp(long dateTimestamp) {
        this.dateTimestamp = dateTimestamp;
    }

    public boolean isRecurring() {
        return recurring;
    }

    public void setRecurring(boolean recurring) {
        this.recurring = recurring;
    }
}
