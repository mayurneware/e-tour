package com.etour;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DemoData {
    @Bean
    @ConditionalOnProperty(name = "etour.seed", havingValue = "true")
    CommandLineRunner seed(TourRepository repository) {
        return args -> {
            if (repository.count() != 0) return;
            repository.saveAll(List.of(
                tour("Coastal escape", "Goa", "Explore quiet beaches, local markets and the coastal charm of Goa.", 8999, 3, 18),
                tour("Royal Rajasthan", "Jaipur", "Discover historic forts, traditional craft markets and Pink City streets.", 11999, 4, 16),
                tour("Himalayan retreat", "Manali", "Pine forests, mountain views and relaxed walks through the valley.", 15999, 5, 12),
                tour("Backwaters & beyond", "Kerala", "Spend time by the backwaters, tea gardens and scenic coastal towns.", 18999, 6, 14),
                tour("A quiet weekend", "Coorg", "Coffee plantations, waterfalls and misty hills in the Western Ghats.", 7999, 3, 10),
                tour("City of lakes", "Udaipur", "Lakeside views, heritage architecture and a relaxed cultural getaway.", 10999, 4, 20)
            ));
        };
    }

    private Tour tour(String name, String destination, String description,
                      int price, int days, int seats) {
        return new Tour(name, destination, description,
                BigDecimal.valueOf(price), days, seats);
    }
}
