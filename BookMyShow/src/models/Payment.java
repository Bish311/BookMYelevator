package models;

import enums.PaymentStatus;
import java.time.LocalDateTime;

public class Payment {
    private final String id;
    private final Booking booking;
    private final double amount;
    private final String paymentMethod;
    private PaymentStatus status;
    private final LocalDateTime transactionTime;

    public Payment(String id, Booking booking, double amount, String paymentMethod, PaymentStatus status) {
        this.id = id;
        this.booking = booking;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.transactionTime = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public double getAmount() {
        return amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public LocalDateTime getTransactionTime() {
        return transactionTime;
    }

    @Override
    public String toString() {
        return String.format("Payment{id='%s', amount=%.2f, status=%s, method='%s'}", 
            id, amount, status, paymentMethod);
    }
}
