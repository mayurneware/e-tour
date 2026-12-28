package com.etour;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

interface DestinationRepository extends JpaRepository<Destination, String> {
    @Query("select distinct d from Destination d left join fetch d.photos order by d.name")
    List<Destination> catalog();
}
