package com.zhipeiyi.medical.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "visit_orders")
public class VisitOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, unique = true, length = 64)
    private String orderNo;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "doctor_id", nullable = false)
    private Long doctorId;

    @Column(name = "doctor_name", nullable = false, length = 64)
    private String doctorName;

    @Column(name = "department_name", nullable = false, length = 64)
    private String departmentName;

    @Column(name = "room_code", nullable = false, length = 32)
    private String roomCode;

    @Column(name = "clinic_node_id", nullable = false, length = 64)
    private String clinicNodeId;

    @Column(name = "symptom_summary", length = 512)
    private String symptomSummary;

    @Column(name = "reg_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal regFee = BigDecimal.valueOf(15.00);

    @Column(name = "reg_pay_status", nullable = false, length = 16)
    private String regPayStatus = "PAID";

    @Column(name = "fsm_state", nullable = false, length = 32)
    private String fsmState = "REGISTERED"; // REGISTERED, PHARMACY_READY, PAID_COMPLETED

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }
    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public String getClinicNodeId() { return clinicNodeId; }
    public void setClinicNodeId(String clinicNodeId) { this.clinicNodeId = clinicNodeId; }
    public String getSymptomSummary() { return symptomSummary; }
    public void setSymptomSummary(String symptomSummary) { this.symptomSummary = symptomSummary; }
    public BigDecimal getRegFee() { return regFee; }
    public void setRegFee(BigDecimal regFee) { this.regFee = regFee; }
    public String getRegPayStatus() { return regPayStatus; }
    public void setRegPayStatus(String regPayStatus) { this.regPayStatus = regPayStatus; }
    public String getFsmState() { return fsmState; }
    public void setFsmState(String fsmState) { this.fsmState = fsmState; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
