package com.zhipeiyi.medical.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhipeiyi.medical.dto.AgentDtos;
import com.zhipeiyi.medical.dto.RouteDtos;
import com.zhipeiyi.medical.dto.VisitDtos;
import com.zhipeiyi.medical.entity.*;
import com.zhipeiyi.medical.repository.ChatMessageRepository;
import com.zhipeiyi.medical.repository.DoctorRepository;
import com.zhipeiyi.medical.repository.MapNodeRepository;
import com.zhipeiyi.medical.repository.VisitOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class LlmAgentService {
    private static final Logger log = LoggerFactory.getLogger(LlmAgentService.class);

    private final HospitalDataService hospitalDataService;
    private final RouteEngineService routeEngineService;
    private final VisitWorkflowService visitWorkflowService;
    private final DoctorRepository doctorRepository;
    private final MapNodeRepository mapNodeRepository;
    private final VisitOrderRepository visitOrderRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ObjectMapper objectMapper;

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;

    public LlmAgentService(
            HospitalDataService hospitalDataService,
            RouteEngineService routeEngineService,
            VisitWorkflowService visitWorkflowService,
            DoctorRepository doctorRepository,
            MapNodeRepository mapNodeRepository,
            VisitOrderRepository visitOrderRepository,
            ChatMessageRepository chatMessageRepository,
            ObjectMapper objectMapper,
            @Value("${app.llm.base-url:https://server.orevx.ai/v1}") String baseUrl,
            @Value("${app.llm.api-key:}") String apiKey,
            @Value("${app.llm.model:tokenhub@glm-5.3-flash}") String model,
            @Value("${app.llm.timeout-seconds:45}") int timeoutSeconds) {
        this.hospitalDataService = hospitalDataService;
        this.routeEngineService = routeEngineService;
        this.visitWorkflowService = visitWorkflowService;
        this.doctorRepository = doctorRepository;
        this.mapNodeRepository = mapNodeRepository;
        this.visitOrderRepository = visitOrderRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public List<ChatMessage> getHistory(Long userId) {
        return chatMessageRepository.findTop40ByUserIdOrderByCreatedAtAsc(userId);
    }

    public void clearHistory(Long userId) {
        chatMessageRepository.deleteByUserId(userId);
    }

    public AgentDtos.AgentChatResponse chat(Long userId, AgentDtos.ChatRequest request) {
        String userText = request.getMessage() != null ? request.getMessage().trim() : "";
        if (userText.isEmpty()) {
            throw new IllegalArgumentException("请输入您的咨询内容");
        }

        // Save user message
        ChatMessage userMsg = new ChatMessage();
        userMsg.setUserId(userId);
        userMsg.setRole("user");
        userMsg.setContent(userText);
        chatMessageRepository.save(userMsg);

        List<Doctor> allDoctors = doctorRepository.findAllByOrderByIdAsc();
        Optional<VisitOrder> latestVisit = visitOrderRepository.findFirstByUserIdOrderByCreatedAtDesc(userId);
        Optional<Prescription> latestRx = visitWorkflowService.getLatestPrescription(userId);

        AgentDtos.AgentChatResponse response = new AgentDtos.AgentChatResponse();

        // 1. Emergency red-flag hard rule interceptor
        if (isEmergency(userText)) {
            response.setEmergencyAlert(true);
            response.setDetectedIntent("EMERGENCY");
            RouteDtos.RoutePlanResult erRoute = routeEngineService.planRoute("F1_LOBBY", "F1_ER", "紧急路线：大厅 → 1F 急诊绿色通道");
            response.setRoutePlan(erRoute);
            String reply = "⚠️ **急危重症安全预警**：您描述的症状可能涉及急性高危情况（如急性胸痛/严重呼吸困难/意识障碍/大出血），**请立即停止普通挂号，马上前往 1F 急诊绿色通道或拨打 120！**\n\n"
                    + "我已为您在 3D/2D 地图上高亮标注了从【1F 门诊大厅】直达【1F 急诊绿色通道】的最快路线（约 " + erRoute.getTotalDistanceM() + " 米）。";
            response.setReply(reply);
            response.setQuickReplies(List.of("查看急诊路线", "改为普通症状咨询"));
            saveAssistantMessage(userId, response);
            return response;
        }

        // 2. Analyze user intent & compute structured hospital actions (doctors, A* route, prescription/payment)
        String intent = detectIntent(userText);
        response.setDetectedIntent(intent);

        // Pharmacy / settlement / payment intent
        if ("PHARMACY_SETTLE".equals(intent) || "PAYMENT".equals(intent)) {
            if (latestVisit.isPresent()) {
                VisitDtos.VisitFlowResult flow = visitWorkflowService.completeConsultationAndPrescribe(userId, latestVisit.get().getId());
                Prescription rx = flow.getPrescription();
                response.setPrescription(rx);
                response.setRoutePlan(flow.getRoutePlan());
                if (!"PAID".equalsIgnoreCase(rx.getPayStatus())) {
                    response.setTriggerPaymentModal(true);
                }
                latestRx = Optional.of(rx);
            } else {
                // If user asks directly about pharmacy route without visit, show route from 201 to pharmacy as reference
                RouteDtos.RoutePlanResult refRoute = routeEngineService.planRoute("F1_LOBBY", "F1_PHARMACY", "大厅 → 1F 中心取药房");
                response.setRoutePlan(refRoute);
            }
        }

        // Route intent
        if ("ROUTE".equals(intent)) {
            RouteDtos.RoutePlanResult planned = resolveRequestedRoute(userText, allDoctors, latestVisit.orElse(null), request.getCurrentNodeId());
            if (planned != null) {
                response.setRoutePlan(planned);
            }
        }

        // Symptom triage / doctor recommendation intent
        if ("TRIAGE".equals(intent) || "GENERAL".equals(intent)) {
            List<Doctor> matched = recommendIdleDoctors(userText, allDoctors);
            if (!matched.isEmpty()) {
                response.setRecommendedDoctors(matched);
                if (response.getRoutePlan() == null) {
                    Doctor top = matched.get(0);
                    response.setRoutePlan(routeEngineService.planRoute(
                            "F1_LOBBY", top.getNodeId(),
                            "预规划路线：大厅 → " + top.getRoomCode() + "（" + top.getName() + "）"
                    ));
                }
            }
        }

        // 3. Call Orevx LLM with complete hospital local simulation context + computed real-time facts
        String llmReply = callOrevxLlm(userId, userText, allDoctors, latestVisit.orElse(null), latestRx.orElse(null), response);
        if (llmReply == null || llmReply.isBlank()) {
            llmReply = buildFallbackReply(userText, response, latestVisit.orElse(null), latestRx.orElse(null));
        }
        response.setReply(llmReply);
        response.setQuickReplies(buildQuickReplies(response, latestVisit.orElse(null), latestRx.orElse(null)));

        saveAssistantMessage(userId, response);
        return response;
    }

    private String callOrevxLlm(Long userId, String userText, List<Doctor> allDoctors,
                                VisitOrder activeVisit, Prescription activeRx,
                                AgentDtos.AgentChatResponse computed) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("OREVX API key is empty, falling back to local intelligent response.");
            return null;
        }
        try {
            String systemPrompt = buildSystemPrompt(allDoctors, activeVisit, activeRx, computed);

            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", systemPrompt));

            // Append last 6 messages for conversation continuity (excluding current user message already at tail)
            List<ChatMessage> history = chatMessageRepository.findTop40ByUserIdOrderByCreatedAtAsc(userId);
            int start = Math.max(0, history.size() - 7);
            for (int i = start; i < history.size(); i++) {
                ChatMessage m = history.get(i);
                messages.add(Map.of("role", m.getRole(), "content", m.getContent()));
            }

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", model);
            payload.put("messages", messages);
            payload.put("temperature", 0.45);
            payload.put("max_tokens", 900);

            String jsonBody = objectMapper.writeValueAsString(payload);
            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(40))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> httpResp = httpClient.send(httpReq, HttpResponse.BodyHandlers.ofString());
            if (httpResp.statusCode() >= 200 && httpResp.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(httpResp.body());
                JsonNode choices = root.path("choices");
                if (choices.isArray() && !choices.isEmpty()) {
                    String content = choices.get(0).path("message").path("content").asText("");
                    if (!content.isBlank()) {
                        return content.trim();
                    }
                }
            } else {
                log.warn("Orevx LLM non-2xx status {}: {}", httpResp.statusCode(), httpResp.body());
            }
        } catch (Exception e) {
            log.warn("Orevx LLM call failed: {}", e.getMessage());
        }
        return null;
    }

    private String buildSystemPrompt(List<Doctor> allDoctors, VisitOrder activeVisit,
                                     Prescription activeRx, AgentDtos.AgentChatResponse computed) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是“智配医（ZhiPeiYi）”医院通用服务智能体，负责为患者提供：症状初步分诊分析、空闲医师推荐、院内3D/2D精准路线导航解答、挂号与缴费流程说明、以及处方用药功效/用法/金额咨询。\n");
        sb.append("【严格遵守原则】\n");
        sb.append("1. 必须基于以下本院真实模拟数据进行回答，不得编造不存在的诊室、医生或药品价格。\n");
        sb.append("2. 推荐医生时，必须优先推荐【空闲 IDLE】医师，明确说明其姓名、职称、科室、诊室位置和候诊时间，并提醒患者可点击医师卡片查看详情并一键挂号；同科室若存在忙碌医师也可简要对比说明。\n");
        sb.append("3. 回答路线问题时，严格按照系统A*路径引擎计算的楼层、电梯与步数给出清晰分步指引。\n");
        sb.append("4. 当患者完成面诊或取药/缴费时，务必清晰列出处方中【每一种药品的名称、功效、用法用量与金额（小计）及总金额】，并在结尾提示患者通过弹出的在线缴费框完成缴费。\n");
        sb.append("5. 回答简洁清晰、重点加粗、温柔专业，并在涉及病情分析时附一句温和免责提示（仅供导诊参考，不替代执业医师诊断）。\n\n");

        sb.append("【本院楼层地形布局】\n");
        sb.append("- 1F：门诊大厅入口(F1_LOBBY)、智能导诊台(F1_TRIAGE)、挂号收费处(F1_BILLING，西侧)、中心取药房(F1_PHARMACY，东侧1-4号窗口)、急诊绿色通道(F1_ER，西北)、主电梯厅(F1_ELEV，中央北侧)、东侧楼梯间(F1_STAIR)。\n");
        sb.append("- 2F（内科诊区）：201呼吸内科、202呼吸内科专家室、203消化内科、204心血管内科、205全科门诊、206检验科/抽血室、2F主电梯厅与候诊大厅。\n");
        sb.append("- 3F（外科专科与影像）：301骨科、302皮肤科、303耳鼻喉科、304神经内科、305儿科、306影像科(CT/B超)、3F主电梯厅。\n\n");

        sb.append("【本院挂号与就诊标准流程】\n");
        sb.append("1. 描述症状 -> 2. 智能分诊并推荐空闲医师 -> 3. 点击医师卡片查看信息并一键在线挂号 -> 4. 跟随3D/2D路线从1F大厅前往目标诊室 -> 5. 面诊结束生成处方并查看诊室至1F中心取药房路线 -> 6. 核对每种药品功效与金额后在线缴费 -> 7. 1F中心取药房凭单取药。\n\n");

        sb.append("【实时全院医师状态表】\n");
        for (Doctor d : allDoctors) {
            sb.append(String.format("- %s（%s | %s | %dF %s | 状态:%s | 候诊:%d人约%d分钟 | 挂号费:¥%.2f | 擅长:%s）\n",
                    d.getName(), d.getTitle(), d.getDepartmentName(), d.getFloor(), d.getRoomCode(),
                    "IDLE".equalsIgnoreCase(d.getStatus()) ? "空闲" : "忙碌",
                    d.getQueueCount(), d.getEstWaitMin(), d.getConsultationFee(), d.getSpecialty()));
        }

        sb.append("\n【医院常用药品知识库】\n");
        for (Map<String, Object> med : hospitalDataService.getMedicationCatalog()) {
            sb.append(String.format("- %s（%s，¥%s）：功效=%s；用法=%s；注意=%s\n",
                    med.get("name"), med.get("spec"), med.get("price"),
                    med.get("efficacy"), med.get("dosage"), med.get("caution")));
        }

        if (activeVisit != null) {
            sb.append(String.format("\n【当前患者就诊状态】挂号单:%s，医师:%s（%s %s），主诉:%s，阶段:%s\n",
                    activeVisit.getOrderNo(), activeVisit.getDoctorName(), activeVisit.getDepartmentName(),
                    activeVisit.getRoomCode(), activeVisit.getSymptomSummary(), activeVisit.getFsmState()));
        }

        if (activeRx != null) {
            sb.append(String.format("\n【当前患者电子处方（%s，状态：%s，总金额：¥%.2f，取药窗：%s）】\n",
                    activeRx.getRxNo(), "PAID".equals(activeRx.getPayStatus()) ? "已缴费" : "待缴费",
                    activeRx.getTotalAmount(), activeRx.getPharmacyWindow()));
            for (PrescriptionItem item : activeRx.getItems()) {
                sb.append(String.format("  * %s（%s ×%d，单价¥%.2f，小计¥%.2f）：功效=%s；用法=%s；注意=%s\n",
                        item.getDrugName(), item.getSpecification(), item.getQuantity(),
                        item.getUnitPrice(), item.getSubtotal(), item.getEfficacy(), item.getDosage(), item.getCaution()));
            }
        }

        if (!computed.getRecommendedDoctors().isEmpty()) {
            sb.append("\n【本次系统筛选出的优先空闲医师（前端将同步展示可点击推荐卡片）】\n");
            for (Doctor d : computed.getRecommendedDoctors()) {
                sb.append(String.format("  -> %s（%s，%s，%s，状态:%s，候诊%d分钟）\n",
                        d.getName(), d.getTitle(), d.getDepartmentName(), d.getRoomCode(),
                        "IDLE".equalsIgnoreCase(d.getStatus()) ? "空闲" : "忙碌", d.getEstWaitMin()));
            }
        }

        if (computed.getRoutePlan() != null) {
            RouteDtos.RoutePlanResult r = computed.getRoutePlan();
            sb.append(String.format("\n【本次系统A*路径引擎已规划路线（前端3D/2D地图将同步高亮动画演示）】\n路线：%s，全程 %.1f 米，预计 %d 秒。\n分步指引：\n",
                    r.getRouteLabel(), r.getTotalDistanceM(), r.getEstimatedWalkSec()));
            for (RouteDtos.RouteStep step : r.getSteps()) {
                sb.append("  ").append(step.getStepIndex()).append(". ").append(step.getInstruction()).append("\n");
            }
        }

        if (computed.isTriggerPaymentModal()) {
            sb.append("\n【重要提示】系统已准备在前端弹出在线缴费框，请你在回复中逐项说明上述处方中每种药品的功效与金额，最后引导患者在弹出的缴费框中完成在线缴费。\n");
        }

        return sb.toString();
    }

    private boolean isEmergency(String text) {
        String[] redFlags = {"剧烈胸痛", "压榨性胸痛", "大汗胸痛", "呼吸困难", "喘不上气", "意识丧失", "昏迷", "大量呕血", "吐血", "休克", "抽搐不止"};
        for (String rf : redFlags) {
            if (text.contains(rf)) return true;
        }
        return false;
    }

    private String detectIntent(String text) {
        if (containsAny(text, "取药", "开药", "看完医生", "面诊结束", "处方", "结账", "结算", "缴费", "付钱", "药费", "支付")) {
            if (containsAny(text, "怎么走", "路线", "在哪", "怎么去") && !containsAny(text, "缴费", "金额", "多少钱", "功效", "结算")) {
                return "ROUTE";
            }
            return containsAny(text, "缴费", "付钱", "支付", "结账", "结算") ? "PAYMENT" : "PHARMACY_SETTLE";
        }
        if (containsAny(text, "怎么走", "怎么去", "路线", "导航", "在哪", "几楼", "电梯", "楼梯", "诊室怎么", "去药房", "去取药")) {
            return "ROUTE";
        }
        if (containsAny(text, "功效", "怎么吃", "用法", "副作用", "禁忌", "一起吃", "注意事项", "药有什么用", "阿莫西林", "布洛芬", "奥美拉唑", "蒙脱石", "氯雷他定", "双氯芬酸", "竹沥", "活菌")) {
            return "MEDICATION";
        }
        if (containsAny(text, "疼", "痛", "发烧", "发热", "咳嗽", "感冒", "拉肚子", "腹泻", "恶心", "呕吐", "头晕", "失眠", "过敏", "皮疹", "痒", "湿疹", "扭伤", "鼻塞", "喉咙", "咽痛", "胸闷", "心慌", "挂什么科", "推荐医生", "空闲医生", "哪位医生", "不舒服")) {
            return "TRIAGE";
        }
        return "GENERAL";
    }

    private List<Doctor> recommendIdleDoctors(String text, List<Doctor> allDoctors) {
        String targetDept = null;
        if (containsAny(text, "咳嗽", "发烧", "发热", "感冒", "支气管", "哮喘", "呼吸", "痰", "咽痛")) {
            targetDept = "呼吸内科";
        } else if (containsAny(text, "胃", "腹痛", "肚子", "腹泻", "拉肚子", "反酸", "恶心", "呕吐", "消化")) {
            targetDept = "消化内科";
        } else if (containsAny(text, "心慌", "心悸", "高血压", "血压", "胸闷", "心脏", "心血管")) {
            targetDept = "心血管内科";
        } else if (containsAny(text, "扭伤", "骨折", "腰痛", "腰疼", "颈椎", "关节", "骨科", "拉伤", "摔")) {
            targetDept = "骨科";
        } else if (containsAny(text, "皮疹", "过敏", "湿疹", "荨麻疹", "痒", "皮肤", "红斑", "痘")) {
            targetDept = "皮肤科";
        } else if (containsAny(text, "鼻塞", "鼻炎", "耳鸣", "耳朵", "扁桃体", "声音嘶哑", "耳鼻喉")) {
            targetDept = "耳鼻喉科";
        } else if (containsAny(text, "头痛", "偏头痛", "失眠", "眩晕", "头晕", "神经", "手麻")) {
            targetDept = "神经内科";
        } else if (containsAny(text, "小孩", "儿童", "宝宝", "儿科")) {
            targetDept = "儿科";
        } else if (containsAny(text, "推荐", "空闲", "医生", "医师", "挂号", "全科", "乏力", "体检")) {
            targetDept = "ALL_IDLE";
        }

        if (targetDept == null) {
            return List.of();
        }

        List<Doctor> result = new ArrayList<>();
        if ("ALL_IDLE".equals(targetDept)) {
            result.addAll(allDoctors.stream()
                    .filter(d -> "IDLE".equalsIgnoreCase(d.getStatus()))
                    .sorted(Comparator.comparingInt(Doctor::getEstWaitMin))
                    .limit(3)
                    .toList());
        } else {
            final String deptName = targetDept;
            List<Doctor> deptIdle = allDoctors.stream()
                    .filter(d -> d.getDepartmentName().equals(deptName) && "IDLE".equalsIgnoreCase(d.getStatus()))
                    .sorted(Comparator.comparingInt(Doctor::getEstWaitMin))
                    .toList();
            result.addAll(deptIdle);

            // If target specialty doctors are all busy, recommend an IDLE General Medicine doctor + the dept doctor
            if (result.isEmpty()) {
                allDoctors.stream()
                        .filter(d -> d.getDepartmentName().equals("全科门诊") && "IDLE".equalsIgnoreCase(d.getStatus()))
                        .findFirst()
                        .ifPresent(result::add);
                allDoctors.stream()
                        .filter(d -> d.getDepartmentName().equals(deptName))
                        .findFirst()
                        .ifPresent(result::add);
            } else if (result.size() < 2) {
                // Also offer General Medicine IDLE doctor as backup if helpful
                allDoctors.stream()
                        .filter(d -> d.getDepartmentName().equals("全科门诊") && "IDLE".equalsIgnoreCase(d.getStatus()))
                        .filter(d -> result.stream().noneMatch(r -> r.getId().equals(d.getId())))
                        .findFirst()
                        .ifPresent(result::add);
            }
        }
        return result;
    }

    private RouteDtos.RoutePlanResult resolveRequestedRoute(String text, List<Doctor> doctors, VisitOrder activeVisit, String currentNodeId) {
        String startNode = (currentNodeId != null && !currentNodeId.isBlank()) ? currentNodeId : "F1_LOBBY";
        String targetNode = null;
        String label = null;

        // Check if asking clinic -> pharmacy
        if (containsAny(text, "取药", "药房")) {
            targetNode = "F1_PHARMACY";
            if (activeVisit != null && containsAny(text, "诊室", "房间", "医生", "出发", "从", "去取药", "去药房")) {
                startNode = activeVisit.getClinicNodeId();
                label = activeVisit.getRoomCode() + " → 1F 中心取药房";
            } else {
                // Check if user named a specific room as start
                Doctor mentioned = findMentionedDoctorOrRoom(text, doctors);
                if (mentioned != null) {
                    startNode = mentioned.getNodeId();
                    label = mentioned.getRoomCode() + " → 1F 中心取药房";
                } else if (activeVisit != null) {
                    startNode = activeVisit.getClinicNodeId();
                    label = activeVisit.getRoomCode() + " → 1F 中心取药房";
                } else {
                    startNode = "F1_LOBBY";
                    label = "1F 门诊大厅 → 1F 中心取药房";
                }
            }
        } else {
            Doctor mentioned = findMentionedDoctorOrRoom(text, doctors);
            if (mentioned != null) {
                startNode = "F1_LOBBY";
                targetNode = mentioned.getNodeId();
                label = "1F 门诊大厅 → " + mentioned.getRoomCode() + "（" + mentioned.getName() + "）";
            } else if (containsAny(text, "检验", "抽血", "206")) {
                targetNode = "F2_LAB";
                label = "前往 2F 206检验科/抽血室";
            } else if (containsAny(text, "影像", "CT", "ct", "B超", "b超", "306")) {
                targetNode = "F3_IMAGING";
                label = "前往 3F 306影像科(CT/B超)";
            } else if (containsAny(text, "收费", "人工挂号")) {
                targetNode = "F1_BILLING";
                label = "前往 1F 挂号收费处";
            } else if (containsAny(text, "电梯")) {
                targetNode = "F1_ELEV";
                label = "前往 1F 主电梯厅";
            } else if (activeVisit != null) {
                startNode = "F1_LOBBY";
                targetNode = activeVisit.getClinicNodeId();
                label = "1F 门诊大厅 → " + activeVisit.getRoomCode() + "（" + activeVisit.getDoctorName() + "）";
            } else {
                // Default demo route: Lobby -> 201 Clinic
                startNode = "F1_LOBBY";
                targetNode = "F2_R201";
                label = "1F 门诊大厅 → 2F 201呼吸内科诊室";
            }
        }

        if (targetNode != null && mapNodeRepository.existsById(startNode) && mapNodeRepository.existsById(targetNode)) {
            return routeEngineService.planRoute(startNode, targetNode, label);
        }
        return null;
    }

    private Doctor findMentionedDoctorOrRoom(String text, List<Doctor> doctors) {
        for (Doctor d : doctors) {
            String roomDigits = d.getRoomCode().replaceAll("\\D+", "");
            if (text.contains(d.getName()) || (!roomDigits.isEmpty() && text.contains(roomDigits))) {
                return d;
            }
        }
        // Fallback by department name (prefer IDLE doctor)
        List<Doctor> deptMatched = doctors.stream()
                .filter(d -> text.contains(d.getDepartmentName().replace("门诊", "")) || text.contains(d.getDepartmentName()))
                .sorted(Comparator.comparing(d -> !"IDLE".equalsIgnoreCase(d.getStatus())))
                .toList();
        return deptMatched.isEmpty() ? null : deptMatched.get(0);
    }

    private String buildFallbackReply(String userText, AgentDtos.AgentChatResponse res,
                                      VisitOrder visit, Prescription rx) {
        StringBuilder sb = new StringBuilder();
        if (res.getPrescription() != null) {
            Prescription p = res.getPrescription();
            sb.append(String.format("已为您整理电子处方（诊断：**%s**），以下为每种用药的功效与金额明细：\n\n", p.getDiagnosis()));
            int idx = 1;
            for (PrescriptionItem item : p.getItems()) {
                sb.append(String.format("%d. **%s**（%s × %d）—— **¥%.2f**\n   - 功效：%s\n   - 用法：%s\n",
                        idx++, item.getDrugName(), item.getSpecification(), item.getQuantity(),
                        item.getSubtotal(), item.getEfficacy(), item.getDosage()));
            }
            sb.append(String.format("\n药费总计：**¥%.2f**。我已为您弹出**在线缴费框**，请核对后完成在线支付，随后跟随路线前往【%s】取药。",
                    p.getTotalAmount(), p.getPharmacyWindow()));
            return sb.toString();
        }
        if (!res.getRecommendedDoctors().isEmpty()) {
            sb.append("根据您描述的症状与本院实时排班数据，已为您优先筛选出**当前空闲**的对症医师：\n\n");
            for (Doctor d : res.getRecommendedDoctors()) {
                sb.append(String.format("• **%s**（%s · %s · %dF %s）— 状态：**%s**，预计候诊 %d 分钟，挂号费 ¥%.2f\n",
                        d.getName(), d.getTitle(), d.getDepartmentName(), d.getFloor(), d.getRoomCode(),
                        "IDLE".equalsIgnoreCase(d.getStatus()) ? "空闲" : "忙碌", d.getEstWaitMin(), d.getConsultationFee()));
            }
            sb.append("\n您可以直接点击下方推荐医师卡片查看详情并一键挂号，同时右侧 3D/2D 地图已为您预览前往诊室的路线。\n*注：智能分诊仅供参考，不替代执业医师临床诊断。*");
            return sb.toString();
        }
        if (res.getRoutePlan() != null) {
            RouteDtos.RoutePlanResult r = res.getRoutePlan();
            sb.append(String.format("已为您规划好【%s】的院内导航路线（全程约 **%.1f 米**，预计 **%d 秒**）：\n\n",
                    r.getRouteLabel(), r.getTotalDistanceM(), r.getEstimatedWalkSec()));
            for (RouteDtos.RouteStep step : r.getSteps()) {
                sb.append(step.getStepIndex()).append(". ").append(step.getInstruction()).append("\n");
            }
            sb.append("\n您可在右侧 3D 视图中自由旋转观察，或切换 2D 平面图逐层查看细节。");
            return sb.toString();
        }
        return "您好！我是**智配医**医院智能导诊助手。您可以告诉我您的**身体症状**（自动推荐空闲医师）、询问**院内路线**（如大厅到诊室、诊室到取药房）、查询**用药功效与禁忌**，或咨询**挂号缴费流程**。";
    }

    private List<String> buildQuickReplies(AgentDtos.AgentChatResponse res, VisitOrder visit, Prescription rx) {
        if (res.getPrescription() != null && !"PAID".equalsIgnoreCase(res.getPrescription().getPayStatus())) {
            return List.of("打开在线缴费框", "这些药饭前吃还是饭后吃？", "从诊室怎么去取药房？");
        }
        if (!res.getRecommendedDoctors().isEmpty()) {
            Doctor d = res.getRecommendedDoctors().get(0);
            return List.of("从大厅怎么去" + d.getRoomCode() + "？", "挂号缴费流程是什么？", "还有哪些空闲医师？");
        }
        if (visit != null) {
            return List.of("我已看完医生，生成处方去取药缴费", "从" + visit.getRoomCode() + "怎么去中心取药房？", "阿莫西林和布洛芬有什么功效？");
        }
        return List.of("我咳嗽发烧两天了，推荐空闲医生", "我胃痛反酸该挂什么科？", "从大厅怎么去201诊室？", "介绍一下挂号和取药流程");
    }

    private void saveAssistantMessage(Long userId, AgentDtos.AgentChatResponse response) {
        try {
            ChatMessage msg = new ChatMessage();
            msg.setUserId(userId);
            msg.setRole("assistant");
            msg.setContent(response.getReply());
            msg.setActionJson(objectMapper.writeValueAsString(response));
            chatMessageRepository.save(msg);
        } catch (Exception e) {
            log.warn("Failed to persist assistant chat message: {}", e.getMessage());
        }
    }

    private boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }
}
