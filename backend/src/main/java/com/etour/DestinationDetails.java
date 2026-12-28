package com.etour;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Locale;

record DestinationDetails(@NotBlank @Size(max = 100) String name,
                          @NotBlank @Size(max = 100) String region,
                          @Size(max = 80) String theme,
                          @Size(max = 6) List<@NotNull @Valid Photo> photos) {
    record Photo(@NotBlank @Size(max = 1024) String src, @NotBlank @Size(max = 160) String alt,
                 @Size(max = 1024) String thumbnail) {}

    static String key(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }

    Destination entity() {
        return new Destination(key(name), name.strip(), region.strip(), theme == null ? null : theme.strip(),
                photos == null ? List.of() : photos.stream()
                        .map(photo -> new Destination.Photo(photo.src(), photo.alt().strip(), photo.thumbnail())).toList());
    }

    static DestinationDetails from(Destination destination) {
        return new DestinationDetails(destination.name, destination.region, destination.theme,
                destination.photos.stream().map(photo -> new Photo(photo.src(), photo.alt(), photo.thumbnail())).toList());
    }
}
