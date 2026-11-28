package com.springmvc1.service;

import com.springmvc1.dto.OrderRequest;
import com.springmvc1.dto.OrderResponse;
import com.springmvc1.exception.OrderNotFoundException;
import com.springmvc1.model.Order;
import com.springmvc1.repository.OrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class OrderService {
    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }

    public Page<OrderResponse> findAll(String customerName, Pageable pageable) {
        Page<Order> orders = StringUtils.hasText(customerName)
                ? repository.findByCustomerNameContainingIgnoreCase(customerName.trim(), pageable)
                : repository.findAll(pageable);
        return orders.map(OrderResponse::from);
    }

    public OrderResponse findById(Long id) {
        return OrderResponse.from(getOrder(id));
    }

    @Transactional
    public OrderResponse create(OrderRequest request) {
        Order order = new Order(request.customerName().trim(), request.product().trim(),
                request.quantity(), request.price());
        return OrderResponse.from(repository.save(order));
    }

    @Transactional
    public OrderResponse update(Long id, OrderRequest request) {
        Order existing = getOrder(id);
        existing.update(request.customerName().trim(), request.product().trim(),
                request.quantity(), request.price());
        // flush so the @UpdateTimestamp value is reflected in the response
        return OrderResponse.from(repository.saveAndFlush(existing));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getOrder(id));
    }

    private Order getOrder(Long id) {
        return repository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
