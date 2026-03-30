package services.interfaces;

import models.Booking;
import models.Payment;

public interface PaymentService {
    Payment processPayment(Booking booking, String paymentMethod);
    Payment refundPayment(Payment payment);
}
