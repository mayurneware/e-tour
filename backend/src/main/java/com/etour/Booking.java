package com.etour;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, unique = true, length = 36)
    String reference;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tour_id", nullable = false)
    Tour tour;
    @Column(nullable = false, length = 100)
    String customerName;
    @Column(nullable = false, length = 254)
    String email;
    @Column(nullable = false)
    int guests;
    @Column(nullable = false, precision = 12, scale = 2)
    BigDecimal total;
    @Column(nullable = false)
    Instant createdAt;

    protected Booking() {}
}
