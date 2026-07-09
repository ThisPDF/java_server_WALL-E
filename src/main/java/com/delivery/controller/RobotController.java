package com.delivery.controller;

import com.delivery.service.ROS2BridgeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * RobotController — puntea live dintre robot și aplicație.
 *
 *   POST /api/robot/status  ← robotul (delivery_manager.py) trimite poziția live (1 Hz)
 *   GET  /api/robot/status  → aplicația citește poziția live (poll 1 Hz)
 *
 * Statusul e ținut în memorie de ROS2BridgeService.
 */
@RestController
@RequestMapping("/api/robot")
@CrossOrigin(origins = "*")
@Slf4j
public class RobotController {

    private final ROS2BridgeService ros2Bridge;

    public RobotController(ROS2BridgeService ros2Bridge) {
        this.ros2Bridge = ros2Bridge;
    }

    /** Robotul trimite poziția/starea curentă aici. Body: {robotId, x, y, state} */
    @PostMapping("/status")
    public ResponseEntity<Map<String, Object>> updateStatus(@RequestBody Map<String, Object> body) {
        String robotId = body.getOrDefault("robotId", "robot_001").toString();
        Double x = toDouble(body.get("x"));
        Double y = toDouble(body.get("y"));
        String state = body.getOrDefault("state", "IDLE").toString();

        ros2Bridge.updateRobotStatus(robotId, x, y, state);

        Map<String, Object> resp = new HashMap<>();
        resp.put("ok", true);
        return ResponseEntity.ok(resp);
    }

    /** Aplicația cere poziția live. Răspuns: {robotId, x, y, state, timestamp} */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus(
            @RequestParam(defaultValue = "robot_001") String robotId) {
        ROS2BridgeService.RobotState st = ros2Bridge.getRobotStatus(robotId);

        Map<String, Object> resp = new HashMap<>();
        resp.put("robotId", robotId);
        resp.put("x", st.x);
        resp.put("y", st.y);
        resp.put("state", st.state);
        resp.put("timestamp", st.lastUpdate);
        return ResponseEntity.ok(resp);
    }

    // ── Harta SLAM ──────────────────────────────────────────────────────

    /** Robotul (map_uploader.py) incarca harta SLAM: PNG + metadata world frame. */
    @PostMapping("/map")
    public ResponseEntity<Map<String, Object>> uploadMap(@RequestBody Map<String, Object> body) {
        ROS2BridgeService.MapData m = new ROS2BridgeService.MapData();
        m.resolution = toDouble(body.get("resolution"));
        m.width = (int) Math.round(toDouble(body.get("width")));
        m.height = (int) Math.round(toDouble(body.get("height")));
        m.originX = toDouble(body.get("originX"));
        m.originY = toDouble(body.get("originY"));
        m.timestamp = toDouble(body.get("timestamp")).longValue();
        Object img = body.get("image");
        m.png = (img != null) ? Base64.getDecoder().decode(img.toString()) : null;

        ros2Bridge.updateMap(m);

        Map<String, Object> resp = new HashMap<>();
        resp.put("ok", true);
        resp.put("bytes", m.png != null ? m.png.length : 0);
        return ResponseEntity.ok(resp);
    }

    /** Aplicatia cere metadata hartii (usor, pentru polling). */
    @GetMapping("/map")
    public ResponseEntity<Map<String, Object>> getMapMeta() {
        ROS2BridgeService.MapData m = ros2Bridge.getMap();
        Map<String, Object> resp = new HashMap<>();
        if (m == null) {
            resp.put("hasMap", false);
            return ResponseEntity.ok(resp);
        }
        resp.put("hasMap", true);
        resp.put("resolution", m.resolution);
        resp.put("width", m.width);
        resp.put("height", m.height);
        resp.put("originX", m.originX);
        resp.put("originY", m.originY);
        resp.put("timestamp", m.timestamp);
        return ResponseEntity.ok(resp);
    }

    /** Aplicatia incarca imaginea PNG a hartii. */
    @GetMapping(value = "/map/image", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getMapImage() {
        ROS2BridgeService.MapData m = ros2Bridge.getMap();
        if (m == null || m.png == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(m.png);
    }

    private Double toDouble(Object o) {
        if (o == null) return 0.0;
        if (o instanceof Number) return ((Number) o).doubleValue();
        try {
            return Double.parseDouble(o.toString());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
