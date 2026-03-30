package models;

import enums.BookingStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Booking {
    private final String id;
    private final User user;
    private final Show show;
    private final List<ShowSeat> bookedSeats;
    private final double totalAmount;
    private BookingStatus status;
    private final LocalDateTime createdAt;

    private Booking(Builder builder) {
        this.id = builder.id;
        this.user = builder.user;
        this.show = builder.show;
        this.bookedSeats = builder.bookedSeats != null 
            ? Collections.unmodifiableList(new ArrayList<>(builder.bookedSeats)) 
            : Collections.emptyList();
        this.totalAmount = builder.totalAmount;
        this.status = builder.status;
        this.createdAt = builder.createdAt != null ? builder.createdAt : LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Show getShow() {
        return show;
    }

    public List<ShowSeat> getBookedSeats() {
        return bookedSeats;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return String.format("Booking{id='%s', user='%s', status=%s, total=%.2f}", 
            id, user.getName(), status, totalAmount);
    }

    public static class Builder {
        private String id;
        private User user;
        private Show show;
        private List<ShowSeat> bookedSeats;
        private double totalAmount;
        private BookingStatus status;
        private LocalDateTime createdAt;

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder user(User user) {
            this.user = user;
            return this;
        }

        public Builder show(Show show) {
            this.show = show;
            return this;
        }

        public Builder bookedSeats(List<ShowSeat> bookedSeats) {
            this.bookedSeats = bookedSeats;
            return this;
        }

        public Builder totalAmount(double totalAmount) {
            this.totalAmount = totalAmount;
            return this;
        }

        public Builder status(BookingStatus status) {
            this.status = status;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Booking build() {
            if (id == null || user == null || show == null || bookedSeats == null || status == null) {
                throw new IllegalStateException("Missing required fields for Booking.");
            }
            return new Booking(this);
        }
    }
}
