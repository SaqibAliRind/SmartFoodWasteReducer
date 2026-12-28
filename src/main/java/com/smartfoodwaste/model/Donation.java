package com.smartfoodwaste.model;

public class Donation {

    private String donationId;
    private String foodName;
    private String donorName;
    private String donorContact;
    private int quantity;
    private String donationDate;
    private String status;
    
    public Donation(String donationId, String foodName,
                String donorName, String donorContact,
                int quantity, String donationDate,
                String status) {

    this.donationId = donationId;
    this.foodName = foodName;
    this.donorName = donorName;
    this.donorContact = donorContact;
    this.quantity = quantity;
    this.donationDate = donationDate;
    this.status = status;
}

    public String getDonationId() {
    return donationId;
}

public String getFoodName() {
    return foodName;
}

public String getDonorName() {
    return donorName;
}

public String getDonorContact() {
    return donorContact;
}

public int getQuantity() {
    return quantity;
}

public String getDonationDate() {
    return donationDate;
}

public String getStatus() {
    return status;
}
    
    
    
}