package com.zhipeiyi.medical.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "map_edges")
public class MapEdge {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "from_node_id", nullable = false, length = 64)
    private String fromNodeId;

    @Column(name = "to_node_id", nullable = false, length = 64)
    private String toNodeId;

    @Column(name = "distance_m", nullable = false)
    private Double distanceM;

    @Column(name = "edge_type", nullable = false, length = 32)
    private String edgeType = "CORRIDOR"; // CORRIDOR, ELEVATOR, STAIR

    @Column(name = "vertical_cost_sec", nullable = false)
    private Double verticalCostSec = 0.0;

    @Column(name = "is_open", nullable = false)
    private Boolean isOpen = true;

    public MapEdge() {}

    public MapEdge(String fromNodeId, String toNodeId, Double distanceM, String edgeType, Double verticalCostSec) {
        this.fromNodeId = fromNodeId;
        this.toNodeId = toNodeId;
        this.distanceM = distanceM;
        this.edgeType = edgeType;
        this.verticalCostSec = verticalCostSec;
        this.isOpen = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFromNodeId() { return fromNodeId; }
    public void setFromNodeId(String fromNodeId) { this.fromNodeId = fromNodeId; }
    public String getToNodeId() { return toNodeId; }
    public void setToNodeId(String toNodeId) { this.toNodeId = toNodeId; }
    public Double getDistanceM() { return distanceM; }
    public void setDistanceM(Double distanceM) { this.distanceM = distanceM; }
    public String getEdgeType() { return edgeType; }
    public void setEdgeType(String edgeType) { this.edgeType = edgeType; }
    public Double getVerticalCostSec() { return verticalCostSec; }
    public void setVerticalCostSec(Double verticalCostSec) { this.verticalCostSec = verticalCostSec; }
    public Boolean getIsOpen() { return isOpen; }
    public void setIsOpen(Boolean isOpen) { this.isOpen = isOpen; }
}
