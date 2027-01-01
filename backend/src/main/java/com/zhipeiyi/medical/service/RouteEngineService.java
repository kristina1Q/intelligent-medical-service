package com.zhipeiyi.medical.service;

import com.zhipeiyi.medical.dto.RouteDtos;
import com.zhipeiyi.medical.entity.MapEdge;
import com.zhipeiyi.medical.entity.MapNode;
import com.zhipeiyi.medical.repository.MapEdgeRepository;
import com.zhipeiyi.medical.repository.MapNodeRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RouteEngineService {
    private final MapNodeRepository mapNodeRepository;
    private final MapEdgeRepository mapEdgeRepository;

    private static final double WALK_SPEED_MPS = 1.2;

    public RouteEngineService(MapNodeRepository mapNodeRepository, MapEdgeRepository mapEdgeRepository) {
        this.mapNodeRepository = mapNodeRepository;
        this.mapEdgeRepository = mapEdgeRepository;
    }

    public RouteDtos.RoutePlanResult planRoute(String fromNodeId, String toNodeId, String label) {
        List<MapNode> allNodes = mapNodeRepository.findAll();
        List<MapEdge> allEdges = mapEdgeRepository.findAll();

        Map<String, MapNode> nodeMap = new HashMap<>();
        for (MapNode n : allNodes) {
            nodeMap.put(n.getNodeId(), n);
        }

        if (!nodeMap.containsKey(fromNodeId)) {
            throw new IllegalArgumentException("起点位置不存在: " + fromNodeId);
        }
        if (!nodeMap.containsKey(toNodeId)) {
            throw new IllegalArgumentException("终点位置不存在: " + toNodeId);
        }

        Map<String, List<AdjEdge>> graph = new HashMap<>();
        for (MapEdge e : allEdges) {
            if (Boolean.FALSE.equals(e.getIsOpen())) continue;
            double timeCost = (e.getDistanceM() / WALK_SPEED_MPS) + e.getVerticalCostSec();
            graph.computeIfAbsent(e.getFromNodeId(), k -> new ArrayList<>())
                    .add(new AdjEdge(e.getToNodeId(), e.getDistanceM(), timeCost, e.getEdgeType()));
            graph.computeIfAbsent(e.getToNodeId(), k -> new ArrayList<>())
                    .add(new AdjEdge(e.getFromNodeId(), e.getDistanceM(), timeCost, e.getEdgeType()));
        }

        // 3D multi-floor A* search
        MapNode goal = nodeMap.get(toNodeId);
        Map<String, Double> gScore = new HashMap<>();
        Map<String, String> cameFrom = new HashMap<>();
        Map<String, AdjEdge> edgeUsed = new HashMap<>();

        PriorityQueue<String> openSet = new PriorityQueue<>(Comparator.comparingDouble(
                id -> gScore.getOrDefault(id, Double.POSITIVE_INFINITY) + heuristic(nodeMap.get(id), goal)
        ));

        gScore.put(fromNodeId, 0.0);
        openSet.add(fromNodeId);
        Set<String> closed = new HashSet<>();

        while (!openSet.isEmpty()) {
            String current = openSet.poll();
            if (current.equals(toNodeId)) {
                break;
            }
            if (!closed.add(current)) continue;

            for (AdjEdge adj : graph.getOrDefault(current, List.of())) {
                double tentative = gScore.get(current) + adj.timeCost;
                if (tentative < gScore.getOrDefault(adj.targetId, Double.POSITIVE_INFINITY)) {
                    cameFrom.put(adj.targetId, current);
                    edgeUsed.put(adj.targetId, adj);
                    gScore.put(adj.targetId, tentative);
                    openSet.add(adj.targetId);
                }
            }
        }

        if (!fromNodeId.equals(toNodeId) && !cameFrom.containsKey(toNodeId)) {
            throw new IllegalStateException("无法规划从 " + fromNodeId + " 到 " + toNodeId + " 的可行路线");
        }

        List<String> pathIds = new ArrayList<>();
        String cur = toNodeId;
        while (cur != null) {
            pathIds.add(cur);
            cur = cameFrom.get(cur);
        }
        Collections.reverse(pathIds);

        List<MapNode> pathNodes = new ArrayList<>();
        LinkedHashSet<Integer> floors = new LinkedHashSet<>();
        double totalDistance = 0.0;
        double totalTimeSec = 0.0;

        for (int i = 0; i < pathIds.size(); i++) {
            MapNode node = nodeMap.get(pathIds.get(i));
            pathNodes.add(node);
            floors.add(node.getFloor());
            if (i > 0) {
                AdjEdge used = edgeUsed.get(pathIds.get(i));
                if (used != null) {
                    totalDistance += used.distanceM;
                    totalTimeSec += used.timeCost;
                }
            }
        }

        List<RouteDtos.RouteStep> steps = buildReadableSteps(pathNodes, edgeUsed);

        RouteDtos.RoutePlanResult result = new RouteDtos.RoutePlanResult();
        result.setFromNodeId(fromNodeId);
        result.setFromName(nodeMap.get(fromNodeId).getName());
        result.setToNodeId(toNodeId);
        result.setToName(nodeMap.get(toNodeId).getName());
        result.setRouteLabel(label != null && !label.isBlank()
                ? label
                : nodeMap.get(fromNodeId).getName() + " → " + nodeMap.get(toNodeId).getName());
        result.setTotalDistanceM(Math.round(totalDistance * 10.0) / 10.0);
        result.setEstimatedWalkSec(Math.max(15, (int) Math.round(totalTimeSec)));
        result.setInvolvedFloors(new ArrayList<>(floors));
        result.setPathNodes(pathNodes);
        result.setSteps(steps);
        return result;
    }

    private double heuristic(MapNode a, MapNode b) {
        double horiz = (Math.abs(a.getX() - b.getX()) + Math.abs(a.getZ() - b.getZ())) / WALK_SPEED_MPS;
        double vert = Math.abs(a.getFloor() - b.getFloor()) * 20.0;
        return horiz + vert;
    }

    private List<RouteDtos.RouteStep> buildReadableSteps(List<MapNode> nodes, Map<String, AdjEdge> edgeUsed) {
        List<RouteDtos.RouteStep> steps = new ArrayList<>();
        if (nodes.isEmpty()) return steps;

        int idx = 1;
        MapNode first = nodes.get(0);
        steps.add(new RouteDtos.RouteStep(idx++, first.getFloor(),
                "从【" + first.getName() + "】(" + first.getFloor() + "F) 出发",
                first.getNodeId(), first.getName(), "START", 0));

        for (int i = 1; i < nodes.size(); i++) {
            MapNode prev = nodes.get(i - 1);
            MapNode curr = nodes.get(i);
            AdjEdge edge = edgeUsed.get(curr.getNodeId());
            double dist = edge != null ? edge.distanceM : 0;
            String edgeType = edge != null ? edge.edgeType : "CORRIDOR";

            if ("ELEVATOR".equals(edgeType)) {
                boolean up = curr.getFloor() > prev.getFloor();
                steps.add(new RouteDtos.RouteStep(idx++, curr.getFloor(),
                        "乘坐主电梯" + (up ? "上行" : "下行") + "至 " + curr.getFloor() + "F 电梯厅",
                        curr.getNodeId(), curr.getName(), up ? "ELEVATOR_UP" : "ELEVATOR_DOWN", dist));
            } else if ("STAIR".equals(edgeType)) {
                boolean up = curr.getFloor() > prev.getFloor();
                steps.add(new RouteDtos.RouteStep(idx++, curr.getFloor(),
                        "沿东侧楼梯" + (up ? "上楼" : "下楼") + "至 " + curr.getFloor() + "F",
                        curr.getNodeId(), curr.getName(), "STAIR", dist));
            } else if (i == nodes.size() - 1) {
                steps.add(new RouteDtos.RouteStep(idx++, curr.getFloor(),
                        "步行约 " + Math.round(dist) + " 米，到达目的地【" + curr.getName() + "】",
                        curr.getNodeId(), curr.getName(), "ARRIVE", dist));
            } else {
                String dir = directionText(prev, curr);
                if (!"CORRIDOR".equals(curr.getNodeType()) || i == 1 || !curr.getFloor().equals(nodes.get(Math.min(i + 1, nodes.size() - 1)).getFloor())) {
                    steps.add(new RouteDtos.RouteStep(idx++, curr.getFloor(),
                            dir + "步行约 " + Math.round(dist) + " 米，经过【" + curr.getName() + "】",
                            curr.getNodeId(), curr.getName(), "WALK", dist));
                }
            }
        }
        return steps;
    }

    private String directionText(MapNode prev, MapNode curr) {
        double dx = curr.getX() - prev.getX();
        double dz = curr.getZ() - prev.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx > 0 ? "沿走廊向东（右侧）" : "沿走廊向西（左侧）";
        }
        return dz < 0 ? "向前（北侧）" : "向南侧";
    }

    private record AdjEdge(String targetId, double distanceM, double timeCost, String edgeType) {}
}
