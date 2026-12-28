package com.etour;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "tours", indexes = {
    @Index(name = "idx_tour_destination", columnList = "destination"),
    @Index(name = "idx_tour_price", columnList = "price")
})
public class Tour {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, length = 120)
    String name;
    @Column(nullable = false, length = 100)
    String destination;
    @Column(nullable = false, length = 600)
    String description;
    @Column(nullable = false, precision = 12, scale = 2)
    BigDecimal price;
    @Column(nullable = false)
    int days;
    @Column(nullable = false)
    int availableSeats;

    protected Tour() {}
    Tour(String name, String destination, String description,
         BigDecimal price, int days, int availableSeats) {
        this.name = name;
        this.destination = destination;
        this.description = description;
        this.price = price;
        this.days = days;
        this.availableSeats = availableSeats;
    }
}
