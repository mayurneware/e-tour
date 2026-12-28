package com.etour;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BookingIntegrationTest {
    @Autowired TourRepository tours;
    @Autowired BookingRepository bookings;
    @Autowired BookingService bookingService;
    @Autowired TourService tourService;
    @Autowired MockMvc http;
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

    @Test
    void tourListAndDetailsExposeTheStorefrontFields() throws Exception {
        http.perform(get("/api/tours").param("destination", "Go"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[0].destination").value("Goa"));
        http.perform(get("/api/tours/{id}", tour.id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSeats").value(2));
        http.perform(get("/api/tours/{id}", Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    void identicalBookingRetryReturnsOriginalReferenceAfterSellingOut() throws Exception {
        String key = UUID.randomUUID().toString();
        String body = """
                {"tourId":%d,"customerName":"Demo Traveller","email":"demo@example.com","guests":2}
                """.formatted(tour.id);
        http.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).header("Idempotency-Key", key).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").isString());
        String reference = bookings.findAll().get(0).reference;
        http.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).header("Idempotency-Key", key).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value(reference));
        http.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).header("Idempotency-Key", key)
                        .content(body.replace("demo@example.com", "another@example.com")))
                .andExpect(status().isConflict());
        assertEquals(1, bookings.count());
        assertEquals(0, tours.findById(tour.id).orElseThrow().availableSeats);
    }
}
