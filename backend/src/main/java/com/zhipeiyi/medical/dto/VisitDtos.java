package com.zhipeiyi.medical.dto;

import com.zhipeiyi.medical.entity.Prescription;
import com.zhipeiyi.medical.entity.VisitOrder;

public class VisitDtos {
    public static class RegisterVisitRequest {
        private Long doctorId;
        private String symptomSummary;

        public Long getDoctorId() { return doctorId; }
        public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }
        public String getSymptomSummary() { return symptomSummary; }
        public void setSymptomSummary(String symptomSummary) { this.symptomSummary = symptomSummary; }
    }

    public static class PayPrescriptionRequest {
        private Long prescriptionId;
        private String paymentMethod; // WECHAT, ALIPAY, MEDICAL_INSURANCE

        public Long getPrescriptionId() { return prescriptionId; }
        public void setPrescriptionId(Long prescriptionId) { this.prescriptionId = prescriptionId; }
        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    }

    public static class VisitFlowResult {
        private VisitOrder visitOrder;
        private Prescription prescription;
        private RouteDtos.RoutePlanResult routePlan;
        private String agentSummary;

        public VisitOrder getVisitOrder() { return visitOrder; }
        public void setVisitOrder(VisitOrder visitOrder) { this.visitOrder = visitOrder; }
        public Prescription getPrescription() { return prescription; }
        public void setPrescription(Prescription prescription) { this.prescription = prescription; }
        public RouteDtos.RoutePlanResult getRoutePlan() { return routePlan; }
        public void setRoutePlan(RouteDtos.RoutePlanResult routePlan) { this.routePlan = routePlan; }
        public String getAgentSummary() { return agentSummary; }
        public void setAgentSummary(String agentSummary) { this.agentSummary = agentSummary; }
    }
}
