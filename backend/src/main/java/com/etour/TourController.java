package com.etour;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/tours")
public class TourController {
    private final TourService service;
    public TourController(TourService service) { this.service = service; }

    @GetMapping
    public TourPage search(
            @RequestParam(defaultValue = "") String destination,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "false") boolean available,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            @RequestParam(defaultValue = "priceAsc") String sort) {
        Page<TourDto> results = service.search(destination, maxPrice, available, page, size, sort);
        return new TourPage(results.getContent(), results.getNumber(), results.getSize(),
                results.getTotalElements(), results.getTotalPages());
    }

    @GetMapping("/{id}")
    public TourDto details(@PathVariable long id) {
        return service.details(id);
    }

    public record TourPage(List<TourDto> content, int number, int size, long totalElements, int totalPages) {}
}
