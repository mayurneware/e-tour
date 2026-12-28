package com.etour;

import jakarta.validation.constraints.*;

public record BookingRequest(
    @NotNull @Positive Long tourId,
    @NotBlank @Size(max = 100) String customerName,
    @NotBlank @Email @Size(max = 254) String email,
    @Min(1) @Max(20) int guests
) {}
