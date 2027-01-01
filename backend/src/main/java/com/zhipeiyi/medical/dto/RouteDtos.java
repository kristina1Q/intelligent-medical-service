package com.zhipeiyi.medical.dto;

import com.zhipeiyi.medical.entity.MapNode;
import java.util.List;

public class RouteDtos {
    public static class RouteRequest {
        private String fromNodeId;
        private String toNodeId;
        private String routeType; // LOBBY_TO_CLINIC, CLINIC_TO_PHARMACY, CUSTOM

        public String getFromNodeId() { return fromNodeId; }
        public void setFromNodeId(String fromNodeId) { this.fromNodeId = fromNodeId; }
        public String getToNodeId() { return toNodeId; }
        public void setToNodeId(String toNodeId) { this.toNodeId = toNodeId; }
        public String getRouteType() { return routeType; }
        public void setRouteType(String routeType) { this.routeType = routeType; }
    }

    public static class RouteStep {
        private int stepIndex;
        private int floor;
        private String instruction;
        private String nodeId;
        private String nodeName;
        private String actionType; // START, WALK, ELEVATOR_UP, ELEVATOR_DOWN, STAIR, ARRIVE
        private double distanceM;

        public RouteStep(int stepIndex, int floor, String instruction, String nodeId, String nodeName, String actionType, double distanceM) {
            this.stepIndex = stepIndex;
            this.floor = floor;
            this.instruction = instruction;
            this.nodeId = nodeId;
            this.nodeName = nodeName;
            this.actionType = actionType;
            this.distanceM = distanceM;
        }

        public int getStepIndex() { return stepIndex; }
        public int getFloor() { return floor; }
        public String getInstruction() { return instruction; }
        public String getNodeId() { return nodeId; }
        public String getNodeName() { return nodeName; }
        public String getActionType() { return actionType; }
        public double getDistanceM() { return distanceM; }
    }

    public static class RoutePlanResult {
        private String fromNodeId;
        private String fromName;
        private String toNodeId;
        private String toName;
        private String routeLabel;
        private double totalDistanceM;
        private int estimatedWalkSec;
        private List<Integer> involvedFloors;
        private List<MapNode> pathNodes;
        private List<RouteStep> steps;

        public String getFromNodeId() { return fromNodeId; }
        public void setFromNodeId(String fromNodeId) { this.fromNodeId = fromNodeId; }
        public String getFromName() { return fromName; }
        public void setFromName(String fromName) { this.fromName = fromName; }
        public String getToNodeId() { return toNodeId; }
        public void setToNodeId(String toNodeId) { this.toNodeId = toNodeId; }
        public String getToName() { return toName; }
        public void setToName(String toName) { this.toName = toName; }
        public String getRouteLabel() { return routeLabel; }
        public void setRouteLabel(String routeLabel) { this.routeLabel = routeLabel; }
        public double getTotalDistanceM() { return totalDistanceM; }
        public void setTotalDistanceM(double totalDistanceM) { this.totalDistanceM = totalDistanceM; }
        public int getEstimatedWalkSec() { return estimatedWalkSec; }
        public void setEstimatedWalkSec(int estimatedWalkSec) { this.estimatedWalkSec = estimatedWalkSec; }
        public List<Integer> getInvolvedFloors() { return involvedFloors; }
        public void setInvolvedFloors(List<Integer> involvedFloors) { this.involvedFloors = involvedFloors; }
        public List<MapNode> getPathNodes() { return pathNodes; }
        public void setPathNodes(List<MapNode> pathNodes) { this.pathNodes = pathNodes; }
        public List<RouteStep> getSteps() { return steps; }
        public void setSteps(List<RouteStep> steps) { this.steps = steps; }
    }
}
