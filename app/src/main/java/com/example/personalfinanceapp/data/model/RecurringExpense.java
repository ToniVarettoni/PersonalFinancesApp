package com.example.personalfinanceapp.data.model;

/**
 * Representa una suscripción o gasto fijo mensual.
 */
public class RecurringExpense {
    private long id;
    private long userId;
    private String title;
    private double amountOriginal;
    private String currencyCode;
    private String category;
    private int billingDay;
    private boolean active;

    public RecurringExpense() {
    }

    public RecurringExpense(long id, long userId, String title, double amountOriginal,
                            String currencyCode, String category, int billingDay, boolean active) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.amountOriginal = amountOriginal;
        this.currencyCode = currencyCode;
        this.category = category;
        this.billingDay = billingDay;
        this.active = active;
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getBillingDay() {
        return billingDay;
    }

    public void setBillingDay(int billingDay) {
        this.billingDay = billingDay;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
