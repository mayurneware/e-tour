package com.etour;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/tours")
public class TourController {
    private final TourService service;
    public TourController(TourService service) { this.service = service; }

    @GetMapping
    public Page<TourDto> search(
            @RequestParam(defaultValue = "") String destination,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "false") boolean available,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            @RequestParam(defaultValue = "priceAsc") String sort) {
        return service.search(destination, maxPrice, available, page, size, sort);
    }
}
