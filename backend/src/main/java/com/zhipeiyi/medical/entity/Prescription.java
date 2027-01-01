package com.zhipeiyi.medical.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "prescriptions")
public class Prescription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rx_no", nullable = false, unique = true, length = 64)
    private String rxNo;

    @Column(name = "visit_order_id", nullable = false)
    private Long visitOrderId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "doctor_name", nullable = false, length = 64)
    private String doctorName;

    @Column(name = "department_name", nullable = false, length = 64)
    private String departmentName;

    @Column(nullable = false, length = 255)
    private String diagnosis;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "pay_status", nullable = false, length = 16)
    private String payStatus = "UNPAID"; // UNPAID or PAID

    @Column(name = "payment_method", length = 32)
    private String paymentMethod;

    @Column(name = "pharmacy_window", nullable = false, length = 64)
    private String pharmacyWindow = "1F 中心取药房 · 2号窗口";

    @Column(name = "pharmacy_node_id", nullable = false, length = 64)
    private String pharmacyNodeId = "F1_PHARMACY";

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "prescription", cascade = CascadeType.ALL, fetch = FetchType.EAGER, orphanRemoval = true)
    private List<PrescriptionItem> items = new ArrayList<>();

    public void addItem(PrescriptionItem item) {
        item.setPrescription(this);
        this.items.add(item);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRxNo() { return rxNo; }
    public void setRxNo(String rxNo) { this.rxNo = rxNo; }
    public Long getVisitOrderId() { return visitOrderId; }
    public void setVisitOrderId(Long visitOrderId) { this.visitOrderId = visitOrderId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public String getPayStatus() { return payStatus; }
    public void setPayStatus(String payStatus) { this.payStatus = payStatus; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getPharmacyWindow() { return pharmacyWindow; }
    public void setPharmacyWindow(String pharmacyWindow) { this.pharmacyWindow = pharmacyWindow; }
    public String getPharmacyNodeId() { return pharmacyNodeId; }
    public void setPharmacyNodeId(String pharmacyNodeId) { this.pharmacyNodeId = pharmacyNodeId; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<PrescriptionItem> getItems() { return items; }
    public void setItems(List<PrescriptionItem> items) { this.items = items; }
}
