package com.example.ecommerce.service;

import com.example.ecommerce.model.*;
import com.example.ecommerce.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class OrderService {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    public Order createOrder(String userId) {
        // Retrieve all items from user's shopping cart
        List<CartItem> userCart = cartRepository.findByUserId(userId);

        if (userCart.isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        double orderTotal = 0.0;

        // Validate stock availability and calculate order total
        for (CartItem cartEntry : userCart) {
            Product prod = productRepository.findById(cartEntry.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            if (prod.getStock() < cartEntry.getQuantity()) {
                throw new RuntimeException("Insufficient stock for " + prod.getName());
            }

            orderTotal += prod.getPrice() * cartEntry.getQuantity();
        }

        // Initialize new order with calculated total
        Order newOrder = new Order();
        newOrder.setUserId(userId);
        newOrder.setTotalAmount(orderTotal);
        newOrder.setStatus("CREATED");
        newOrder.setCreatedAt(Instant.now());

        newOrder = orderRepository.save(newOrder);

        // Process each cart item - create order items and reduce stock
        for (CartItem cartEntry : userCart) {
            Product prod = productRepository.findById(cartEntry.getProductId()).get();

            OrderItem newOrderItem = new OrderItem();
            newOrderItem.setOrderId(newOrder.getId());
            newOrderItem.setProductId(prod.getId());
            newOrderItem.setQuantity(cartEntry.getQuantity());
            newOrderItem.setPrice(prod.getPrice());

            orderItemRepository.save(newOrderItem);

            // Update product stock after order placement
            int remainingStock = prod.getStock() - cartEntry.getQuantity();
            prod.setStock(remainingStock);
            productRepository.save(prod);
        }

        // Remove all items from cart after successful order
        cartRepository.deleteAll(userCart);

        return newOrder;
    }

    public Order getOrder(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
    }

    public List<Order> getOrdersByUser(String userId) {
        return orderRepository.findByUserId(userId);
    }

    public String cancelOrder(String orderId) {
        // Find the order to be cancelled
        Order existingOrder = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // Only allow cancellation if order hasn't been processed yet
        if (!existingOrder.getStatus().equals("CREATED")) {
            throw new RuntimeException("Order cannot be cancelled");
        }

        // Restore stock for each item in the cancelled order
        List<OrderItem> itemsToRestore = orderItemRepository.findByOrderId(orderId);

        for (OrderItem orderItem : itemsToRestore) {
            Product prod = productRepository.findById(orderItem.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            int restoredStock = prod.getStock() + orderItem.getQuantity();
            prod.setStock(restoredStock);
            productRepository.save(prod);
        }

        existingOrder.setStatus("CANCELLED");
        orderRepository.save(existingOrder);

        return "Order cancelled successfully";
    }

}
