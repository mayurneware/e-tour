package com.etour;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.Optional;

public interface TourRepository extends JpaRepository<Tour, Long> {
    @Query("select distinct t.destination from Tour t order by t.destination")
    java.util.List<String> destinationNames();
    boolean existsByDestinationIgnoreCaseAndNameIgnoreCase(String destination, String name);
    boolean existsByDestinationIgnoreCase(String destination);

    @Query("""
        select t from Tour t
        where (:prefix = '' or t.destination like concat(:prefix, '%') escape '!')
        and (:maxPrice is null or t.price <= :maxPrice)
        and (:available = false or t.availableSeats > 0)
        """)
    Page<Tour> search(@Param("prefix") String prefix,
                      @Param("maxPrice") BigDecimal maxPrice,
                      @Param("available") boolean available, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tour t where t.id = :id")
    Optional<Tour> findForBooking(@Param("id") Long id);
}
