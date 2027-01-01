package com.zhipeiyi.medical.repository;

import com.zhipeiyi.medical.entity.VisitOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VisitOrderRepository extends JpaRepository<VisitOrder, Long> {
    List<VisitOrder> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<VisitOrder> findFirstByUserIdOrderByCreatedAtDesc(Long userId);
    List<VisitOrder> findByUserIdAndFsmStateInOrderByCreatedAtDesc(Long userId, List<String> states);
}
