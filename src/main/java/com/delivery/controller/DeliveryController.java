package com.delivery.controller;

import com.delivery.dto.DeliveryLocationRequest;
import com.delivery.dto.OrderResponse;
import com.delivery.service.DeliveryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/delivery")
@CrossOrigin(origins = "*")
@Slf4j
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping("/location")
    public ResponseEntity<OrderResponse> setDeliveryLocation(
            @RequestBody DeliveryLocationRequest request) {
        log.info("📱 POST /api/delivery/location → {}", request);
        try {
            OrderResponse response = deliveryService.acceptDeliveryLocation(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("❌ Error setting delivery location", e);
            OrderResponse error = new OrderResponse();
            error.setStatus("ERROR");
            error.setMessage(e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    @GetMapping("/status/{orderId}")
    public ResponseEntity<OrderResponse> getOrderStatus(
            @PathVariable Long orderId,
            @RequestParam String phoneId) {
        log.debug("📱 GET /api/delivery/status/{} phoneId={}", orderId, phoneId);
        try {
            OrderResponse response = deliveryService.getOrderStatus(orderId, phoneId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("❌ Error getting order status", e);
            OrderResponse error = new OrderResponse();
            error.setStatus("ERROR");
            error.setMessage(e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    // ✅ Endpoint nou — robotul oprește urmărirea și se întoarce la bază
    @PostMapping("/stop")
    public ResponseEntity<OrderResponse> stopFollowing(
            @RequestParam String phoneId) {
        log.info("📱 POST /api/delivery/stop → phoneId={}", phoneId);
        try {
            OrderResponse response = deliveryService.stopFollowing(phoneId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("❌ Error stopping", e);
            OrderResponse error = new OrderResponse();
            error.setStatus("ERROR");
            error.setMessage(e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}