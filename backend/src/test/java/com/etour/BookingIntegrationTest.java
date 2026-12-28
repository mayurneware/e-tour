package com.etour;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BookingIntegrationTest {
    @Autowired TourRepository tours;
    @Autowired BookingRepository bookings;
    @Autowired BookingService bookingService;
    @Autowired TourService tourService;
    Tour tour;

    @BeforeEach
    void setup() {
        bookings.deleteAll();
        tours.deleteAll();
        tour = tours.save(new Tour("Coastal escape", "Goa", "Beach trip",
                BigDecimal.valueOf(1000), 3, 2));
    }

    @Test
    void bookingUpdatesSeatsAndCalculatesTotal() {
        BookingDto result = bookingService.book(new BookingRequest(
                tour.id, "Demo Traveller", "demo@example.com", 2));
        assertNotNull(result.reference());
        assertEquals(0, BigDecimal.valueOf(2000).compareTo(result.total()));
        assertEquals(0, tours.findById(tour.id).orElseThrow().availableSeats);
    }

    @Test
    void insufficientSeatsReturnsConflictWithoutSaving() {
        var error = assertThrows(ResponseStatusException.class,
                () -> bookingService.book(new BookingRequest(
                        tour.id, "Demo Traveller", "demo@example.com", 3)));
        assertEquals(409, error.getStatusCode().value());
        assertEquals(0, bookings.count());
        assertEquals(2, tours.findById(tour.id).orElseThrow().availableSeats);
    }

    @Test
    void destinationAndBudgetFilters() {
        assertEquals(1, tourService.search("Go", BigDecimal.valueOf(1000),
                true, 0, 10, "priceAsc").getTotalElements());
        assertEquals(0, tourService.search("Jaipur", null,
                false, 0, 10, "priceAsc").getTotalElements());
    }
}
