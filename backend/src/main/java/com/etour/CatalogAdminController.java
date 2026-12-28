package com.etour;

import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.TreeMap;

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
    @Transactional(readOnly = true)
    public List<DestinationDetails> list() {
        var catalog = new TreeMap<String, DestinationDetails>();
        destinations.catalog().forEach(item -> catalog.put(item.key, DestinationDetails.from(item)));
        tours.destinationNames().forEach(name -> catalog.putIfAbsent(DestinationDetails.key(name),
                new DestinationDetails(name, null, null, List.of())));
        return List.copyOf(catalog.values());
    }

    @PostMapping("/api/admin/destinations")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public DestinationDetails addDestination(@Valid @RequestBody DestinationDetails input) {
        validatePhotos(input);
        var destination = input.entity();
        if (destinations.existsById(destination.key)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Destination already exists");
        }
        entities.persist(destination);
        entities.flush();
        return DestinationDetails.from(destination);
    }

    @PutMapping("/api/admin/destinations")
    @Transactional
    public DestinationDetails updateDestination(@Valid @RequestBody DestinationDetails input) {
        validatePhotos(input);
        var updated = input.entity();
        var existing = destinations.findById(updated.key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Destination details not found"));
        existing.region = updated.region;
        existing.theme = updated.theme;
        existing.photos.clear();
        existing.photos.addAll(updated.photos);
        return DestinationDetails.from(existing);
    }

    private void validatePhotos(DestinationDetails input) {
        if (input.photos() == null) return;
        for (var photo : input.photos()) {
            if (!validPhotoUrl(photo.src()) || (photo.thumbnail() != null && !validPhotoUrl(photo.thumbnail()))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use HTTPS image URLs or bundled /destinations/ image paths");
            }
        }
    }

    private boolean validPhotoUrl(String value) {
        if (value.matches("/destinations/[a-zA-Z0-9_-]+\\.(jpg|jpeg|png|webp|avif)")) return true;
        try {
            URI uri = URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    @PostMapping("/api/admin/tours")
    @ResponseStatus(HttpStatus.CREATED)
    public TourDto addTour(@Valid @RequestBody TourInput input) {
        String name = input.destination().strip();
        var configured = destinations.findById(DestinationDetails.key(name));
        String destination = configured.map(item -> item.name).orElse(name);
        if (configured.isEmpty() && !tours.existsByDestinationIgnoreCase(name)) {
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

    record TourInput(@NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 100) String destination,
                     @NotBlank @Size(max = 600) String description,
                     @NotNull @DecimalMin("1.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
                     @Min(1) @Max(365) int days, @Min(0) @Max(100000) int seats) {}
}
