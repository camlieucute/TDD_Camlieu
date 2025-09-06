package org.example;

import javax.management.OperationsException;

public class CartService {
    private final CartRepository cartRepository;
    private final BookRepository bookRepository;

    public CartService(CartRepository cartRepository, BookRepository bookRepository) {
        this.cartRepository = cartRepository;
        this.bookRepository = bookRepository;
    }

    public void addToCart(User user, Long bookId, int quantity) throws OperationsException {
        if (quantity <= 0) throw new OperationsException("Số lượng phải lớn hơn 0");

        Book book = bookRepository.findById(bookId);
        if (book == null) throw new OperationsException("Không tìm thấy sản phẩm!");

        Cart cart = cartRepository.getCartByUser(user);

        CartItem existingItem = cart.getItems().stream()
                .filter(i -> i.getBook().getId().equals(bookId))
                .findFirst()
                .orElse(null);

        int finalQuantity = Math.min(quantity, book.getStockQuantity());
        if (existingItem != null) {
            int newQuantity = Math.min(existingItem.getQuantity() + quantity, book.getStockQuantity());
            existingItem.setQuantity(newQuantity);
        } else {
            cart.addItem(new CartItem(book, finalQuantity));
        }

        cartRepository.save(cart);
    }

    public void checkout(User user) throws OperationsException {
        Cart cart = cartRepository.getCartByUser(user);
        if (cart == null || cart.getItems().isEmpty()) {
            throw new OperationsException("Giỏ hàng trống!");
        }

        for (CartItem item : cart.getItems()) {
            Book book = item.getBook();
            book.reduceStock(item.getQuantity()); // sẽ ném IllegalArgumentException nếu không đủ
            bookRepository.save(book);
        }

        cart.clear();
        cartRepository.save(cart);
    }

    public void cancel(User user) {
        Cart cart = cartRepository.getCartByUser(user);
        if (cart != null) {
            cart.clear();
            cartRepository.save(cart);
        }
    }
}
