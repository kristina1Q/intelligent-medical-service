package com.zhipeiyi.medical.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "map_nodes")
public class MapNode {
    @Id
    @Column(name = "node_id", length = 64)
    private String nodeId;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(name = "room_code", length = 32)
    private String roomCode;

    @Column(nullable = false)
    private Integer floor;

    @Column(nullable = false)
    private Double x;

    @Column(nullable = false)
    private Double y;

    @Column(nullable = false)
    private Double z;

    @Column(nullable = false)
    private Double width = 4.0;

    @Column(nullable = false)
    private Double depth = 4.0;

    @Column(name = "node_type", nullable = false, length = 32)
    private String nodeType; // LOBBY, TRIAGE, BILLING, PHARMACY, CLINIC, LAB, IMAGING, ELEVATOR, STAIR, CORRIDOR, ER, LOUNGE

    @Column(name = "zone_color", nullable = false, length = 16)
    private String zoneColor = "#38bdf8";

    @Column(length = 255)
    private String description;

    public MapNode() {}

    public MapNode(String nodeId, String name, String roomCode, Integer floor,
                   Double x, Double y, Double z, Double width, Double depth,
                   String nodeType, String zoneColor, String description) {
        this.nodeId = nodeId;
        this.name = name;
        this.roomCode = roomCode;
        this.floor = floor;
        this.x = x;
        this.y = y;
        this.z = z;
        this.width = width;
        this.depth = depth;
        this.nodeType = nodeType;
        this.zoneColor = zoneColor;
        this.description = description;
    }

    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public Integer getFloor() { return floor; }
    public void setFloor(Integer floor) { this.floor = floor; }
    public Double getX() { return x; }
    public void setX(Double x) { this.x = x; }
    public Double getY() { return y; }
    public void setY(Double y) { this.y = y; }
    public Double getZ() { return z; }
    public void setZ(Double z) { this.z = z; }
    public Double getWidth() { return width; }
    public void setWidth(Double width) { this.width = width; }
    public Double getDepth() { return depth; }
    public void setDepth(Double depth) { this.depth = depth; }
    public String getNodeType() { return nodeType; }
    public void setNodeType(String nodeType) { this.nodeType = nodeType; }
    public String getZoneColor() { return zoneColor; }
    public void setZoneColor(String zoneColor) { this.zoneColor = zoneColor; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
