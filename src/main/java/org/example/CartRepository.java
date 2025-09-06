package org.example;

public interface CartRepository {
    Cart getCartByUser(User user);
    void save(Cart cart);
}