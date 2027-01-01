package com.zhipeiyi.medical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhipeiyi.medical.dto.AgentDtos;
import com.zhipeiyi.medical.dto.RouteDtos;
import com.zhipeiyi.medical.dto.VisitDtos;
import com.zhipeiyi.medical.entity.ChatMessage;
import com.zhipeiyi.medical.entity.Doctor;
import com.zhipeiyi.medical.entity.Prescription;
import com.zhipeiyi.medical.entity.PrescriptionItem;
import com.zhipeiyi.medical.entity.VisitOrder;
import com.zhipeiyi.medical.repository.ChatMessageRepository;
import com.zhipeiyi.medical.repository.DoctorRepository;
import com.zhipeiyi.medical.repository.PrescriptionRepository;
import com.zhipeiyi.medical.repository.VisitOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class VisitWorkflowService {
    private static final Logger log = LoggerFactory.getLogger(VisitWorkflowService.class);

    private final DoctorRepository doctorRepository;
    private final VisitOrderRepository visitOrderRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final RouteEngineService routeEngineService;
    private final ObjectMapper objectMapper;

    public VisitWorkflowService(
            DoctorRepository doctorRepository,
            VisitOrderRepository visitOrderRepository,
            PrescriptionRepository prescriptionRepository,
            ChatMessageRepository chatMessageRepository,
            RouteEngineService routeEngineService,
            ObjectMapper objectMapper) {
        this.doctorRepository = doctorRepository;
        this.visitOrderRepository = visitOrderRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.routeEngineService = routeEngineService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public VisitDtos.VisitFlowResult registerVisit(Long userId, VisitDtos.RegisterVisitRequest req) {
        Doctor doctor = doctorRepository.findById(req.getDoctorId())
                .orElseThrow(() -> new IllegalArgumentException("所选医师不存在"));

        // Requirement 5: Prevent same patient from repeatedly inflating queue count
        List<VisitOrder> activeOrders = visitOrderRepository.findByUserIdAndFsmStateInOrderByCreatedAtDesc(
                userId, List.of("REGISTERED", "PHARMACY_READY")
        );

        // If the patient already has an active registration with the SAME doctor, reuse it idempotently!
        Optional<VisitOrder> sameDoctorActive = activeOrders.stream()
                .filter(v -> v.getDoctorId().equals(doctor.getId()) && "REGISTERED".equals(v.getFsmState()))
                .findFirst();

        if (sameDoctorActive.isPresent()) {
            VisitOrder existingOrder = sameDoctorActive.get();
            RouteDtos.RoutePlanResult route = routeEngineService.planRoute(
                    "F1_LOBBY",
                    doctor.getNodeId(),
                    "大厅 → " + doctor.getDepartmentName() + " " + doctor.getRoomCode() + "（" + doctor.getName() + "）"
            );
            String summary = String.format(
                    "您已挂过【%s · %s（%s）】的号（挂号单：%s），无需重复挂号，候诊人数不会重复累计。" +
                    "已为您重新展示从【1F 门诊大厅】前往【%dF %s】的路线（约 %.1f 米）。",
                    doctor.getDepartmentName(), doctor.getName(), doctor.getTitle(),
                    existingOrder.getOrderNo(), doctor.getFloor(), doctor.getRoomCode(), route.getTotalDistanceM()
            );

            VisitDtos.VisitFlowResult res = new VisitDtos.VisitFlowResult();
            res.setVisitOrder(existingOrder);
            res.setRoutePlan(route);
            res.setAgentSummary(summary);
            persistWorkflowAssistantMessage(userId, summary, route, null, false);
            return res;
        }

        // If switching from another unfinished REGISTERED doctor, release the previous doctor's queue spot first
        for (VisitOrder oldOrder : activeOrders) {
            if ("REGISTERED".equals(oldOrder.getFsmState())) {
                releaseDoctorQueue(oldOrder.getDoctorId());
                oldOrder.setFsmState("CANCELLED");
                oldOrder.setUpdatedAt(LocalDateTime.now());
                visitOrderRepository.save(oldOrder);
            }
        }

        if (doctor.getRemainSlots() <= 0) {
            throw new IllegalStateException("该医师当前号源已满，请选择其他空闲医师");
        }

        doctor.setRemainSlots(doctor.getRemainSlots() - 1);
        doctor.setQueueCount(doctor.getQueueCount() + 1);
        doctor.setEstWaitMin(Math.max(3, doctor.getQueueCount() * 4));
        if (doctor.getQueueCount() >= 4) {
            doctor.setStatus("BUSY");
        }
        doctorRepository.save(doctor);

        VisitOrder order = new VisitOrder();
        order.setOrderNo("REG-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        order.setUserId(userId);
        order.setDoctorId(doctor.getId());
        order.setDoctorName(doctor.getName());
        order.setDepartmentName(doctor.getDepartmentName());
        order.setRoomCode(doctor.getRoomCode());
        order.setClinicNodeId(doctor.getNodeId());
        order.setSymptomSummary(req.getSymptomSummary() != null && !req.getSymptomSummary().isBlank()
                ? req.getSymptomSummary().trim()
                : "门诊常规就诊");
        order.setRegFee(doctor.getConsultationFee());
        order.setRegPayStatus("PAID");
        order.setFsmState("REGISTERED");
        order = visitOrderRepository.save(order);

        RouteDtos.RoutePlanResult route = routeEngineService.planRoute(
                "F1_LOBBY",
                doctor.getNodeId(),
                "大厅 → " + doctor.getDepartmentName() + " " + doctor.getRoomCode() + "（" + doctor.getName() + "）"
        );

        String summary = String.format(
                "已为您成功挂号【%s · %s（%s）】，诊室位于 %dF %s，挂号费 ¥%.2f（已确认）。" +
                "我已为您规划好从【1F 门诊大厅】前往【%s】的3D/2D导航路线（全程约 %.1f 米，预计 %d 秒），请点击「查看路线」前往就诊。",
                doctor.getDepartmentName(), doctor.getName(), doctor.getTitle(),
                doctor.getFloor(), doctor.getRoomCode(), doctor.getConsultationFee(),
                doctor.getRoomCode(), route.getTotalDistanceM(), route.getEstimatedWalkSec()
        );

        VisitDtos.VisitFlowResult res = new VisitDtos.VisitFlowResult();
        res.setVisitOrder(order);
        res.setRoutePlan(route);
        res.setAgentSummary(summary);
        persistWorkflowAssistantMessage(userId, summary, route, null, false);
        return res;
    }

    @Transactional
    public VisitDtos.VisitFlowResult completeConsultationAndPrescribe(Long userId, Long visitOrderId) {
        VisitOrder order;
        if (visitOrderId != null) {
            order = visitOrderRepository.findById(visitOrderId)
                    .filter(v -> v.getUserId().equals(userId))
                    .orElseThrow(() -> new IllegalArgumentException("未找到该挂号就诊记录"));
        } else {
            order = visitOrderRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                    .orElseThrow(() -> new IllegalArgumentException("请先挂号一位医师后再进行取药与处方结算"));
        }

        // Release the waiting queue slot once consultation finishes
        if ("REGISTERED".equals(order.getFsmState())) {
            releaseDoctorQueue(order.getDoctorId());
        }

        Optional<Prescription> existing = prescriptionRepository.findByVisitOrderId(order.getId());
        Prescription rx = existing.orElseGet(() -> createTailoredPrescription(order));

        order.setFsmState("PHARMACY_READY");
        order.setUpdatedAt(LocalDateTime.now());
        visitOrderRepository.save(order);

        RouteDtos.RoutePlanResult route = routeEngineService.planRoute(
                order.getClinicNodeId(),
                "F1_PHARMACY",
                order.getRoomCode() + "（" + order.getDoctorName() + "） → 1F 中心取药房"
        );

        StringBuilder summary = new StringBuilder();
        summary.append(String.format("【%s %s】已为您完成面诊并开具电子处方（处方号：%s，诊断：%s），并已为您规划从【%s】前往【1F 中心取药房】的取药路线（约 %.1f 米）。\n\n",
                order.getDepartmentName(), order.getDoctorName(), rx.getRxNo(), rx.getDiagnosis(), order.getRoomCode(), route.getTotalDistanceM()));
        summary.append("以下是您本次处方的全部药品功效与金额明细：\n");
        int i = 1;
        for (PrescriptionItem item : rx.getItems()) {
            summary.append(String.format("%d. **%s**（%s × %d）—— 金额：**¥%.2f**\n   • 功效：%s\n   • 用法：%s\n",
                    i++, item.getDrugName(), item.getSpecification(), item.getQuantity(),
                    item.getSubtotal(), item.getEfficacy(), item.getDosage()));
        }
        summary.append(String.format("\n处方药费合计：**¥%.2f**。请点击下方或弹窗完成**在线缴费**，缴费后凭电子凭证至【%s】取药。",
                rx.getTotalAmount(), rx.getPharmacyWindow()));

        String summaryStr = summary.toString();
        VisitDtos.VisitFlowResult res = new VisitDtos.VisitFlowResult();
        res.setVisitOrder(order);
        res.setPrescription(rx);
        res.setRoutePlan(route);
        res.setAgentSummary(summaryStr);
        persistWorkflowAssistantMessage(userId, summaryStr, route, rx, !"PAID".equalsIgnoreCase(rx.getPayStatus()));
        return res;
    }

    @Transactional
    public VisitDtos.VisitFlowResult payPrescription(Long userId, VisitDtos.PayPrescriptionRequest req) {
        Prescription rx = prescriptionRepository.findById(req.getPrescriptionId())
                .filter(p -> p.getUserId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("未找到该处方单"));

        if (!"PAID".equalsIgnoreCase(rx.getPayStatus())) {
            rx.setPayStatus("PAID");
            rx.setPaymentMethod(req.getPaymentMethod() != null ? req.getPaymentMethod() : "WECHAT");
            rx.setPaidAt(LocalDateTime.now());
            rx = prescriptionRepository.save(rx);

            VisitOrder order = visitOrderRepository.findById(rx.getVisitOrderId()).orElse(null);
            if (order != null) {
                order.setFsmState("PAID_COMPLETED");
                order.setUpdatedAt(LocalDateTime.now());
                visitOrderRepository.save(order);
            }
        }

        VisitOrder order = visitOrderRepository.findById(rx.getVisitOrderId()).orElse(null);
        RouteDtos.RoutePlanResult route = order != null
                ? routeEngineService.planRoute(order.getClinicNodeId(), "F1_PHARMACY", order.getRoomCode() + " → 1F 中心取药房")
                : routeEngineService.planRoute("F1_LOBBY", "F1_PHARMACY", "大厅 → 1F 中心取药房");

        String summary = String.format(
                "在线缴费成功！已通过【%s】实付药费 **¥%.2f**（处方号：%s）。\n请前往【%s】扫码领取药品。如有任何用药禁忌、服用时间或院内路线问题，随时可以问我！",
                formatPayMethod(rx.getPaymentMethod()), rx.getTotalAmount(), rx.getRxNo(), rx.getPharmacyWindow()
        );

        VisitDtos.VisitFlowResult res = new VisitDtos.VisitFlowResult();
        res.setVisitOrder(order);
        res.setPrescription(rx);
        res.setRoutePlan(route);
        res.setAgentSummary(summary);
        persistWorkflowAssistantMessage(userId, summary, route, rx, false);
        return res;
    }

    public List<VisitOrder> getUserVisits(Long userId) {
        return visitOrderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Prescription> getUserPrescriptions(Long userId) {
        return prescriptionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Optional<Prescription> getLatestPrescription(Long userId) {
        return prescriptionRepository.findFirstByUserIdOrderByCreatedAtDesc(userId);
    }

    private void releaseDoctorQueue(Long doctorId) {
        doctorRepository.findById(doctorId).ifPresent(doc -> {
            int nextQueue = Math.max(0, doc.getQueueCount() - 1);
            doc.setQueueCount(nextQueue);
            doc.setEstWaitMin(nextQueue == 0 ? 3 : Math.max(3, nextQueue * 4));
            if (nextQueue < 4) {
                doc.setStatus("IDLE");
            }
            doctorRepository.save(doc);
        });
    }

    private void persistWorkflowAssistantMessage(Long userId, String content,
                                                 RouteDtos.RoutePlanResult route,
                                                 Prescription rx,
                                                 boolean triggerPayment) {
        try {
            AgentDtos.AgentChatResponse meta = new AgentDtos.AgentChatResponse();
            meta.setReply(content);
            meta.setRoutePlan(route);
            meta.setPrescription(rx);
            meta.setTriggerPaymentModal(triggerPayment);

            ChatMessage msg = new ChatMessage();
            msg.setUserId(userId);
            msg.setRole("assistant");
            msg.setContent(content);
            msg.setActionJson(objectMapper.writeValueAsString(meta));
            chatMessageRepository.save(msg);
        } catch (Exception e) {
            log.warn("Failed to persist workflow assistant message: {}", e.getMessage());
        }
    }

    private Prescription createTailoredPrescription(VisitOrder order) {
        Prescription rx = new Prescription();
        rx.setRxNo("RX-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        rx.setVisitOrderId(order.getId());
        rx.setUserId(order.getUserId());
        rx.setDoctorName(order.getDoctorName());
        rx.setDepartmentName(order.getDepartmentName());
        rx.setPayStatus("UNPAID");
        rx.setPharmacyNodeId("F1_PHARMACY");

        String dept = order.getDepartmentName();
        if (dept.contains("呼吸") || dept.contains("全科") || dept.contains("耳鼻喉") || dept.contains("儿科")) {
            rx.setDiagnosis("急性上呼吸道感染 / 支气管炎（拟诊）");
            rx.setPharmacyWindow("1F 中心取药房 · 1号窗口");
            rx.addItem(new PrescriptionItem("阿莫西林克拉维酸钾片", "0.375g × 14片/盒",
                    "广谱抗菌消炎，清除呼吸道致病细菌、缓解咽喉与支气管感染",
                    "口服，每次1片，每日3次，饭后温水送服", "青霉素过敏禁用；服药期间禁酒",
                    BigDecimal.valueOf(28.50), 1));
            rx.addItem(new PrescriptionItem("布洛芬缓释胶囊", "0.3g × 20粒/盒",
                    "解热镇痛抗炎，快速退热并缓解感冒引起的头痛、全身酸痛",
                    "口服，每次1粒，每日2次（体温≥38.5℃或疼痛明显时服用）", "饭后服用以减少胃肠刺激",
                    BigDecimal.valueOf(19.80), 1));
            rx.addItem(new PrescriptionItem("复方鲜竹沥液", "10ml × 12支/盒",
                    "清热化痰、止咳平喘，稀释黏痰并舒缓咳嗽症状",
                    "口服，每次2支（20ml），每日2次", "服药期间忌辛辣生冷食物",
                    BigDecimal.valueOf(24.00), 2));
        } else if (dept.contains("消化")) {
            rx.setDiagnosis("急性胃肠炎 / 胃酸分泌过多（拟诊）");
            rx.setPharmacyWindow("1F 中心取药房 · 2号窗口");
            rx.addItem(new PrescriptionItem("奥美拉唑肠溶胶囊", "20mg × 14粒/盒",
                    "强效抑制胃酸分泌，保护受损胃黏膜、缓解胃痛与反酸烧心",
                    "早餐前30分钟整粒温水吞服，每次1粒，每日1次", "切勿嚼碎或掰开胶囊",
                    BigDecimal.valueOf(26.00), 1));
            rx.addItem(new PrescriptionItem("蒙脱石散", "3g × 10袋/盒",
                    "覆盖保护消化道黏膜，吸附肠道病毒细菌与毒素，快速止泻",
                    "温水冲调服用，每次1袋，每日3次", "需与其他药物错开2小时服用",
                    BigDecimal.valueOf(18.50), 1));
            rx.addItem(new PrescriptionItem("双歧杆菌三联活菌胶囊", "0.21g × 24粒/盒",
                    "补充肠道有益菌群，修复肠道微生态、改善腹胀与消化不良",
                    "饭后温水（<40℃）送服，每次2粒，每日2次", "勿用开水冲服",
                    BigDecimal.valueOf(36.00), 1));
        } else if (dept.contains("皮肤")) {
            rx.setDiagnosis("过敏性皮炎 / 急性荨麻疹（拟诊）");
            rx.setPharmacyWindow("1F 中心取药房 · 3号窗口");
            rx.addItem(new PrescriptionItem("氯雷他定片", "10mg × 12片/盒",
                    "长效抗组胺抗过敏，快速缓解皮肤瘙痒、风团红斑与过敏反应",
                    "口服，每次1片，每日1次（睡前服用更佳）", "服药期间避免饮酒",
                    BigDecimal.valueOf(22.00), 1));
            rx.addItem(new PrescriptionItem("糠酸莫米松乳膏", "10g/支",
                    "局部抗炎止痒、减轻皮肤红肿渗出，适用于湿疹与皮炎患处",
                    "外用，每日1次，薄涂于患处轻揉吸收", "勿涂于眼周与破损皮肤",
                    BigDecimal.valueOf(29.00), 1));
        } else if (dept.contains("骨科")) {
            rx.setDiagnosis("急性软组织扭伤 / 肌肉劳损（拟诊）");
            rx.setPharmacyWindow("1F 中心取药房 · 2号窗口");
            rx.addItem(new PrescriptionItem("双氯芬酸钠凝胶", "20g/支",
                    "局部透皮消炎镇痛，快速消除关节扭伤与肌肉拉伤引起的肿痛",
                    "外用，每日3-4次，取适量轻涂于痛处", "仅限完整皮肤使用，避开伤口",
                    BigDecimal.valueOf(31.50), 1));
            rx.addItem(new PrescriptionItem("布洛芬缓释胶囊", "0.3g × 20粒/盒",
                    "口服抗炎镇痛，减轻深层筋膜与关节炎症反应",
                    "口服，每次1粒，每日2次，饭后服用", "胃溃疡病史患者慎用",
                    BigDecimal.valueOf(19.80), 1));
        } else if (dept.contains("神经")) {
            rx.setDiagnosis("血管神经性偏头痛 / 睡眠障碍（拟诊）");
            rx.setPharmacyWindow("1F 中心取药房 · 3号窗口");
            rx.addItem(new PrescriptionItem("佐米曲普坦片", "2.5mg × 3片/盒",
                    "靶向收缩颅内扩张血管，快速终止中重度急性偏头痛发作",
                    "头痛发作初期口服1片，24小时内不超过2片", "高血压未控制者禁用",
                    BigDecimal.valueOf(45.00), 1));
            rx.addItem(new PrescriptionItem("甲钴胺片", "0.5mg × 20片/盒",
                    "营养周围神经、促进神经髓鞘修复，改善神经痛与麻木不适",
                    "口服，每次1片，每日3次", "避光密闭保存",
                    BigDecimal.valueOf(27.50), 1));
        } else {
            rx.setDiagnosis("心悸胸闷待查 / 血压调节评估（拟诊）");
            rx.setPharmacyWindow("1F 中心取药房 · 1号窗口");
            rx.addItem(new PrescriptionItem("辅酶Q10软胶囊", "10mg × 30粒/瓶",
                    "改善心肌能量代谢、抗氧化保护心肌细胞，缓解轻度心悸乏力",
                    "口服，每次1粒，每日3次，饭后服用", "辅助护心药物，胸痛加重需立即急诊",
                    BigDecimal.valueOf(48.00), 1));
            rx.addItem(new PrescriptionItem("稳心颗粒", "5g × 9袋/盒",
                    "益气养阴、活血化瘀，缓解气阴两虚所致心悸不宁与胸闷气短",
                    "开水冲服，每次1袋，每日3次", "心动过缓患者慎用",
                    BigDecimal.valueOf(39.00), 1));
        }

        BigDecimal total = rx.getItems().stream()
                .map(PrescriptionItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        rx.setTotalAmount(total);
        return prescriptionRepository.save(rx);
    }

    private String formatPayMethod(String method) {
        return switch (method == null ? "" : method.toUpperCase()) {
            case "ALIPAY" -> "支付宝在线支付";
            case "MEDICAL_INSURANCE" -> "医保电子凭证结算";
            default -> "微信在线支付";
        };
    }
}
