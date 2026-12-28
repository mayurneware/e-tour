package com.etour;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByTour_IdAndRequestKey(Long tourId, String requestKey);
}
