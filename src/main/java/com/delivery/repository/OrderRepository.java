package com.delivery.repository;

import com.delivery.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByPhoneIdAndStatus(String phoneId, String status);
    // Varianta sigura cand exista mai multe comenzi cu acelasi phoneId+status
    // (acumulate din teste): ia DOAR cea mai recenta -> fara "non-unique result".
    Optional<Order> findFirstByPhoneIdAndStatusOrderByCreatedAtDesc(String phoneId, String status);
    List<Order> findByStatus(String status);

    @Query("SELECT o FROM Order o WHERE o.phoneId = :phoneId ORDER BY o.createdAt DESC")
    List<Order> findAllByPhoneIdOrderByCreatedAtDesc(@Param("phoneId") String phoneId);

    default Optional<Order> findLatestByPhoneId(String phoneId) {
        List<Order> orders = findAllByPhoneIdOrderByCreatedAtDesc(phoneId);
        return orders.isEmpty() ? Optional.empty() : Optional.of(orders.get(0));
    }
}