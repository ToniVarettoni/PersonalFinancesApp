package com.example.personalfinanceapp.data.model;

/**
 * Representa el presupuesto mensual asignado a un usuario.
 */
public class MonthlyBudget {
    private long id;
    private long userId;
    private String monthYear;
    private double totalAmount;

    public MonthlyBudget() {
    }

    public MonthlyBudget(long id, long userId, String monthYear, double totalAmount) {
        this.id = id;
        this.userId = userId;
        this.monthYear = monthYear;
        this.totalAmount = totalAmount;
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

    public String getMonthYear() {
        return monthYear;
    }

    public void setMonthYear(String monthYear) {
        this.monthYear = monthYear;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }
}
