package com.zhipeiyi.medical.repository;

import com.zhipeiyi.medical.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Prescription> findFirstByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Prescription> findByVisitOrderId(Long visitOrderId);
}
