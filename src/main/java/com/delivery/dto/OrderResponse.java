package com.delivery.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrderResponse {
    private Long orderId;
    private String status;
    private String message;
    private RobotPosition robotPosition;
    private String estimatedArrival;
    private Long eta;
    private Double robotX;
    private Double robotY;
    private Double targetX;
    private Double targetY;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RobotPosition {
        private Double x;
        private Double y;
    }
}