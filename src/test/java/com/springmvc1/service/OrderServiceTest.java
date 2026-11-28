package com.springmvc1.service;

import com.springmvc1.dto.OrderRequest;
import com.springmvc1.dto.OrderResponse;
import com.springmvc1.exception.OrderNotFoundException;
import com.springmvc1.model.Order;
import com.springmvc1.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock
    private OrderRepository repository;

    @InjectMocks
    private OrderService service;

    @Test
    void createTrimsAndSavesOrder() {
        when(repository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = service.create(new OrderRequest("  Alice ", " Book ", 2, new BigDecimal("12.50")));

        ArgumentCaptor<Order> saved = ArgumentCaptor.forClass(Order.class);
        verify(repository).save(saved.capture());
        assertEquals("Alice", saved.getValue().getCustomerName());
        assertEquals("Book", response.product());
        assertEquals(0, new BigDecimal("25.00").compareTo(response.total()));
    }

    @Test
    void findByIdReturnsOrder() {
        Order order = new Order("Alice", "Book", 2, new BigDecimal("12.50"));
        when(repository.findById(1L)).thenReturn(Optional.of(order));

        assertEquals("Alice", service.findById(1L).customerName());
    }

    @Test
    void findByIdThrowsForMissingOrder() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> service.findById(99L));
    }

    @Test
    void updateAppliesChanges() {
        Order order = new Order("Alice", "Book", 2, new BigDecimal("12.50"));
        when(repository.findById(1L)).thenReturn(Optional.of(order));
        when(repository.saveAndFlush(order)).thenReturn(order);

        OrderResponse response = service.update(1L, new OrderRequest("Alice", "Magazine", 3, new BigDecimal("4.00")));

        assertEquals("Magazine", response.product());
        assertEquals(3, response.quantity());
    }

    @Test
    void deleteMissingOrderThrows() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> service.delete(5L));
        verify(repository, never()).delete(any());
    }
}
