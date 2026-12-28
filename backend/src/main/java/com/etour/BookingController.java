package com.etour;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service;
    public BookingController(BookingService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDto create(@Valid @RequestBody BookingRequest request,
                             @RequestHeader("Idempotency-Key") UUID requestKey,
                             @RequestHeader("X-Demo-Payment") DemoPayment payment,
                             @AuthenticationPrincipal AccountIdentity user) {
        if (payment == DemoPayment.DECLINED) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "Demo payment declined. Try the approved scenario.");
        }
        return service.book(request, requestKey, subject(user));
    }

    @GetMapping
    public List<BookingDto> history(@AuthenticationPrincipal AccountIdentity user,
                                    @RequestParam(defaultValue = "0") int page) {
        return service.history(subject(user), page);
    }

    @GetMapping("/{reference}")
    public BookingDto track(@AuthenticationPrincipal AccountIdentity user, @PathVariable UUID reference) {
        return service.track(subject(user), reference);
    }

    private String subject(AccountIdentity user) {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to manage bookings");
        return user.subject();
    }

    enum DemoPayment { APPROVED, DECLINED }
}
