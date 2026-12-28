package com.etour;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

@SpringBootTest(properties = "ETOUR_ADMIN_SUBJECTS=admin-account")
@AutoConfigureMockMvc
class BookingIntegrationTest {
    @Autowired TourRepository tours;
    @Autowired BookingRepository bookings;
    @Autowired BookingService bookingService;
    @Autowired TourService tourService;
    @Autowired MockMvc http;
    @Autowired CustomerAccountRepository customers;
    @Autowired AccountTokenRepository tokens;
    @Autowired DestinationRepository destinations;
    @Autowired com.fasterxml.jackson.databind.ObjectMapper json;
    Tour tour;

    @BeforeEach
    void setup() {
        bookings.deleteAll();
        tours.deleteAll();
        tour = tours.save(new Tour("Coastal escape", "Goa", "Beach trip",
                BigDecimal.valueOf(1000), 3, 2));
    }

    @Test
    void bookingUpdatesSeatsAndCalculatesTotal() {
        BookingDto result = bookingService.book(new BookingRequest(
                tour.id, "Demo Traveller", "demo@example.com", 2));
        assertNotNull(result.reference());
        assertEquals(0, BigDecimal.valueOf(2000).compareTo(result.total()));
        assertEquals(0, tours.findById(tour.id).orElseThrow().availableSeats);
    }

    @Test
    void insufficientSeatsReturnsConflictWithoutSaving() {
        var error = assertThrows(ResponseStatusException.class,
                () -> bookingService.book(new BookingRequest(
                        tour.id, "Demo Traveller", "demo@example.com", 3)));
        assertEquals(409, error.getStatusCode().value());
        assertEquals(0, bookings.count());
        assertEquals(2, tours.findById(tour.id).orElseThrow().availableSeats);
    }

    @Test
    void newDemoPackagesAreAddedOnlyOnceWithoutReplacingExistingTours() throws Exception {
        var seed = new DemoData().seed(tours);
        seed.run();
        seed.run();
        assertEquals(6, tours.count());
        assertEquals(2, tours.findById(tour.id).orElseThrow().availableSeats);
        assertTrue(tours.existsByDestinationIgnoreCaseAndNameIgnoreCase("Hampi", "Ruins & riverside trails"));
    }

    @Test
    void demoDestinationSeedStoresPhotosAndPreservesCatalogEdits() throws Exception {
        var seed = new DemoData().seedDestinations(destinations, json);
        seed.run();
        var goa = destinations.catalog().stream().filter(item -> item.key.equals("goa")).findFirst().orElseThrow();
        assertEquals(5, goa.photos.size());
        goa.theme = "Custom beach tour";
        destinations.saveAndFlush(goa);
        seed.run();
        assertEquals("Custom beach tour", destinations.findById("goa").orElseThrow().theme);
        var hampi = destinations.catalog().stream().filter(item -> item.key.equals("hampi")).findFirst().orElseThrow();
        assertEquals(6, hampi.photos.size());
    }

    @Test
    void destinationAndBudgetFilters() {
        assertEquals(1, tourService.search("Go", BigDecimal.valueOf(1000),
                true, 0, 10, "priceAsc").getTotalElements());
        assertEquals(0, tourService.search("Jaipur", null,
                false, 0, 10, "priceAsc").getTotalElements());
    }

    @Test
    void tourListAndDetailsExposeTheStorefrontFields() throws Exception {
        http.perform(get("/api/tours").param("destination", "Go"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[0].destination").value("Goa"));
        http.perform(get("/api/tours/{id}", tour.id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSeats").value(2));
        http.perform(get("/api/tours/{id}", Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    void identicalBookingRetryReturnsOriginalReferenceAfterSellingOut() throws Exception {
        String key = UUID.randomUUID().toString();
        String body = """
                {"tourId":%d,"customerName":"Demo Traveller","email":"demo@example.com","guests":2}
                """.formatted(tour.id);
        http.perform(post("/api/bookings").with(customer("customer-one")).header("X-Demo-Payment", "APPROVED")
                        .contentType(MediaType.APPLICATION_JSON).header("Idempotency-Key", key).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").isString());
        String reference = bookings.findAll().get(0).reference;
        http.perform(post("/api/bookings").with(customer("customer-one")).header("X-Demo-Payment", "APPROVED")
                        .contentType(MediaType.APPLICATION_JSON).header("Idempotency-Key", key).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value(reference));
        http.perform(post("/api/bookings").with(customer("customer-one")).header("X-Demo-Payment", "APPROVED")
                        .contentType(MediaType.APPLICATION_JSON).header("Idempotency-Key", key)
                        .content(body.replace("demo@example.com", "another@example.com")))
                .andExpect(status().isConflict());
        assertEquals(1, bookings.count());
        assertEquals(0, tours.findById(tour.id).orElseThrow().availableSeats);
    }

    @Test
    void declinesLeaveInventoryAloneAndHistoryIsPrivate() throws Exception {
        String body = """
                {"tourId":%d,"customerName":"Demo Traveller","email":"demo@example.com","guests":1}
                """.formatted(tour.id);
        String key = UUID.randomUUID().toString();
        http.perform(post("/api/bookings").with(customer("customer-one")).header("X-Demo-Payment", "DECLINED")
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isPaymentRequired());
        assertEquals(0, bookings.count());
        assertEquals(2, tours.findById(tour.id).orElseThrow().availableSeats);
        http.perform(post("/api/bookings").with(customer("customer-one")).header("X-Demo-Payment", "APPROVED")
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        http.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
        http.perform(get("/api/bookings").with(customer("another-customer")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        http.perform(get("/api/bookings").with(customer("customer-one"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].paymentStatus").value("DEMO_PAID"));
        String reference = bookings.findAll().get(0).reference;
        http.perform(get("/api/bookings/{reference}", reference).with(customer("customer-one")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reference").value(reference));
        http.perform(get("/api/bookings/{reference}", reference)
                        .with(customer("another-customer")))
                .andExpect(status().isNotFound());
    }

    @Test
    void customerCanSignUpAndSignInWithBearerTokensAndRevokeThem() throws Exception {
        String signup = """
                {"name":"New Traveller","email":"local@example.com","password":"long-example-password"}
                """;
        var registration = http.perform(post("/api/signup").contentType(MediaType.APPLICATION_JSON).content(signup))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(cookie().doesNotExist("JSESSIONID")).andReturn();
        String first = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(registration.getResponse().getContentAsString()).get("accessToken").asText();
        assertNull(registration.getRequest().getSession(false));
        assertTrue(customers.findByEmail("local@example.com").orElseThrow().passwordHash.startsWith("{bcrypt}"));
        http.perform(get("/api/session").header("Authorization", "Bearer " + first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.signedIn").value(true)).andExpect(jsonPath("$.admin").value(false));
        http.perform(get("/api/bookings").header("Authorization", "Bearer " + first)).andExpect(status().isOk());
        http.perform(post("/api/logout").header("Authorization", "Bearer " + first)).andExpect(status().isNoContent());
        http.perform(get("/api/bookings").header("Authorization", "Bearer " + first))
                .andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"));
        String credentials = """
                {"email":"LOCAL@example.com","password":"long-example-password"}
                """;
        http.perform(post("/api/signin").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials.replace("long-example-password", "wrong-password")))
                .andExpect(status().isUnauthorized());
        var login = http.perform(post("/api/signin").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(status().isOk()).andReturn();
        String second = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(login.getResponse().getContentAsString()).get("accessToken").asText();
        assertNotEquals(first, second);
        http.perform(get("/api/session").header("Authorization", "Bearer " + second))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("local@example.com"));
        var stored = tokens.findAll().get(0);
        assertNotEquals(second, stored.digest);
        stored.expiresAt = java.time.Instant.now().minusSeconds(1);
        tokens.saveAndFlush(stored);
        http.perform(get("/api/bookings").header("Authorization", "Bearer " + second))
                .andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor customer(String subject) {
        var identity = new AccountIdentity(subject, "Demo Traveller", "demo@example.com");
        return authentication(org.springframework.security.authentication.UsernamePasswordAuthenticationToken
                .authenticated(identity, null, java.util.List.of()));
    }

    @Test
    void onlyAllowlistedAdminsCanPublishCatalogEntries() throws Exception {
        String path = "/api/admin/destinations";
        String body = """
                {"name":"Ahmedabad","region":"Gujarat","theme":"Heritage",
                 "photos":[{"src":"https://example.com/a.jpg","alt":"First photo"},
                           {"src":"https://example.com/b.jpg","alt":"Second photo"}]}
                """;
        var admin = customer("admin-account");
        http.perform(post(path).with(customer("customer-one")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        http.perform(post(path).with(admin).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        http.perform(put(path).with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("https://example.com", "http://example.com")))
                .andExpect(status().isBadRequest());
        http.perform(put(path).with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("Heritage", "City break")))
                .andExpect(status().isOk());
        http.perform(get("/api/destinations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].theme").value("City break"))
                .andExpect(jsonPath("$[0].photos[0].alt").value("First photo"))
                .andExpect(jsonPath("$[0].photos[1].alt").value("Second photo"));
        http.perform(post("/api/admin/tours").with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"City walk","destination":"Ahmedabad","description":"Explore Ahmedabad","price":3000,"days":1,"seats":10}
                                """))
                .andExpect(status().isCreated());
        http.perform(get("/api/tours").param("destination", "Ahmedabad"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
    }
}
