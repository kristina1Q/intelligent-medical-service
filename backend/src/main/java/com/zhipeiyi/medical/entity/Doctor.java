package com.zhipeiyi.medical.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "doctors")
public class Doctor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(nullable = false, length = 64)
    private String title;

    @Column(name = "department_id", nullable = false)
    private Long departmentId;

    @Column(name = "department_name", nullable = false, length = 64)
    private String departmentName;

    @Column(name = "room_code", nullable = false, length = 32)
    private String roomCode;

    @Column(nullable = false)
    private Integer floor;

    @Column(name = "node_id", nullable = false, length = 64)
    private String nodeId;

    @Column(nullable = false, length = 512)
    private String specialty;

    @Column(length = 1000)
    private String bio;

    @Column(name = "consultation_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal consultationFee = BigDecimal.valueOf(15.00);

    @Column(nullable = false, length = 16)
    private String status = "IDLE"; // IDLE or BUSY

    @Column(name = "queue_count", nullable = false)
    private Integer queueCount = 0;

    @Column(name = "est_wait_min", nullable = false)
    private Integer estWaitMin = 3;

    @Column(name = "remain_slots", nullable = false)
    private Integer remainSlots = 15;

    @Column(nullable = false, precision = 3, scale = 1)
    private BigDecimal rating = BigDecimal.valueOf(4.9);

    @Column(name = "avatar_color", nullable = false, length = 16)
    private String avatarColor = "#0d9488";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public Integer getFloor() { return floor; }
    public void setFloor(Integer floor) { this.floor = floor; }
    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }
    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getQueueCount() { return queueCount; }
    public void setQueueCount(Integer queueCount) { this.queueCount = queueCount; }
    public Integer getEstWaitMin() { return estWaitMin; }
    public void setEstWaitMin(Integer estWaitMin) { this.estWaitMin = estWaitMin; }
    public Integer getRemainSlots() { return remainSlots; }
    public void setRemainSlots(Integer remainSlots) { this.remainSlots = remainSlots; }
    public BigDecimal getRating() { return rating; }
    public void setRating(BigDecimal rating) { this.rating = rating; }
    public String getAvatarColor() { return avatarColor; }
    public void setAvatarColor(String avatarColor) { this.avatarColor = avatarColor; }
}
