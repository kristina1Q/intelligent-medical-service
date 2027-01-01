package com.zhipeiyi.medical.controller;

import com.zhipeiyi.medical.dto.AgentDtos;
import com.zhipeiyi.medical.dto.ApiResponse;
import com.zhipeiyi.medical.entity.ChatMessage;
import com.zhipeiyi.medical.service.LlmAgentService;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/agent")
public class AgentController {
    private final LlmAgentService llmAgentService;

    public AgentController(LlmAgentService llmAgentService) {
        this.llmAgentService = llmAgentService;
    }

    @PostMapping("/chat")
    public ApiResponse<AgentDtos.AgentChatResponse> chat(
            Authentication auth,
            @RequestBody AgentDtos.ChatRequest req) {
        Long userId = (Long) auth.getPrincipal();
        return ApiResponse.ok(llmAgentService.chat(userId, req));
    }

    @GetMapping("/history")
    public ApiResponse<List<ChatMessage>> history(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return ApiResponse.ok(llmAgentService.getHistory(userId));
    }

    @DeleteMapping("/history")
    @Transactional
    public ApiResponse<Void> clearHistory(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        llmAgentService.clearHistory(userId);
        return ApiResponse.ok("对话历史已清空", null);
    }
}
