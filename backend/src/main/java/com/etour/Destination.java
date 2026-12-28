package com.etour;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "destinations")
class Destination {
    @Id @Column(name = "destination_key", length = 120)
    String key;
    @Column(nullable = false, length = 100)
    String name;
    @Column(nullable = false, length = 100)
    String region;

    protected Destination() {}

    Destination(String key, String name, String region) {
        this.key = key;
        this.name = name;
        this.region = region;
    }
}
