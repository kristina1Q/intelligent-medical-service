package com.zhipeiyi.medical.repository;

import com.zhipeiyi.medical.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findTop40ByUserIdOrderByCreatedAtAsc(Long userId);
    void deleteByUserId(Long userId);
}
