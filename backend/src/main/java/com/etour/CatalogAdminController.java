package com.etour;

import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@RestController
class CatalogAdminController {
    private final DestinationRepository destinations;
    private final TourRepository tours;
    private final EntityManager entities;

    CatalogAdminController(DestinationRepository destinations, TourRepository tours, EntityManager entities) {
        this.destinations = destinations;
        this.tours = tours;
        this.entities = entities;
    }

    @GetMapping("/api/destinations")
    public List<DestinationInput> list() {
        return destinations.findAll(Sort.by("name")).stream()
                .map(item -> new DestinationInput(item.name, item.region)).toList();
    }

    @PostMapping("/api/admin/destinations")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public DestinationInput addDestination(@Valid @RequestBody DestinationInput input) {
        String name = input.name().strip();
        String region = input.region().strip();
        String key = name.toLowerCase(Locale.ROOT);
        if (destinations.existsById(key) || tours.existsByDestinationIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Destination already exists");
        }
        entities.persist(new Destination(key, name, region));
        return new DestinationInput(name, region);
    }

    @PostMapping("/api/admin/tours")
    @ResponseStatus(HttpStatus.CREATED)
    public TourDto addTour(@Valid @RequestBody TourInput input) {
        String name = input.destination().strip();
        String destination = destinations.findById(name.toLowerCase(Locale.ROOT)).map(item -> item.name).orElse(name);
        if (!destinations.existsById(name.toLowerCase(Locale.ROOT)) && !tours.existsByDestinationIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Create the destination before adding a tour");
        }
        return TourDto.from(tours.save(new Tour(input.name().strip(), destination, input.description().strip(),
                input.price(), input.days(), input.seats())));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public java.util.Map<String, String> conflict() {
        return java.util.Map.of("message", "A catalog record with these details already exists");
    }

    record DestinationInput(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 100) String region) {}

    record TourInput(@NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 100) String destination,
                     @NotBlank @Size(max = 600) String description,
                     @NotNull @DecimalMin("1.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
                     @Min(1) @Max(365) int days, @Min(0) @Max(100000) int seats) {}
}
