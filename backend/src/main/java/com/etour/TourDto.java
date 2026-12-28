package com.etour;

import java.math.BigDecimal;

public record TourDto(Long id, String name, String destination,
                      String description, BigDecimal price, int days,
                      int availableSeats) {
    static TourDto from(Tour t) {
        return new TourDto(t.id, t.name, t.destination, t.description,
                t.price, t.days, t.availableSeats);
    }
}
