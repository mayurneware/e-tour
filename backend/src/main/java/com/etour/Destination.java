package com.etour;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "destinations")
class Destination {
    @Id @Column(name = "destination_key", length = 120)
    String key;
    @Column(nullable = false, length = 100)
    String name;
    @Column(nullable = false, length = 100)
    String region;
    @Column(length = 80)
    String theme;
    @ElementCollection
    @CollectionTable(name = "destination_photos", joinColumns = @JoinColumn(name = "destination_key"))
    @OrderColumn(name = "photo_position")
    List<Photo> photos = new ArrayList<>();

    protected Destination() {}

    Destination(String key, String name, String region, String theme, List<Photo> photos) {
        this.key = key;
        this.name = name;
        this.region = region;
        this.theme = theme;
        this.photos.addAll(photos);
    }

    @Embeddable
    record Photo(@Column(name = "photo_url", length = 1024) String src,
                 @Column(name = "alt_text", length = 160) String alt,
                 @Column(name = "thumbnail_url", length = 1024) String thumbnail) {}
}
