package com.example.ecommerce.service;

import com.example.ecommerce.model.CartItem;
import com.example.ecommerce.repository.CartRepository;
import com.example.ecommerce.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CartService {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private ProductRepository productRepository;

    public CartItem addToCart(String userId, String productId, Integer quantity) {
        // Verify that the product exists before adding to cart
        if (!productRepository.existsById(productId)) {
            throw new RuntimeException("Product not found");
        }

        // Look for an existing cart entry for this user and product
        List<CartItem> userCartItems = cartRepository.findByUserId(userId);
        CartItem existingCartItem = userCartItems.stream()
                .filter(cartEntry -> cartEntry.getProductId().equals(productId))
                .findFirst()
                .orElse(null);

        // If item exists, update the quantity instead of creating new entry
        if (existingCartItem != null) {
            int updatedQty = existingCartItem.getQuantity() + quantity;
            existingCartItem.setQuantity(updatedQty);
            return cartRepository.save(existingCartItem);
        }

        // Create a new cart item for this product
        CartItem newCartItem = new CartItem();
        newCartItem.setUserId(userId);
        newCartItem.setProductId(productId);
        newCartItem.setQuantity(quantity);

        return cartRepository.save(newCartItem);
    }

    public List<CartItem> getCartByUser(String userId) {
        return cartRepository.findByUserId(userId);
    }

    public void clearCart(String userId) {
        List<CartItem> cartItemsToRemove = cartRepository.findByUserId(userId);
        cartRepository.deleteAll(cartItemsToRemove);
    }
}
