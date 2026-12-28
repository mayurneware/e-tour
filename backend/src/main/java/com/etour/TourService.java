package com.etour;

import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;

@Service
public class TourService {
    private final TourRepository tours;
    public TourService(TourRepository tours) { this.tours = tours; }

    @Transactional(readOnly = true)
    public TourDto details(long id) {
        return tours.findById(id).map(TourDto::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tour not found"));
    }

    @Transactional(readOnly = true)
    public Page<TourDto> search(String destination, BigDecimal maxPrice,
                                boolean available, int page, int size, String sort) {
        if (page < 0 || size < 1 || size > 50 || (long) page * size > Integer.MAX_VALUE ||
                (maxPrice != null && maxPrice.signum() < 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid search options");
        }
        Sort order = switch (sort) {
            case "priceDesc" -> Sort.by(Sort.Direction.DESC, "price", "id");
            case "duration" -> Sort.by("days", "id");
            default -> Sort.by("price", "id");
        };
        String prefix = destination.strip().replace("!", "!!")
                .replace("%", "!%").replace("_", "!_");
        return tours.search(prefix, maxPrice, available, PageRequest.of(page, size, order))
                .map(TourDto::from);
    }
}
