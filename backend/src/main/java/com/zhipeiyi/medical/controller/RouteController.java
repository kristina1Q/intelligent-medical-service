package com.zhipeiyi.medical.controller;

import com.zhipeiyi.medical.dto.ApiResponse;
import com.zhipeiyi.medical.dto.RouteDtos;
import com.zhipeiyi.medical.service.RouteEngineService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/routes")
public class RouteController {
    private final RouteEngineService routeEngineService;

    public RouteController(RouteEngineService routeEngineService) {
        this.routeEngineService = routeEngineService;
    }

    @PostMapping("/plan")
    public ApiResponse<RouteDtos.RoutePlanResult> plan(@RequestBody RouteDtos.RouteRequest req) {
        String from = (req.getFromNodeId() == null || req.getFromNodeId().isBlank()) ? "F1_LOBBY" : req.getFromNodeId();
        String to = (req.getToNodeId() == null || req.getToNodeId().isBlank()) ? "F2_R201" : req.getToNodeId();
        String label = null;
        if ("LOBBY_TO_CLINIC".equalsIgnoreCase(req.getRouteType())) {
            label = "就诊导航：大厅 → 医师诊室";
        } else if ("CLINIC_TO_PHARMACY".equalsIgnoreCase(req.getRouteType())) {
            label = "取药导航：医师诊室 → 1F 中心取药房";
        }
        return ApiResponse.ok(routeEngineService.planRoute(from, to, label));
    }
}
