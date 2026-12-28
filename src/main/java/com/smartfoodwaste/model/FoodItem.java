
package com.smartfoodwaste.model;

public class FoodItem {

    private String id;
    private String name;
    private String category;
    private int quantity;
    private String expiryDate;
    private String status;
    private String icon;

    public FoodItem(String id, String name, String category,
                    int quantity, String expiryDate, String status) {
        this(id, name, category, quantity, expiryDate, status, null);
    }

    public FoodItem(String id, String name, String category,
                    int quantity, String expiryDate, String status, String icon) {

        this.id = id;
        this.name = name;
        this.category = category;
        this.quantity = quantity;
        this.expiryDate = expiryDate;
        this.status = status;
        this.icon = icon;
    }
    
    
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(String expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    
}
