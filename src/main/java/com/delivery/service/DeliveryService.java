package com.delivery.service;

import com.delivery.dto.DeliveryLocationRequest;
import com.delivery.dto.OrderResponse;
import com.delivery.entity.Order;
import com.delivery.repository.OrderRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class DeliveryService {

    private final OrderRepository orderRepository;
    private final ROS2BridgeService ros2Bridge;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Fișierele prin care comunicăm cu robotul Python
    private static final String TARGET_FILE = "/tmp/delivery_target.json";
    private static final String STOP_FILE   = "/tmp/delivery_stop.json";

    // Stația de docking (spawn robot) în world frame.
    // TREBUIE să fie aceeași ca SPAWN_X/SPAWN_Y din delivery_manager.py.
    private static final double DOCK_X = 0.0;
    private static final double DOCK_Y = -11.2;
    private static final double ARRIVAL_THRESHOLD = 0.6; // metri

    public DeliveryService(OrderRepository orderRepository, ROS2BridgeService ros2Bridge) {
        this.orderRepository = orderRepository;
        this.ros2Bridge = ros2Bridge;
    }

    // ── Scriere fișiere ────────────────────────────────────────────────

    private void writeTargetFile(double x, double y) {
        try {
            Map<String, Object> msg = new HashMap<>();
            msg.put("x", x);
            msg.put("y", y);
            msg.put("timestamp", System.currentTimeMillis());
            msg.put("consumed", false);
            Files.writeString(Path.of(TARGET_FILE), objectMapper.writeValueAsString(msg));
            log.info("📄 Target file scris: ({}, {})", x, y);
        } catch (Exception e) {
            log.error("❌ Error writing target file", e);
        }
    }

    private void writeStopFile() {
        try {
            Map<String, Object> msg = new HashMap<>();
            msg.put("timestamp", System.currentTimeMillis());
            msg.put("consumed", false);
            Files.writeString(Path.of(STOP_FILE), objectMapper.writeValueAsString(msg));
            log.info("📄 Stop file scris");
        } catch (Exception e) {
            log.error("❌ Error writing stop file", e);
        }
    }

    // ── Cheamă robotul la locație ──────────────────────────────────────

    public OrderResponse acceptDeliveryLocation(DeliveryLocationRequest request) {
        log.info("📍 Locație primită: phoneId={}, x={}, y={}",
                request.getPhoneId(), request.getTargetX(), request.getTargetY());

        Order order = new Order();
        order.setPhoneId(request.getPhoneId());
        order.setTargetX(request.getTargetX());
        order.setTargetY(request.getTargetY());
        order.setStatus("APPROACHING");
        order = orderRepository.save(order);
        log.info("💾 Order salvat id={}", order.getId());

        // ✅ Scrie fișierul — robotul Python îl citește și pornește navigarea
        writeTargetFile(request.getTargetX(), request.getTargetY());

        var robotStatus = ros2Bridge.getRobotStatus("robot_001");
        long eta = ros2Bridge.calculateETA(
                robotStatus.x, robotStatus.y,
                request.getTargetX(), request.getTargetY());

        OrderResponse response = new OrderResponse();
        response.setOrderId(order.getId());
        response.setStatus("ACCEPTED");
        response.setMessage("Robotul vine la tine!");
        response.setRobotPosition(new OrderResponse.RobotPosition(robotStatus.x, robotStatus.y));
        response.setEstimatedArrival(eta + "s");
        response.setEta(eta);
        response.setRobotX(robotStatus.x);
        response.setRobotY(robotStatus.y);
        return response;
    }

    // ── Oprește urmărirea și trimite robotul înapoi ────────────────────

    public OrderResponse stopFollowing(String phoneId) {
        log.info("🛑 Stop following pentru phoneId={}", phoneId);

        var order = orderRepository.findFirstByPhoneIdAndStatusOrderByCreatedAtDesc(phoneId, "WAITING")
                .or(() -> orderRepository.findFirstByPhoneIdAndStatusOrderByCreatedAtDesc(phoneId, "APPROACHING"))
                .orElse(null);

        if (order != null) {
            order.setStatus("RETURNING");
            orderRepository.save(order);
        }

        // ✅ Scrie fișierul de stop — robotul Python oprește human_follower
        writeStopFile();

        var robotStatus = ros2Bridge.getRobotStatus("robot_001");
        long eta = ros2Bridge.calculateETA(robotStatus.x, robotStatus.y, DOCK_X, DOCK_Y);

        OrderResponse response = new OrderResponse();
        response.setStatus("RETURNING_TO_BASE");
        response.setMessage("Robotul se întoarce la bază");
        response.setEta(eta);
        response.setEstimatedArrival(eta + "s");
        if (order != null) response.setOrderId(order.getId());
        return response;
    }

    // ── Polling status ─────────────────────────────────────────────────

    public OrderResponse getOrderStatus(Long orderId, String phoneId) {
        var order = orderRepository.findById(orderId).orElse(null);

        if (order == null) {
            OrderResponse response = new OrderResponse();
            response.setStatus("ERROR");
            response.setMessage("Order not found: " + orderId);
            return response;
        }

        var robotStatus = ros2Bridge.getRobotStatus("robot_001");

        // APPROACHING → WAITING dacă robotul e aproape de target
        if ("APPROACHING".equals(order.getStatus())) {
            double distToTarget = Math.hypot(
                    robotStatus.x - order.getTargetX(),
                    robotStatus.y - order.getTargetY());
            if (distToTarget < ARRIVAL_THRESHOLD) {
                order.setStatus("WAITING");
                orderRepository.save(order);
                log.info("🎯 Order {} → WAITING", orderId);
            }
        }

        // RETURNING → COMPLETED dacă robotul e aproape de bază
        if ("RETURNING".equals(order.getStatus())) {
            double distToBase = Math.hypot(robotStatus.x - DOCK_X, robotStatus.y - DOCK_Y);
            if (distToBase < ARRIVAL_THRESHOLD) {
                order.setStatus("COMPLETED");
                order.setCompletedAt(LocalDateTime.now());
                orderRepository.save(order);
                log.info("✅ Order {} → COMPLETED", orderId);
            }
        }

        long eta = 0;
        if ("APPROACHING".equals(order.getStatus())) {
            eta = ros2Bridge.calculateETA(
                    robotStatus.x, robotStatus.y,
                    order.getTargetX(), order.getTargetY());
        } else if ("RETURNING".equals(order.getStatus())) {
            eta = ros2Bridge.calculateETA(robotStatus.x, robotStatus.y, DOCK_X, DOCK_Y);
        }

        OrderResponse response = new OrderResponse();
        response.setOrderId(order.getId());
        response.setStatus(order.getStatus());
        response.setRobotPosition(new OrderResponse.RobotPosition(robotStatus.x, robotStatus.y));
        response.setRobotX(robotStatus.x);
        response.setRobotY(robotStatus.y);
        response.setTargetX(order.getTargetX());
        response.setTargetY(order.getTargetY());
        response.setEta(eta);
        response.setEstimatedArrival(eta + "s");
        return response;
    }

    public void completeOrder(Long orderId) {
        var order = orderRepository.findById(orderId).orElse(null);
        if (order != null) {
            order.setStatus("COMPLETED");
            order.setCompletedAt(LocalDateTime.now());
            orderRepository.save(order);
            log.info("✅ Order {} marcat COMPLETED", orderId);
        }
    }
}