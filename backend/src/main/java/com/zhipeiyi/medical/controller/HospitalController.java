package com.zhipeiyi.medical.controller;

import com.zhipeiyi.medical.dto.ApiResponse;
import com.zhipeiyi.medical.entity.Department;
import com.zhipeiyi.medical.entity.Doctor;
import com.zhipeiyi.medical.service.HospitalDataService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HospitalController {
    private final HospitalDataService hospitalDataService;

    public HospitalController(HospitalDataService hospitalDataService) {
        this.hospitalDataService = hospitalDataService;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(Map.of("status", "UP", "service", "ZhiPeiYi Intelligent Medical Service"));
    }

    @GetMapping("/hospital/departments")
    public ApiResponse<List<Department>> departments() {
        return ApiResponse.ok(hospitalDataService.getAllDepartments());
    }

    @GetMapping("/hospital/doctors")
    public ApiResponse<List<Doctor>> doctors() {
        return ApiResponse.ok(hospitalDataService.getAllDoctors());
    }

    @GetMapping("/hospital/doctors/{id}")
    public ApiResponse<Doctor> doctorDetail(@PathVariable Long id) {
        return ApiResponse.ok(hospitalDataService.getDoctorById(id));
    }

    @PostMapping("/hospital/doctors/{id}/toggle-status")
    public ApiResponse<Doctor> toggleDoctorStatus(@PathVariable Long id) {
        return ApiResponse.ok("医师状态已更新", hospitalDataService.toggleDoctorStatus(id));
    }

    @GetMapping("/hospital/map")
    public ApiResponse<Map<String, Object>> hospitalMap() {
        return ApiResponse.ok(hospitalDataService.getHospitalMapData());
    }

    @GetMapping("/hospital/medications")
    public ApiResponse<List<Map<String, Object>>> medications() {
        return ApiResponse.ok(hospitalDataService.getMedicationCatalog());
    }
}
