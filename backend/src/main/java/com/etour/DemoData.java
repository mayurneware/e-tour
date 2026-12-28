package com.etour;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;

@Configuration
public class DemoData {
    @Bean
    @ConditionalOnProperty(name = "etour.seed", havingValue = "true")
    CommandLineRunner seedDestinations(DestinationRepository repository, ObjectMapper mapper) {
        return args -> {
            try (var stream = new ClassPathResource("demo-destinations.json").getInputStream()) {
                List<DestinationDetails> catalog = mapper.readValue(stream, new TypeReference<>() {});
                repository.saveAll(catalog.stream().map(DestinationDetails::entity)
                        .filter(destination -> !repository.existsById(destination.key)).toList());
            }
        };
    }

    @Bean
    @ConditionalOnProperty(name = "etour.seed", havingValue = "true")
    CommandLineRunner seed(TourRepository repository) {
        return args -> {
            boolean emptyCatalog = repository.count() == 0;
            if (emptyCatalog) repository.saveAll(List.of(
                tour("Coastal escape", "Goa", "Explore quiet beaches, local markets and the coastal charm of Goa.", 8999, 3, 18),
                tour("Royal Rajasthan", "Jaipur", "Discover historic forts, traditional craft markets and Pink City streets.", 11999, 4, 16),
                tour("Himalayan retreat", "Manali", "Pine forests, mountain views and relaxed walks through the valley.", 15999, 5, 12),
                tour("Backwaters & beyond", "Kerala", "Spend time by the backwaters, tea gardens and scenic coastal towns.", 18999, 6, 14),
                tour("A quiet weekend", "Coorg", "Coffee plantations, waterfalls and misty hills in the Western Ghats.", 7999, 3, 10),
                tour("City of lakes", "Udaipur", "Lakeside views, heritage architecture and a relaxed cultural getaway.", 10999, 4, 20)
            ));
            var newPackages = List.of(
                tour("Tea trails & mountain mornings", "Darjeeling", "Explore tea gardens, hill-town markets and Himalayan viewpoints.", 13999, 4, 14),
                tour("Ganges & Himalayan foothills", "Rishikesh", "Visit riverside ghats, cross suspension bridges and explore forest trails.", 10499, 3, 16),
                tour("Palaces of Mysuru", "Mysuru", "Discover Mysore Palace, flower markets and the views from Chamundi Hills.", 9499, 3, 18),
                tour("Golden city & desert dunes", "Jaisalmer", "Explore sandstone lanes, historic havelis and the dunes of the Thar Desert.", 16999, 4, 12),
                tour("Ruins & riverside trails", "Hampi", "Explore temple ruins, boulder-strewn hills and trails along the Tungabhadra River.", 12499, 4, 15)
            );
            repository.saveAll(newPackages.stream()
                    .filter(tour -> !repository.existsByDestinationIgnoreCaseAndNameIgnoreCase(tour.destination, tour.name))
                    .toList());
        };
    }

    private Tour tour(String name, String destination, String description,
                      int price, int days, int seats) {
        return new Tour(name, destination, description,
                BigDecimal.valueOf(price), days, seats);
    }
}
