package com.smartfoodwaste.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Owner-scoped shopping list persisted in MongoDB ShoppingLists collection.
 */
public class ShoppingList {

    private String listId;
    private String ownerUsername;
    private List<ShoppingListItem> items;
    private Instant createdAt;
    private Instant updatedAt;

    public ShoppingList() {
        this.items = new ArrayList<>();
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public ShoppingList(String listId, String ownerUsername, List<ShoppingListItem> items,
                        Instant createdAt, Instant updatedAt) {
        this.listId = listId;
        this.ownerUsername = ownerUsername;
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.createdAt;
    }

    public String getListId() { return listId; }
    public void setListId(String listId) { this.listId = listId; }

    public String getOwnerUsername() { return ownerUsername; }
    public void setOwnerUsername(String ownerUsername) { this.ownerUsername = ownerUsername; }

    public List<ShoppingListItem> getItems() { return items; }
    public void setItems(List<ShoppingListItem> items) {
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
    }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
