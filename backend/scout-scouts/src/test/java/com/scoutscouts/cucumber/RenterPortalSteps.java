package com.scoutscouts.cucumber;

import io.cucumber.java.Before;
import io.cucumber.java.en.*;

import org.assertj.core.api.Assertions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

public class RenterPortalSteps {

    private static final String API = "/api";
    private static final String PASSWORD = "password123";

    @Autowired
    private TestRestTemplate restTemplate;

    private String runSuffix;

    private Long ownerId;
    private Long renterId;
    private Long categoryId;
    private Long itemId;
    private Long rentalId;

    private ResponseEntity<Object> itemDetailsResponse;
    private ResponseEntity<Object> itemReviewsResponse;

    @Before
    public void beforeScenario() {
        runSuffix = UUID.randomUUID().toString().substring(0, 8);
        ownerId = null;
        renterId = null;
        categoryId = null;
        itemId = null;
        rentalId = null;
        itemDetailsResponse = null;
        itemReviewsResponse = null;
    }

    // -----------------------------
    // Helpers
    // -----------------------------

    private HttpHeaders headersForUser(Long userId) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        if (userId != null) h.set("X-User-Id", String.valueOf(userId));
        return h;
    }

    private Map<?, ?> asMap(Object body, String context) {
        if (body instanceof Map<?, ?> m) return m;
        Assertions.fail("%s: Expected response body to be a JSON object (Map), but was %s",
                context, body == null ? "null" : body.getClass().getName());
        return Map.of(); // unreachable
    }

    private List<?> asList(Object body, String context) {
        if (body instanceof List<?> l) return l;
        Assertions.fail("%s: Expected response body to be a JSON array (List), but was %s",
                context, body == null ? "null" : body.getClass().getName());
        return List.of(); // unreachable
    }

    private Long toLongId(Object raw, String fieldName) {
        assertThat(raw)
                .as("Expected '%s' to be present and non-null", fieldName)
                .isNotNull();

        if (raw instanceof Number n) {
            return n.longValue();
        }

        String s = String.valueOf(raw).trim();
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            Assertions.fail("Expected '%s' to be a numeric id, but was '%s' (type=%s)",
                    fieldName, s, raw.getClass().getName());
            return null; // unreachable
        }
    }

    private Long registerUser(String fullName, String role) {
        String email = role.toLowerCase() + "_" + runSuffix + "@test.com";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", fullName);
        body.put("email", email);
        body.put("password", PASSWORD);
        body.put("role", role);
        body.put("adminCode", null);

        ResponseEntity<Object> res = restTemplate.postForEntity(API + "/auth/register", body, Object.class);
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();

        Map<?, ?> root = asMap(res.getBody(), "registerUser");
        Object userObj = root.get("user");
        Map<?, ?> user = asMap(userObj, "registerUser.user");
        return toLongId(user.get("id"), "user.id");
    }

    private Long createCategoryAlways() {
        String categoryName = "Category-" + runSuffix;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", categoryName);

        ResponseEntity<Object> res = restTemplate.postForEntity(API + "/categories", body, Object.class);
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();

        Map<?, ?> root = asMap(res.getBody(), "createCategoryAlways");
        return toLongId(root.get("id"), "category.id");
    }

    private Long createItemAsOwner(String itemName) {
        if (ownerId == null) ownerId = registerUser("Owner " + runSuffix, "OWNER");
        if (categoryId == null) categoryId = createCategoryAlways();

        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = start.plusDays(7);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", itemName + " " + runSuffix);
        body.put("description", "Test item description");
        body.put("location", "Lisbon");
        body.put("condition", "Good");
        body.put("pricePerDay", new BigDecimal("25.00"));
        body.put("categoryId", categoryId);
        body.put("visible", true);
        body.put("status", "AVAILABLE");

        // Backend requires at least one image; we don't assert on it.
        body.put("imageUrls", List.of("https://example.com/test-image.jpg"));

        List<Map<String, Object>> periods = new ArrayList<>();
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("startDate", start.toString());
        p.put("endDate", end.toString());
        periods.add(p);
        body.put("availabilityPeriods", periods);

        HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headersForUser(ownerId));
        ResponseEntity<Object> res = restTemplate.exchange(API + "/items", HttpMethod.POST, req, Object.class);

        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();

        Map<?, ?> root = asMap(res.getBody(), "createItemAsOwner");
        return toLongId(root.get("id"), "item.id");
    }

    private List<String> readWishlistIds(Long userId) {
        HttpEntity<Void> req = new HttpEntity<>(headersForUser(userId));
        ResponseEntity<Object> res = restTemplate.exchange(API + "/wishlist/" + userId, HttpMethod.GET, req, Object.class);
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();

        Object body = res.getBody();
        if (body == null) return List.of();

        // can be: [ "1", "2" ] OR { "itemIds": [...] }
        if (body instanceof List<?> list) {
            List<String> ids = new ArrayList<>();
            for (Object o : list) ids.add(String.valueOf(o));
            return ids;
        }

        if (body instanceof Map<?, ?> map) {
            Object itemIds = map.get("itemIds");
            if (itemIds instanceof List<?> list) {
                List<String> ids = new ArrayList<>();
                for (Object o : list) ids.add(String.valueOf(o));
                return ids;
            }
        }

        return List.of();
    }

    // -----------------------------
    // Steps
    // -----------------------------

    @Given("an owner has listed an item {string}")
    public void an_owner_has_listed_an_item(String name) {
        ownerId = registerUser("Owner " + runSuffix, "OWNER");
        renterId = registerUser("Renter " + runSuffix, "RENTER");

        categoryId = createCategoryAlways();
        itemId = createItemAsOwner(name);

        assertThat(itemId).isNotNull();
    }

    @When("I fetch the item details")
    public void i_fetch_the_item_details() {
        itemDetailsResponse = restTemplate.getForEntity(API + "/items/" + itemId, Object.class);
    }

    @Then("I should see the item details")
    public void i_should_see_the_item_details() {
        assertThat(itemDetailsResponse.getStatusCode().is2xxSuccessful()).isTrue();

        Map<?, ?> body = asMap(itemDetailsResponse.getBody(), "itemDetails");
        assertThat(body.get("id")).isNotNull();
        assertThat(String.valueOf(body.get("name"))).contains(runSuffix);
        assertThat(body.get("pricePerDay")).isNotNull();
        assertThat(body.get("ownerId")).isNotNull();
    }

    @Then("I should be able to fetch the item reviews")
    public void i_should_be_able_to_fetch_the_item_reviews() {
        itemReviewsResponse = restTemplate.getForEntity(API + "/reviews/item/" + itemId, Object.class);
        assertThat(itemReviewsResponse.getStatusCode().is2xxSuccessful()).isTrue();

        // Reviews endpoint should return a JSON array (possibly empty)
        List<?> reviews = asList(itemReviewsResponse.getBody(), "itemReviews");
        assertThat(reviews).isNotNull();
    }

    @Given("I am logged in as a renter")
    public void i_am_logged_in_as_a_renter() {
        if (renterId == null) renterId = registerUser("Renter " + runSuffix, "RENTER");
        assertThat(renterId).isNotNull();
    }

    @When("I add the item to my wishlist")
    public void i_add_the_item_to_my_wishlist() {
        HttpEntity<Void> req = new HttpEntity<>(headersForUser(renterId));
        ResponseEntity<Void> res = restTemplate.exchange(
                API + "/wishlist/" + renterId + "/" + itemId,
                HttpMethod.POST,
                req,
                Void.class
        );
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Then("my wishlist should contain the item")
    public void my_wishlist_should_contain_the_item() {
        List<String> ids = readWishlistIds(renterId);
        assertThat(ids).contains(String.valueOf(itemId));
    }

    @When("I remove the item from my wishlist")
    public void i_remove_the_item_from_my_wishlist() {
        HttpEntity<Void> req = new HttpEntity<>(headersForUser(renterId));
        ResponseEntity<Void> res = restTemplate.exchange(
                API + "/wishlist/" + renterId + "/" + itemId,
                HttpMethod.DELETE,
                req,
                Void.class
        );
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Then("my wishlist should not contain the item")
    public void my_wishlist_should_not_contain_the_item() {
        List<String> ids = readWishlistIds(renterId);

        // Sonar java:S5841 wants an explicit emptiness check when using certain predicates.
        if (ids.isEmpty()) {
            assertThat(ids).isEmpty();
        } else {
            assertThat(ids).isNotEmpty();
            assertThat(ids).doesNotContain(String.valueOf(itemId));
        }
    }

    @Given("the item is available for the next 3 days")
    public void the_item_is_available_for_the_next_3_days() {
        HttpEntity<Void> req = new HttpEntity<>(headersForUser(renterId));
        ResponseEntity<Object> res = restTemplate.exchange(
                API + "/items/" + itemId + "/availability",
                HttpMethod.GET,
                req,
                Object.class
        );
        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @When("I request a rental for the next 3 days")
    public void i_request_a_rental_for_the_next_3_days() {
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = start.plusDays(3);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("itemId", itemId);
        body.put("startDate", start.toString());
        body.put("endDate", end.toString());
        body.put("notes", "Cucumber rental request");
        body.put("cardNumber", "4111111111111111");
        body.put("cardExpiry", "12/30");
        body.put("cardCvc", "123");

        HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headersForUser(renterId));
        ResponseEntity<Object> res = restTemplate.exchange(API + "/rentals", HttpMethod.POST, req, Object.class);

        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();

        Map<?, ?> root = asMap(res.getBody(), "createRental");
        rentalId = toLongId(root.get("id"), "rental.id");
    }

    @Then("I should see the rental in my renter rentals list")
    public void i_should_see_the_rental_in_my_renter_rentals_list() {
        HttpEntity<Void> req = new HttpEntity<>(headersForUser(renterId));
        ResponseEntity<Object> res = restTemplate.exchange(API + "/rentals/renter", HttpMethod.GET, req, Object.class);

        assertThat(res.getStatusCode().is2xxSuccessful()).isTrue();

        List<?> rentals = asList(res.getBody(), "renterRentals");
        boolean found = false;

        for (Object o : rentals) {
            if (o instanceof Map<?, ?> m) {
                Object idObj = m.get("id");
                if (idObj != null && String.valueOf(idObj).equals(String.valueOf(rentalId))) {
                    found = true;
                    break;
                }
            }
        }

        assertThat(found).isTrue();
    }
}
