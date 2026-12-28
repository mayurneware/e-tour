package com.etour;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class BookingService {
    private final TourRepository tours;
    private final BookingRepository bookings;
    public BookingService(TourRepository tours, BookingRepository bookings) {
        this.tours = tours;
        this.bookings = bookings;
    }

    @Transactional
    public BookingDto book(BookingRequest request) {
        return book(request, null);
    }

    @Transactional
    public BookingDto book(BookingRequest request, UUID requestKey) {
        if (request.guests() < 1 || request.guests() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid guest count");
        }

        Tour tour = tours.findForBooking(request.tourId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tour not found"));
        String customerName = request.customerName().strip();
        String email = request.email().strip();
        String key = requestKey == null ? null : requestKey.toString();
        if (key != null) {
            var existing = bookings.findByTour_IdAndRequestKey(tour.id, key);
            if (existing.isPresent()) {
                Booking booking = existing.get();
                if (booking.guests != request.guests() || !booking.email.equals(email)
                        || !booking.customerName.equals(customerName)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "This request key was already used with different booking details");
                }
                return BookingDto.from(booking);
            }
        }
        if (tour.availableSeats < request.guests()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Not enough available seats");
        }

        tour.availableSeats -= request.guests();
        Booking booking = new Booking();
        booking.reference = UUID.randomUUID().toString();
        booking.requestKey = key;
        booking.tour = tour;
        booking.customerName = customerName;
        booking.email = email;
        booking.guests = request.guests();
        booking.total = tour.price.multiply(BigDecimal.valueOf(request.guests()));
        booking.createdAt = Instant.now();
        return BookingDto.from(bookings.save(booking));
    }
}
