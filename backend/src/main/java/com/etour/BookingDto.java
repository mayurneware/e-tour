package com.etour;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingDto(String reference, String tourName, int guests,
                         BigDecimal total, Instant createdAt, String status, String paymentStatus) {
    static BookingDto from(Booking b) {
        return new BookingDto(b.reference, b.tour.name, b.guests,
                b.total, b.createdAt, "CONFIRMED", b.paymentStatus == null ? "NOT_RECORDED" : b.paymentStatus);
    }
}
