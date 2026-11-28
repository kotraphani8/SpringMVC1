package com.springmvc1.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.springmvc1.dto.OrderRequest;
import com.springmvc1.model.Order;
import com.springmvc1.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.security.api-keys=test-key, second-key")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderControllerTest {
    private static final String API_KEY = "test-key";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private OrderRepository repository;

    @BeforeEach
    void clearDatabase() {
        repository.deleteAll();
    }

    @Test
    void createAndRetrieveOrder() throws Exception {
        OrderRequest request = new OrderRequest("Alice", "Book", 2, new BigDecimal("12.50"));

        MockHttpServletResponse response = mvc.perform(post("/api/orders").header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.customerName").value("Alice"))
                .andExpect(jsonPath("$.total").value(25.00))
                .andExpect(jsonPath("$.createdAt").exists())
                .andReturn().getResponse();

        long id = objectMapper.readTree(response.getContentAsString()).get("id").asLong();
        assertThat(response.getHeader("Location"), endsWith("/api/orders/" + id));
        mvc.perform(get("/api/orders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.product").value("Book"));
    }

    @Test
    void createIgnoresClientSuppliedId() throws Exception {
        String body = """
                {"id": 999, "customerName": "Alice", "product": "Book", "quantity": 1, "price": 5}
                """;

        mvc.perform(post("/api/orders").header("X-API-Key", API_KEY).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(not(999)));
    }

    @Test
    void rejectsInvalidOrderWithFieldErrors() throws Exception {
        OrderRequest invalid = new OrderRequest("", "", 0, new BigDecimal("-1.234"));

        mvc.perform(post("/api/orders").header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.customerName").exists())
                .andExpect(jsonPath("$.errors.product").exists())
                .andExpect(jsonPath("$.errors.quantity").exists())
                .andExpect(jsonPath("$.errors.price").exists());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mvc.perform(post("/api/orders").header("X-API-Key", API_KEY).contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request body is missing or malformed"));
    }

    @Test
    void rejectsNonNumericId() throws Exception {
        mvc.perform(get("/api/orders/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateChangesOrder() throws Exception {
        Order order = repository.save(new Order("Bob", "Pen", 1, new BigDecimal("1.25")));
        OrderRequest update = new OrderRequest("Bob", "Pencil", 4, new BigDecimal("0.50"));

        mvc.perform(put("/api/orders/{id}", order.getId()).header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.product").value("Pencil"))
                .andExpect(jsonPath("$.total").value(2.00));
    }

    @Test
    void updateMissingOrderReturnsNotFound() throws Exception {
        OrderRequest update = new OrderRequest("Bob", "Pencil", 4, new BigDecimal("0.50"));

        mvc.perform(put("/api/orders/{id}", 12345).header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Order not found: 12345"));
    }

    @Test
    void listSupportsPagingAndFiltering() throws Exception {
        repository.save(new Order("Alice", "Book", 1, new BigDecimal("10")));
        repository.save(new Order("alicia", "Pen", 1, new BigDecimal("1")));
        repository.save(new Order("Bob", "Mug", 1, new BigDecimal("5")));

        mvc.perform(get("/api/orders").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(3));

        mvc.perform(get("/api/orders").param("customerName", "ALI"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        Order order = repository.save(new Order("Bob", "Pen", 1, new BigDecimal("1.25")));

        mvc.perform(delete("/api/orders/{id}", order.getId()).header("X-API-Key", API_KEY))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/orders/{id}", order.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void readsDoNotNeedAKey() throws Exception {
        Order order = repository.save(new Order("Bob", "Pen", 1, new BigDecimal("1.25")));

        mvc.perform(get("/api/orders")).andExpect(status().isOk());
        mvc.perform(get("/api/orders/{id}", order.getId())).andExpect(status().isOk());
    }

    @Test
    void writesWithoutAKeyAreRejected() throws Exception {
        Order order = repository.save(new Order("Bob", "Pen", 1, new BigDecimal("1.25")));
        String body = objectMapper.writeValueAsString(new OrderRequest("Eve", "Hat", 1, new BigDecimal("9")));

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("A valid X-API-Key header is required"));
        mvc.perform(put("/api/orders/{id}", order.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/orders/{id}", order.getId()))
                .andExpect(status().isUnauthorized());

        // Nothing changed
        mvc.perform(get("/api/orders/{id}", order.getId()))
                .andExpect(jsonPath("$.customerName").value("Bob"));
    }

    @Test
    void writesWithAWrongKeyAreRejected() throws Exception {
        Order order = repository.save(new Order("Bob", "Pen", 1, new BigDecimal("1.25")));

        mvc.perform(delete("/api/orders/{id}", order.getId()).header("X-API-Key", "wrong-key"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/orders/{id}", order.getId()).header("X-API-Key", ""))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anyConfiguredKeyIsAccepted() throws Exception {
        Order order = repository.save(new Order("Bob", "Pen", 1, new BigDecimal("1.25")));

        mvc.perform(delete("/api/orders/{id}", order.getId()).header("X-API-Key", "second-key"))
                .andExpect(status().isNoContent());
    }
}
