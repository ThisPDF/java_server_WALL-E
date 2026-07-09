package com.delivery.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.File;
import java.io.FileWriter;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class ROS2BridgeService {

    @Value("${ros2.target-location-topic:/target_location}")
    private String targetLocationTopic;

    @Value("${ros2.robot-status-topic:/robot_status}")
    private String robotStatusTopic;

    // ✅ Fișierul unde serverul scrie target-ul, iar robotul îl citește
    @Value("${ros2.target-file:/tmp/delivery_target.json}")
    private String targetFilePath;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public static class RobotState {
        public Double x = 0.0;
        public Double y = 0.0;
        public String state = "APPROACH";
        public Long lastUpdate = System.currentTimeMillis();
    }

    private final ConcurrentHashMap<String, RobotState> robotStates = new ConcurrentHashMap<>();

    /**
     * ✅ Scrie target-ul într-un fișier JSON pe care robotul îl citește
     */
    public void publishTargetLocation(Double targetX, Double targetY) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("x", targetX);
            message.put("y", targetY);
            message.put("timestamp", System.currentTimeMillis());
            message.put("consumed", false);

            String jsonMsg = objectMapper.writeValueAsString(message);

            // Scrie în fișier
            File file = new File(targetFilePath);
            file.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(file)) {
                writer.write(jsonMsg);
            }

            log.info("🤖 [ROS2-BRIDGE] TARGET scris în fișier: {} → {}", targetFilePath, jsonMsg);

        } catch (Exception e) {
            log.error("❌ Error writing target file", e);
        }
    }

    public void updateRobotStatus(String robotId, Double x, Double y, String state) {
        RobotState robot = robotStates.getOrDefault(robotId, new RobotState());
        robot.x = x;
        robot.y = y;
        robot.state = state;
        robot.lastUpdate = System.currentTimeMillis();
        robotStates.put(robotId, robot);
        log.debug("🔄 [ROS2-BRIDGE] UPDATE robot_status: id={}, x={}, y={}, state={}",
                robotId, x, y, state);
    }

    public RobotState getRobotStatus(String robotId) {
        return robotStates.getOrDefault(robotId, new RobotState());
    }

    // ── Harta SLAM (ultima primita de la robot) ──────────────────────────
    public static class MapData {
        public double resolution;
        public int width;
        public int height;
        public double originX;   // coltul stanga-jos al gridului, in WORLD frame
        public double originY;
        public long timestamp;
        public byte[] png;       // imaginea PNG decodata
    }

    private volatile MapData latestMap = null;

    public void updateMap(MapData m) {
        this.latestMap = m;
    }

    public MapData getMap() {
        return this.latestMap;
    }

    public long calculateETA(Double robotX, Double robotY, Double targetX, Double targetY) {
        double distance = Math.hypot(targetX - robotX, targetY - robotY);
        double avgSpeed = 0.8;
        long seconds = Math.round(distance / avgSpeed);
        return Math.max(1, seconds);
    }
}