package com.zhipeiyi.medical.controller;

import com.zhipeiyi.medical.dto.ApiResponse;
import com.zhipeiyi.medical.dto.VisitDtos;
import com.zhipeiyi.medical.entity.Prescription;
import com.zhipeiyi.medical.entity.VisitOrder;
import com.zhipeiyi.medical.service.VisitWorkflowService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/visits")
public class VisitController {
    private final VisitWorkflowService visitWorkflowService;

    public VisitController(VisitWorkflowService visitWorkflowService) {
        this.visitWorkflowService = visitWorkflowService;
    }

    @PostMapping("/register")
    public ApiResponse<VisitDtos.VisitFlowResult> register(
            Authentication auth,
            @RequestBody VisitDtos.RegisterVisitRequest req) {
        Long userId = (Long) auth.getPrincipal();
        return ApiResponse.ok("挂号成功", visitWorkflowService.registerVisit(userId, req));
    }

    @PostMapping("/{visitId}/complete-consultation")
    public ApiResponse<VisitDtos.VisitFlowResult> completeConsultation(
            Authentication auth,
            @PathVariable Long visitId) {
        Long userId = (Long) auth.getPrincipal();
        return ApiResponse.ok("处方已生成，请核对药费并在线缴费",
                visitWorkflowService.completeConsultationAndPrescribe(userId, visitId));
    }

    @PostMapping("/prescriptions/pay")
    public ApiResponse<VisitDtos.VisitFlowResult> payPrescription(
            Authentication auth,
            @RequestBody VisitDtos.PayPrescriptionRequest req) {
        Long userId = (Long) auth.getPrincipal();
        return ApiResponse.ok("在线缴费成功", visitWorkflowService.payPrescription(userId, req));
    }

    @GetMapping
    public ApiResponse<List<VisitOrder>> myVisits(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return ApiResponse.ok(visitWorkflowService.getUserVisits(userId));
    }

    @GetMapping("/prescriptions")
    public ApiResponse<List<Prescription>> myPrescriptions(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return ApiResponse.ok(visitWorkflowService.getUserPrescriptions(userId));
    }
}
