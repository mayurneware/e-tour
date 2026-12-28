package com.etour;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByTour_IdAndRequestKey(Long tourId, String requestKey);

    @Query("select b from Booking b join fetch b.tour where b.customerSubject = :subject order by b.createdAt desc, b.id desc")
    List<Booking> history(String subject, Pageable page);

    @Query("select b from Booking b join fetch b.tour where b.customerSubject = :subject and b.reference = :reference")
    Optional<Booking> tracked(String subject, String reference);
}
