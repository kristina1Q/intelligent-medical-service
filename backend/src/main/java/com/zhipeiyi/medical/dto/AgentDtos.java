package com.zhipeiyi.medical.dto;

import com.zhipeiyi.medical.entity.Doctor;
import com.zhipeiyi.medical.entity.Prescription;
import java.util.ArrayList;
import java.util.List;

public class AgentDtos {
    public static class ChatRequest {
        private String message;
        private Long activeVisitId;
        private String currentNodeId;

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public Long getActiveVisitId() { return activeVisitId; }
        public void setActiveVisitId(Long activeVisitId) { this.activeVisitId = activeVisitId; }
        public String getCurrentNodeId() { return currentNodeId; }
        public void setCurrentNodeId(String currentNodeId) { this.currentNodeId = currentNodeId; }
    }

    public static class AgentChatResponse {
        private String reply;
        private boolean emergencyAlert;
        private String detectedIntent; // TRIAGE, ROUTE, MEDICATION, PAYMENT, PHARMACY_SETTLE, GENERAL
        private List<Doctor> recommendedDoctors = new ArrayList<>();
        private RouteDtos.RoutePlanResult routePlan;
        private Prescription prescription;
        private boolean triggerPaymentModal;
        private List<String> quickReplies = new ArrayList<>();

        public String getReply() { return reply; }
        public void setReply(String reply) { this.reply = reply; }
        public boolean isEmergencyAlert() { return emergencyAlert; }
        public void setEmergencyAlert(boolean emergencyAlert) { this.emergencyAlert = emergencyAlert; }
        public String getDetectedIntent() { return detectedIntent; }
        public void setDetectedIntent(String detectedIntent) { this.detectedIntent = detectedIntent; }
        public List<Doctor> getRecommendedDoctors() { return recommendedDoctors; }
        public void setRecommendedDoctors(List<Doctor> recommendedDoctors) { this.recommendedDoctors = recommendedDoctors; }
        public RouteDtos.RoutePlanResult getRoutePlan() { return routePlan; }
        public void setRoutePlan(RouteDtos.RoutePlanResult routePlan) { this.routePlan = routePlan; }
        public Prescription getPrescription() { return prescription; }
        public void setPrescription(Prescription prescription) { this.prescription = prescription; }
        public boolean isTriggerPaymentModal() { return triggerPaymentModal; }
        public void setTriggerPaymentModal(boolean triggerPaymentModal) { this.triggerPaymentModal = triggerPaymentModal; }
        public List<String> getQuickReplies() { return quickReplies; }
        public void setQuickReplies(List<String> quickReplies) { this.quickReplies = quickReplies; }
    }
}
