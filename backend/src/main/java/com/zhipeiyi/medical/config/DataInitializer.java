package com.zhipeiyi.medical.config;

import com.zhipeiyi.medical.entity.Department;
import com.zhipeiyi.medical.entity.Doctor;
import com.zhipeiyi.medical.entity.MapEdge;
import com.zhipeiyi.medical.entity.MapNode;
import com.zhipeiyi.medical.entity.User;
import com.zhipeiyi.medical.repository.DepartmentRepository;
import com.zhipeiyi.medical.repository.DoctorRepository;
import com.zhipeiyi.medical.repository.MapEdgeRepository;
import com.zhipeiyi.medical.repository.MapNodeRepository;
import com.zhipeiyi.medical.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DataInitializer implements CommandLineRunner {
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final MapNodeRepository mapNodeRepository;
    private final MapEdgeRepository mapEdgeRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository,
            MapNodeRepository mapNodeRepository,
            MapEdgeRepository mapEdgeRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.mapNodeRepository = mapNodeRepository;
        this.mapEdgeRepository = mapEdgeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
        seedDepartmentsAndDoctors();
        seedHospitalMap();
    }

    private void seedUsers() {
        if (!userRepository.existsByUsername("demo")) {
            User demo = new User();
            demo.setUsername("demo");
            demo.setPasswordHash(passwordEncoder.encode("123456"));
            demo.setRealName("张小明");
            demo.setPhone("13800138000");
            demo.setGender("男");
            demo.setAge(26);
            demo.setRole("PATIENT");
            userRepository.save(demo);
        }
    }

    private void seedDepartmentsAndDoctors() {
        if (departmentRepository.count() > 0) {
            return;
        }
        List<Department> depts = List.of(
                new Department("RESP", "呼吸内科", 2, "咳嗽,发烧,咽痛,胸闷,气喘,支气管炎,上呼吸道感染,肺炎,感冒", "诊治感冒、发热、咳嗽、支气管炎、哮喘及各类呼吸道感染疾病"),
                new Department("GASTRO", "消化内科", 2, "胃痛,腹痛,腹泻,拉肚子,反酸,恶心,呕吐,消化不良,胃炎", "诊治急性胃肠炎、胃溃疡、反酸烧心、腹泻腹胀等消化系统疾病"),
                new Department("CARDIO", "心血管内科", 2, "心悸,心慌,高血压,胸痛,胸闷,心律不齐,血压高", "诊治高血压、冠心病、心律失常、心悸胸闷等心血管系统疾病"),
                new Department("GENERAL", "全科门诊", 2, "感冒,发烧,头晕,乏力,体检,开药,慢病续方,多发不适", "适合多症状初诊、普通感冒发热、慢病常规开药与体检咨询"),
                new Department("ORTHO", "骨科", 3, "扭伤,骨折,腰痛,颈椎痛,关节痛,腿痛,肌肉拉伤,运动损伤", "诊治扭伤拉伤、颈腰椎病、关节炎及各类骨骼肌肉外伤"),
                new Department("DERM", "皮肤科", 3, "皮疹,过敏,湿疹,荨麻疹,瘙痒,红斑,痘痘,痤疮,皮肤红肿", "诊治湿疹、荨麻疹、皮肤过敏瘙痒、皮炎痤疮等皮肤疾病"),
                new Department("ENT", "耳鼻喉科", 3, "鼻塞,流涕,鼻炎,耳鸣,耳朵痛,咽喉肿痛,声音嘶哑,扁桃体", "诊治过敏性鼻炎、急性咽喉炎、中耳炎、扁桃体炎等五官疾病"),
                new Department("NEURO", "神经内科", 3, "头痛,偏头痛,失眠,眩晕,头晕,手麻,神经衰弱", "诊治偏头痛、顽固性失眠、头晕眩晕及神经系统功能障碍"),
                new Department("PEDI", "儿科", 3, "儿童发热,小孩咳嗽,小儿腹泻,儿童皮疹,宝宝发烧", "面向14岁以下儿童提供发热、呼吸道、消化道及皮疹专科诊疗")
        );
        Map<String, Department> deptMap = new HashMap<>();
        for (Department d : depts) {
            deptMap.put(d.getCode(), departmentRepository.save(d));
        }

        doctorRepository.saveAll(List.of(
                createDoctor("林清远", "主任医师", deptMap.get("RESP"), "201诊室", 2, "F2_R201",
                        "上呼吸道感染、急性支气管炎、慢性咳嗽、发热哮喘",
                        "从医22年，中华医学会呼吸病学分会委员，擅长呼吸道感染精准抗炎与慢咳规范化治疗，问诊细致耐心。",
                        25.00, "IDLE", 0, 3, 14, 4.9, "#0d9488"),
                createDoctor("周明哲", "副主任医师", deptMap.get("RESP"), "202诊室", 2, "F2_R202",
                        "肺部感染、咽喉肿痛、慢阻肺、过敏性咳嗽",
                        "呼吸内科骨干专家，擅长疑难肺部感染与哮喘长期阶梯控制，目前高峰期候诊人数较多。",
                        18.00, "BUSY", 8, 32, 4, 4.8, "#0284c7"),
                createDoctor("陈雅琳", "副主任医师", deptMap.get("GASTRO"), "203诊室", 2, "F2_R203",
                        "急性胃肠炎、胃痛反酸、腹泻腹胀、幽门螺杆菌",
                        "消化内科资深专家，擅长胃肠道急症与功能性胃肠病调理，注重用药温和与饮食指导。",
                        18.00, "IDLE", 1, 5, 12, 4.9, "#059669"),
                createDoctor("赵志强", "主任医师", deptMap.get("CARDIO"), "204诊室", 2, "F2_R204",
                        "高血压、心悸胸闷、冠心病、心律失常",
                        "心血管科主任，拥有25年临床经验，擅长高血压个体化用药与心律失常早期筛查。",
                        30.00, "BUSY", 11, 42, 2, 5.0, "#dc2626"),
                createDoctor("苏念安", "主治医师", deptMap.get("GENERAL"), "205诊室", 2, "F2_R205",
                        "普通感冒发烧、头晕乏力、多症状初诊、慢病续方",
                        "全科医学硕士，响应迅速，擅长常见病综合鉴别与一站式常规开药，当前完全空闲可立即接诊。",
                        12.00, "IDLE", 0, 2, 18, 4.8, "#10b981"),
                createDoctor("韩振宇", "主任医师", deptMap.get("ORTHO"), "301诊室", 3, "F3_R301",
                        "关节扭伤、颈椎病、腰椎间盘突出、运动损伤",
                        "骨科运动医学带头人，擅长急性关节扭伤评估、脊柱退行性病变保守治疗与康复指导。",
                        25.00, "IDLE", 1, 6, 11, 4.9, "#2563eb"),
                createDoctor("许知夏", "主治医师", deptMap.get("DERM"), "302诊室", 3, "F3_R302",
                        "湿疹荨麻疹、皮肤过敏瘙痒、痤疮皮炎、带状疱疹",
                        "皮肤科新生代实力医师，擅长过敏性皮肤病与损容性皮肤问题诊疗，当前空闲无需排队。",
                        15.00, "IDLE", 0, 4, 16, 4.9, "#db2777"),
                createDoctor("陆景行", "副主任医师", deptMap.get("ENT"), "303诊室", 3, "F3_R303",
                        "过敏性鼻炎、急性咽喉炎、中耳炎、耳鸣鼻塞",
                        "耳鼻喉科副主任医师，擅长鼻窦炎内镜微创评估及急性咽喉炎症规范诊治。",
                        18.00, "BUSY", 6, 24, 5, 4.7, "#ea580c"),
                createDoctor("顾婉清", "副主任医师", deptMap.get("NEURO"), "304诊室", 3, "F3_R304",
                        "偏头痛、失眠焦虑、头晕眩晕、神经衰弱",
                        "神经内科专家，专注偏头痛预防性治疗、前庭性眩晕鉴别及睡眠障碍综合干预。",
                        22.00, "IDLE", 1, 5, 10, 4.9, "#7c3aed"),
                createDoctor("沈嘉禾", "主治医师", deptMap.get("PEDI"), "305诊室", 3, "F3_R305",
                        "儿童发热咳嗽、小儿消化不良、小儿过敏皮疹",
                        "儿科门诊骨干医师，亲和力强，擅长儿童常见呼吸道与消化道感染规范用药。",
                        15.00, "BUSY", 7, 28, 6, 4.8, "#d97706")
        ));
    }

    private Doctor createDoctor(String name, String title, Department dept, String roomCode, int floor, String nodeId,
                                String specialty, String bio, double fee, String status,
                                int queue, int waitMin, int slots, double rating, String color) {
        Doctor d = new Doctor();
        d.setName(name);
        d.setTitle(title);
        d.setDepartmentId(dept.getId());
        d.setDepartmentName(dept.getName());
        d.setRoomCode(roomCode);
        d.setFloor(floor);
        d.setNodeId(nodeId);
        d.setSpecialty(specialty);
        d.setBio(bio);
        d.setConsultationFee(BigDecimal.valueOf(fee));
        d.setStatus(status);
        d.setQueueCount(queue);
        d.setEstWaitMin(waitMin);
        d.setRemainSlots(slots);
        d.setRating(BigDecimal.valueOf(rating));
        d.setAvatarColor(color);
        return d;
    }

    private void seedHospitalMap() {
        if (mapNodeRepository.count() > 0) {
            return;
        }
        // Floor Y levels: 1F = 0.0, 2F = 5.5, 3F = 11.0
        List<MapNode> nodes = List.of(
                // === 1F 门诊大厅与中心药房 ===
                new MapNode("F1_LOBBY", "1F 门诊大厅入口", "大厅", 1, 0.0, 0.0, 9.0, 10.0, 4.4, "LOBBY", "#0ea5e9", "医院南门主入口、自助报到机与患者出发起点"),
                new MapNode("F1_TRIAGE", "智能导诊台", "导诊台", 1, 0.0, 0.0, 4.2, 4.6, 2.2, "TRIAGE", "#14b8a6", "人工及AI辅助分诊咨询台"),
                new MapNode("F1_BILLING", "挂号收费处", "收费处", 1, -12.0, 0.0, 6.5, 8.0, 5.2, "BILLING", "#f59e0b", "人工挂号、医保结算与打印发票窗口"),
                new MapNode("F1_PHARMACY", "中心取药房", "取药房", 1, 12.0, 0.0, 6.5, 9.0, 5.2, "PHARMACY", "#10b981", "1F 西药/中成药智能发药窗口（1-4号窗口）"),
                new MapNode("F1_ER", "急诊绿色通道", "急诊", 1, -13.0, 0.0, -6.5, 7.5, 5.6, "ER", "#ef4444", "24小时危急重症抢救绿色通道"),
                new MapNode("F1_LOUNGE", "一楼候诊休息区", "休息区", 1, 12.0, 0.0, -6.5, 8.5, 5.6, "LOUNGE", "#64748b", "便民饮水、轮椅租借与家属休息区"),
                new MapNode("F1_ELEV", "1F 主电梯厅", "电梯1F", 1, 0.0, 0.0, -6.5, 5.0, 4.6, "ELEVATOR", "#6366f1", "直达1F-3F无障碍医用客梯"),
                new MapNode("F1_STAIR", "1F 东侧楼梯间", "楼梯1F", 1, 17.5, 0.0, 0.0, 3.0, 4.0, "STAIR", "#8b5cf6", "步行消防安全通道，连通1F-3F"),
                new MapNode("F1_C_W", "1F 西走廊节点", null, 1, -12.0, 0.0, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "一楼西侧主通道"),
                new MapNode("F1_C_MID", "1F 中央大厅十字路口", null, 1, 0.0, 0.0, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "一楼中央主干道交汇点"),
                new MapNode("F1_C_E", "1F 东走廊节点", null, 1, 12.0, 0.0, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "一楼东侧通往中心取药房主通道"),

                // === 2F 内科综合诊区与检验科 ===
                new MapNode("F2_R201", "201 呼吸内科诊室", "201", 2, -13.0, 5.5, -6.5, 6.8, 5.4, "CLINIC", "#0d9488", "林清远主任医师坐诊（呼吸内科）"),
                new MapNode("F2_R202", "202 呼吸内科专家室", "202", 2, -5.8, 5.5, -6.5, 5.8, 5.4, "CLINIC", "#0284c7", "周明哲副主任医师坐诊（呼吸内科）"),
                new MapNode("F2_ELEV", "2F 主电梯厅", "电梯2F", 2, 0.0, 5.5, -6.5, 4.4, 4.6, "ELEVATOR", "#6366f1", "二楼内科诊区电梯出入口"),
                new MapNode("F2_R203", "203 消化内科诊室", "203", 2, 6.0, 5.5, -6.5, 6.0, 5.4, "CLINIC", "#059669", "陈雅琳副主任医师坐诊（消化内科）"),
                new MapNode("F2_R204", "204 心血管内科诊室", "204", 2, 13.2, 5.5, -6.5, 6.8, 5.4, "CLINIC", "#dc2626", "赵志强主任医师坐诊（心血管内科）"),
                new MapNode("F2_R205", "205 全科门诊诊室", "205", 2, -12.0, 5.5, 6.5, 7.6, 5.4, "CLINIC", "#10b981", "苏念安主治医师坐诊（全科门诊）"),
                new MapNode("F2_WAIT", "2F 内科候诊大厅", "2F候诊", 2, 0.0, 5.5, 6.5, 9.6, 4.8, "LOUNGE", "#64748b", "二楼内科叫号大屏与候诊区"),
                new MapNode("F2_LAB", "206 检验科/抽血室", "206检验", 2, 12.0, 5.5, 6.5, 8.6, 5.4, "LAB", "#0891b2", "血常规、生化、尿检等医学检验中心"),
                new MapNode("F2_STAIR", "2F 东侧楼梯间", "楼梯2F", 2, 17.5, 5.5, 0.0, 3.0, 4.0, "STAIR", "#8b5cf6", "二楼东侧步行楼梯"),
                new MapNode("F2_C_W2", "2F 西端走廊", null, 2, -13.0, 5.5, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "通往201/205诊室"),
                new MapNode("F2_C_W1", "2F 西中走廊", null, 2, -5.8, 5.5, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "通往202诊室"),
                new MapNode("F2_C_MID", "2F 中央走廊", null, 2, 0.0, 5.5, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "二楼电梯出口主走廊"),
                new MapNode("F2_C_E1", "2F 东中走廊", null, 2, 6.0, 5.5, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "通往203诊室"),
                new MapNode("F2_C_E2", "2F 东端走廊", null, 2, 13.2, 5.5, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "通往204诊室与206检验科"),

                // === 3F 外科专科诊区与影像中心 ===
                new MapNode("F3_R301", "301 骨科诊室", "301", 3, -13.0, 11.0, -6.5, 6.8, 5.4, "CLINIC", "#2563eb", "韩振宇主任医师坐诊（骨科）"),
                new MapNode("F3_R302", "302 皮肤科诊室", "302", 3, -5.8, 11.0, -6.5, 5.8, 5.4, "CLINIC", "#db2777", "许知夏主治医师坐诊（皮肤科）"),
                new MapNode("F3_ELEV", "3F 主电梯厅", "电梯3F", 3, 0.0, 11.0, -6.5, 4.4, 4.6, "ELEVATOR", "#6366f1", "三楼专科诊区电梯出入口"),
                new MapNode("F3_R303", "303 耳鼻喉科诊室", "303", 3, 6.0, 11.0, -6.5, 6.0, 5.4, "CLINIC", "#ea580c", "陆景行副主任医师坐诊（耳鼻喉科）"),
                new MapNode("F3_R304", "304 神经内科诊室", "304", 3, 13.2, 11.0, -6.5, 6.8, 5.4, "CLINIC", "#7c3aed", "顾婉清副主任医师坐诊（神经内科）"),
                new MapNode("F3_R305", "305 儿科诊室", "305", 3, -12.0, 11.0, 6.5, 7.6, 5.4, "CLINIC", "#d97706", "沈嘉禾主治医师坐诊（儿科）"),
                new MapNode("F3_WAIT", "3F 专科候诊区", "3F候诊", 3, 0.0, 11.0, 6.5, 9.6, 4.8, "LOUNGE", "#64748b", "三楼专科叫号大屏与候诊区"),
                new MapNode("F3_IMAGING", "306 影像科 (CT/B超)", "306影像", 3, 12.0, 11.0, 6.5, 8.6, 5.4, "IMAGING", "#0284c7", "螺旋CT、彩超、心电图检查中心"),
                new MapNode("F3_STAIR", "3F 东侧楼梯间", "楼梯3F", 3, 17.5, 11.0, 0.0, 3.0, 4.0, "STAIR", "#8b5cf6", "三楼东侧步行楼梯"),
                new MapNode("F3_C_W2", "3F 西端走廊", null, 3, -13.0, 11.0, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "通往301/305诊室"),
                new MapNode("F3_C_W1", "3F 西中走廊", null, 3, -5.8, 11.0, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "通往302诊室"),
                new MapNode("F3_C_MID", "3F 中央走廊", null, 3, 0.0, 11.0, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "三楼电梯出口主走廊"),
                new MapNode("F3_C_E1", "3F 东中走廊", null, 3, 6.0, 11.0, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "通往303诊室"),
                new MapNode("F3_C_E2", "3F 东端走廊", null, 3, 13.2, 11.0, 0.0, 1.5, 1.5, "CORRIDOR", "#94a3b8", "通往304诊室与306影像科")
        );
        mapNodeRepository.saveAll(nodes);

        Map<String, MapNode> nm = new HashMap<>();
        for (MapNode n : nodes) {
            nm.put(n.getNodeId(), n);
        }

        List<MapEdge> edges = List.of(
                // 1F edges
                edge(nm, "F1_LOBBY", "F1_TRIAGE", "CORRIDOR", 0),
                edge(nm, "F1_TRIAGE", "F1_C_MID", "CORRIDOR", 0),
                edge(nm, "F1_C_MID", "F1_ELEV", "CORRIDOR", 0),
                edge(nm, "F1_C_MID", "F1_C_W", "CORRIDOR", 0),
                edge(nm, "F1_C_MID", "F1_C_E", "CORRIDOR", 0),
                edge(nm, "F1_C_W", "F1_BILLING", "CORRIDOR", 0),
                edge(nm, "F1_C_W", "F1_ER", "CORRIDOR", 0),
                edge(nm, "F1_C_E", "F1_PHARMACY", "CORRIDOR", 0),
                edge(nm, "F1_C_E", "F1_LOUNGE", "CORRIDOR", 0),
                edge(nm, "F1_C_E", "F1_STAIR", "CORRIDOR", 0),

                // 2F edges
                edge(nm, "F2_ELEV", "F2_C_MID", "CORRIDOR", 0),
                edge(nm, "F2_C_MID", "F2_WAIT", "CORRIDOR", 0),
                edge(nm, "F2_C_MID", "F2_C_W1", "CORRIDOR", 0),
                edge(nm, "F2_C_W1", "F2_C_W2", "CORRIDOR", 0),
                edge(nm, "F2_C_W2", "F2_R201", "CORRIDOR", 0),
                edge(nm, "F2_C_W2", "F2_R205", "CORRIDOR", 0),
                edge(nm, "F2_C_W1", "F2_R202", "CORRIDOR", 0),
                edge(nm, "F2_C_MID", "F2_C_E1", "CORRIDOR", 0),
                edge(nm, "F2_C_E1", "F2_R203", "CORRIDOR", 0),
                edge(nm, "F2_C_E1", "F2_C_E2", "CORRIDOR", 0),
                edge(nm, "F2_C_E2", "F2_R204", "CORRIDOR", 0),
                edge(nm, "F2_C_E2", "F2_LAB", "CORRIDOR", 0),
                edge(nm, "F2_C_E2", "F2_STAIR", "CORRIDOR", 0),

                // 3F edges
                edge(nm, "F3_ELEV", "F3_C_MID", "CORRIDOR", 0),
                edge(nm, "F3_C_MID", "F3_WAIT", "CORRIDOR", 0),
                edge(nm, "F3_C_MID", "F3_C_W1", "CORRIDOR", 0),
                edge(nm, "F3_C_W1", "F3_C_W2", "CORRIDOR", 0),
                edge(nm, "F3_C_W2", "F3_R301", "CORRIDOR", 0),
                edge(nm, "F3_C_W2", "F3_R305", "CORRIDOR", 0),
                edge(nm, "F3_C_W1", "F3_R302", "CORRIDOR", 0),
                edge(nm, "F3_C_MID", "F3_C_E1", "CORRIDOR", 0),
                edge(nm, "F3_C_E1", "F3_R303", "CORRIDOR", 0),
                edge(nm, "F3_C_E1", "F3_C_E2", "CORRIDOR", 0),
                edge(nm, "F3_C_E2", "F3_R304", "CORRIDOR", 0),
                edge(nm, "F3_C_E2", "F3_IMAGING", "CORRIDOR", 0),
                edge(nm, "F3_C_E2", "F3_STAIR", "CORRIDOR", 0),

                // Vertical connections (Elevator preferred over stairs for patient comfort)
                edge(nm, "F1_ELEV", "F2_ELEV", "ELEVATOR", 22),
                edge(nm, "F2_ELEV", "F3_ELEV", "ELEVATOR", 22),
                edge(nm, "F1_STAIR", "F2_STAIR", "STAIR", 42),
                edge(nm, "F2_STAIR", "F3_STAIR", "STAIR", 42)
        );
        mapEdgeRepository.saveAll(edges);
    }

    private MapEdge edge(Map<String, MapNode> nm, String a, String b, String type, double vCost) {
        MapNode na = nm.get(a);
        MapNode nb = nm.get(b);
        double dist = Math.hypot(na.getX() - nb.getX(), na.getZ() - nb.getZ());
        if (dist < 0.1) {
            dist = Math.abs(na.getY() - nb.getY());
        }
        return new MapEdge(a, b, Math.round(dist * 10.0) / 10.0, type, vCost);
    }
}
