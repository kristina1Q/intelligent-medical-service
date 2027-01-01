package com.zhipeiyi.medical.repository;

import com.zhipeiyi.medical.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    List<Doctor> findByDepartmentId(Long departmentId);
    List<Doctor> findByStatus(String status);
    List<Doctor> findAllByOrderByIdAsc();
}
