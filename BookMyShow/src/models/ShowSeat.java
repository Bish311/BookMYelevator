package models;

import enums.SeatStatus;
import java.time.LocalDateTime;

public class ShowSeat {
    private final String id;
    private final Seat seat;
    private Show show;
    private final double price;
    private SeatStatus status;
    private LocalDateTime lockTimestamp;

    public ShowSeat(String id, Seat seat, Show show, double price, SeatStatus status) {
        this.id = id;
        this.seat = seat;
        this.show = show;
        this.price = price;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public Seat getSeat() {
        return seat;
    }

    public Show getShow() {
        return show;
    }

    public void setShow(Show show) {
        this.show = show;
    }

    public double getPrice() {
        return price;
    }

    public SeatStatus getStatus() {
        return status;
    }

    public void setStatus(SeatStatus status) {
        this.status = status;
    }

    public LocalDateTime getLockTimestamp() {
        return lockTimestamp;
    }

    public void setLockTimestamp(LocalDateTime lockTimestamp) {
        this.lockTimestamp = lockTimestamp;
    }

    @Override
    public String toString() {
        return String.format("ShowSeat{id='%s', status=%s, price=%.2f}", id, status, price);
    }
}
