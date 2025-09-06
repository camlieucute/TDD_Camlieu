package org.example;

import java.util.ArrayList;
import java.util.List;

public class Cart {
    private Long id;
    private User user;
    private List<CartItem> items;

    public Cart(Long id, User user, List<CartItem> items) {
        this.id = id;
        this.user = user;
        this.items = items != null ? items : new ArrayList<>();
    }

    public User getUser() { return user; }
    public List<CartItem> getItems() { return items; }

    public void addItem(CartItem item) {
        this.items.add(item);
    }

    public void clear() {
        this.items.clear();
    }
}

