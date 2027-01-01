package com.zhipeiyi.medical.repository;

import com.zhipeiyi.medical.entity.MapNode;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MapNodeRepository extends JpaRepository<MapNode, String> {
    List<MapNode> findByFloorOrderByNodeIdAsc(Integer floor);
    List<MapNode> findAllByOrderByFloorAscNodeIdAsc();
}
