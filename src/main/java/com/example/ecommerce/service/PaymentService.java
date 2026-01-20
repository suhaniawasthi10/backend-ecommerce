package com.example.ecommerce.service;

import com.example.ecommerce.dto.PaymentWebhookRequest;
import com.example.ecommerce.model.Order;
import com.example.ecommerce.model.Payment;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderRepository orderRepository;

    public Payment createPayment(String orderId, Double amount) {
        // Verify that the order exists before initiating payment
        Order orderDetails = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // Ensure order is in CREATED status - payment hasn't been started yet
        if (!orderDetails.getStatus().equals("CREATED")) {
            throw new RuntimeException("Payment already initiated or order invalid");
        }

        // Initialize new payment record
        Payment newPayment = new Payment();
        newPayment.setOrderId(orderId);
        newPayment.setAmount(amount);
        newPayment.setStatus("PENDING");
        newPayment.setPaymentId("pay_mock_" + UUID.randomUUID());
        newPayment.setCreatedAt(Instant.now());

        return paymentRepository.save(newPayment);
    }

    public void handleWebhook(PaymentWebhookRequest request) {
        // Find the payment record associated with this order
        Payment paymentRecord = paymentRepository.findAll().stream()
                .filter(p -> p.getOrderId().equals(request.getOrderId()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        // Update payment status based on webhook data
        paymentRecord.setStatus(request.getStatus());
        paymentRepository.save(paymentRecord);

        // Update order status based on payment result
        Order linkedOrder = orderRepository.findById(request.getOrderId()).get();
        String updatedStatus = request.getStatus().equals("SUCCESS") ? "PAID" : "FAILED";
        linkedOrder.setStatus(updatedStatus);

        orderRepository.save(linkedOrder);
    }
}
