package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.management.OperationsException;
import java.util.ArrayList;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

public class CartServiceTest {
    private CartRepository cartRepository;
    private BookRepository bookRepository;
    private CartService cartService;
    private User user;
    private Book book;

    @BeforeEach
    public void setUp() {
        cartRepository = mock(CartRepository.class);
        bookRepository = mock(BookRepository.class);
        cartService = new CartService(cartRepository, bookRepository);

        user = new User(1L, "alice");
        book = new Book(1L, "DDD", "Eric Evans", "ISBN123", 45.5, 5);
    }

    @Test
    public void givenValidQuantity_whenAddToCart_thenSuccess() throws OperationsException {
        Cart cart = new Cart(1L, user, new ArrayList<>());

        when(bookRepository.findById(1L)).thenReturn(book);
        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.addToCart(user, 1L, 3);

        assertThat(cart.getItems(), hasSize(1));
        assertThat(cart.getItems().get(0).getQuantity(), equalTo(3));
        verify(cartRepository, times(1)).save(cart);
    }

    @Test
    public void givenExceedStock_whenAddToCart_thenLimitedToStock() throws OperationsException {
        Cart cart = new Cart(1L, user, new ArrayList<>());

        when(bookRepository.findById(1L)).thenReturn(book);
        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.addToCart(user, 1L, 10);

        assertThat(cart.getItems().get(0).getQuantity(), equalTo(5));
        verify(cartRepository, times(1)).save(cart);
    }

    @Test
    public void givenNonExistingBook_whenAddToCart_thenThrowException() {
        Cart cart = new Cart(1L, user, new ArrayList<>());

        when(bookRepository.findById(99L)).thenReturn(null);
        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        Exception ex = assertThrows(OperationsException.class,
                () -> cartService.addToCart(user, 99L, 2));

        assertThat(ex.getMessage(), equalTo("Không tìm thấy sản phẩm!"));
        verify(cartRepository, times(0)).save(cart);
    }

    @Test
    public void givenZeroOrNegativeQuantity_whenAddToCart_thenThrowException() {
        Cart cart = new Cart(1L, user, new ArrayList<>());

        when(bookRepository.findById(1L)).thenReturn(book);
        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        Exception ex1 = assertThrows(OperationsException.class,
                () -> cartService.addToCart(user, 1L, 0));
        assertThat(ex1.getMessage(), equalTo("Số lượng phải lớn hơn 0"));

        Exception ex2 = assertThrows(OperationsException.class,
                () -> cartService.addToCart(user, 1L, -3));
        assertThat(ex2.getMessage(), equalTo("Số lượng phải lớn hơn 0"));

        verify(cartRepository, times(0)).save(cart);
    }

    @Test
    public void givenSameBook_whenAddToCart_thenAccumulateQuantity() throws OperationsException {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 2));

        when(bookRepository.findById(1L)).thenReturn(book);
        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.addToCart(user, 1L, 2);

        assertThat(cart.getItems(), hasSize(1));
        assertThat(cart.getItems().get(0).getQuantity(), equalTo(4));
        verify(cartRepository, times(1)).save(cart);
    }

    @Test
    public void givenQuantityEqualStock_whenAddToCart_thenSuccess() throws OperationsException {
        Cart cart = new Cart(1L, user, new ArrayList<>());

        when(bookRepository.findById(1L)).thenReturn(book);
        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.addToCart(user, 1L, 5);

        assertThat(cart.getItems().get(0).getQuantity(), equalTo(5));
        verify(cartRepository, times(1)).save(cart);
    }

    @Test
    public void givenMultipleAdds_whenExceedStock_thenCappedAtStock() throws OperationsException {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 4));

        when(bookRepository.findById(1L)).thenReturn(book);
        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.addToCart(user, 1L, 3);

        assertThat(cart.getItems().get(0).getQuantity(), equalTo(5));
        verify(cartRepository, times(1)).save(cart);
    }

    @Test
    public void givenValidCart_whenCheckout_thenReduceStockAndClearCart() throws OperationsException {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 2));

        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.checkout(user);

        assertThat(book.getStockQuantity(), equalTo(3));
        assertThat(cart.getItems(), hasSize(0));
        verify(cartRepository, times(1)).save(cart);
        verify(bookRepository, times(1)).save(book);
    }

    @Test
    public void givenEmptyCart_whenCheckout_thenThrowException() {
        Cart cart = new Cart(1L, user, new ArrayList<>());

        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        Exception ex = assertThrows(OperationsException.class,
                () -> cartService.checkout(user));

        assertThat(ex.getMessage(), equalTo("Giỏ hàng trống!"));
        verify(cartRepository, times(0)).save(cart);
        verify(bookRepository, times(0)).save(book);
    }

    @Test
    public void givenNullCart_whenCheckout_thenThrowException() {
        when(cartRepository.getCartByUser(user)).thenReturn(null);

        Exception ex = assertThrows(OperationsException.class,
                () -> cartService.checkout(user));

        assertThat(ex.getMessage(), equalTo("Giỏ hàng trống!"));
        verify(cartRepository, times(0)).save(any());
        verify(bookRepository, times(0)).save(any());
    }

    @Test
    public void givenMultipleBooks_whenCheckout_thenReduceAllStocks() throws OperationsException {
        Book b1 = new Book(2L, "Clean Code", "Robert C. Martin", "ISBN456", 40.0, 10);
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 2));
        cart.addItem(new CartItem(b1, 3));

        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.checkout(user);

        assertThat(book.getStockQuantity(), equalTo(3));
        assertThat(b1.getStockQuantity(), equalTo(7));
        assertThat(cart.getItems(), hasSize(0));
        verify(bookRepository, times(1)).save(book);
        verify(bookRepository, times(1)).save(b1);
        verify(cartRepository, times(1)).save(cart);
    }

    @Test
    public void givenNotEnoughStock_whenCheckout_thenThrowException() {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 10));

        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        Exception ex = assertThrows(IllegalArgumentException.class,
                () -> cartService.checkout(user));

        assertThat(ex.getMessage(), equalTo("Không đủ tồn kho!"));
        verify(bookRepository, times(0)).save(book);
        verify(cartRepository, times(0)).save(cart);
    }

    @Test
    public void givenCartWithItems_whenCancel_thenClearCartOnly() throws OperationsException {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 2));

        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.cancel(user);

        assertThat(cart.getItems(), hasSize(0));
        verify(cartRepository, times(1)).save(cart);
    }

    @Test
    public void givenCartWithItems_whenCancel_thenStockUnchanged() throws OperationsException {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 2));

        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.cancel(user);

        assertThat(book.getStockQuantity(), equalTo(5));
        verify(bookRepository, times(0)).save(book);
    }

    @Test
    public void givenNullCart_whenCancel_thenDoNothing() throws OperationsException {
        when(cartRepository.getCartByUser(user)).thenReturn(null);
        cartService.cancel(user);
        verify(cartRepository, times(0)).save(any());
    }

    @Test
    public void givenMultipleCancels_whenCancel_thenIdempotent() throws OperationsException {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 2));

        when(cartRepository.getCartByUser(user)).thenReturn(cart);

        cartService.cancel(user);
        cartService.cancel(user);

        assertThat(cart.getItems(), hasSize(0));
        verify(cartRepository, times(2)).save(cart);
    }

    @Test
    public void givenValidStock_whenReduceStock_thenDecreaseQuantity() {
        Book b = new Book(1L, "DDD", "Eric Evans", "ISBN123", 45.5, 5);
        b.reduceStock(3);
        assertThat(b.getStockQuantity(), equalTo(2));
    }

    @Test
    public void givenInsufficientStock_whenReduceStock_thenThrowException() {
        Book b = new Book(1L, "DDD", "Eric Evans", "ISBN123", 45.5, 2);

        Exception ex = assertThrows(IllegalArgumentException.class,
                () -> b.reduceStock(5));

        assertThat(ex.getMessage(), equalTo("Không đủ tồn kho!"));
    }

    @Test
    public void givenCartItem_whenAdd_thenIncreaseCartSize() {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 2));
        assertThat(cart.getItems(), hasSize(1));
    }

    @Test
    public void givenCart_whenClear_thenRemoveAllItems() {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        cart.addItem(new CartItem(book, 2));
        cart.clear();
        assertThat(cart.getItems(), hasSize(0));
    }

    @Test
    public void givenUser_whenCreated_thenReturnProperties() {
        User u = new User(1L, "Lieu");
        assertThat(u.getId(), equalTo(1L));
        assertThat(u.getUsername(), equalTo("Lieu"));
    }

    @Test
    public void givenCartItem_whenCreated_thenReturnCorrectProperties() {
        CartItem item = new CartItem(book, 3);
        assertThat(item.getBook(), equalTo(book));
        assertThat(item.getQuantity(), equalTo(3));

        item.setQuantity(5);
        assertThat(item.getQuantity(), equalTo(5));
    }

    @Test
    public void givenCart_whenCreated_thenEmptyItems() {
        Cart cart = new Cart(1L, user, new ArrayList<>());
        assertThat(cart.getItems(), hasSize(0));
    }

    @Test
    public void givenBook_whenCreated_thenReturnProperties() {
        Book b = new Book(2L, "Refactoring", "Martin Fowler", "ISBN777", 60.0, 8);
        assertThat(b.getId(), equalTo(2L));
        assertThat(b.getTitle(), equalTo("Refactoring"));
        assertThat(b.getAuthor(), equalTo("Martin Fowler"));
        assertThat(b.getIsbn(), equalTo("ISBN777"));
        assertThat(b.getPrice(), equalTo(60.0));
        assertThat(b.getStockQuantity(), equalTo(8));
    }

}
