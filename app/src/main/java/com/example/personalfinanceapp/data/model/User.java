package com.example.personalfinanceapp.data.model;

/**
 * Representa un usuario registrado en la base de datos local SQLite.
 */
public class User {
    private long id;
    private String name;
    private String email;
    private String passwordHash;
    private String baseCurrency;

    public User() {
    }

    public User(long id, String name, String email, String passwordHash, String baseCurrency) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.baseCurrency = baseCurrency;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getBaseCurrency() {
        return baseCurrency;
    }

    public void setBaseCurrency(String baseCurrency) {
        this.baseCurrency = baseCurrency;
    }
}
