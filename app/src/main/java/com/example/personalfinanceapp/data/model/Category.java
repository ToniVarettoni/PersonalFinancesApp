package com.example.personalfinanceapp.data.model;

/**
 * Representa una categoría de gasto personalizable por el usuario.
 */
public class Category {
    private long id;
    private long userId;
    private String name;
    private String colorHex;
    private String emoji;

    public Category() {
    }

    public Category(long id, long userId, String name, String colorHex, String emoji) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.colorHex = colorHex;
        this.emoji = emoji;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }

    public String getEmoji() {
        return emoji;
    }

    public void setEmoji(String emoji) {
        this.emoji = emoji;
    }
}
