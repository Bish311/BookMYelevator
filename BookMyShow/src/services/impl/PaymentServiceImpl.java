package services.impl;

import enums.PaymentStatus;
import models.Booking;
import models.Payment;
import services.interfaces.PaymentService;

import java.util.concurrent.atomic.AtomicInteger;

public class PaymentServiceImpl implements PaymentService {
    private static final AtomicInteger counter = new AtomicInteger(1);

    private String generateId() {
        return String.format("PAY-%03d", counter.getAndIncrement());
    }

    @Override
    public Payment processPayment(Booking booking, String paymentMethod) {
        System.out.println("Processing payment of " + booking.getTotalAmount() + " via " + paymentMethod + "...");
        
        // Simulate processing delay or logic
        try {
            Thread.sleep(500); // Simulated delay
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // We assume payment succeeds in happy path. In real world, we'd handle failures.
        Payment payment = new Payment(generateId(), booking, booking.getTotalAmount(), paymentMethod, PaymentStatus.COMPLETED);
        System.out.println("Payment successful: " + payment.getId());
        return payment;
    }

    @Override
    public Payment refundPayment(Payment payment) {
        System.out.println("Refunding payment: " + payment.getId());
        payment.setStatus(PaymentStatus.REFUNDED);
        return payment;
    }
}
