package com.zhipeiyi.medical.service;

import com.zhipeiyi.medical.entity.Department;
import com.zhipeiyi.medical.entity.Doctor;
import com.zhipeiyi.medical.entity.MapEdge;
import com.zhipeiyi.medical.entity.MapNode;
import com.zhipeiyi.medical.repository.DepartmentRepository;
import com.zhipeiyi.medical.repository.DoctorRepository;
import com.zhipeiyi.medical.repository.MapEdgeRepository;
import com.zhipeiyi.medical.repository.MapNodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class HospitalDataService {
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final MapNodeRepository mapNodeRepository;
    private final MapEdgeRepository mapEdgeRepository;

    public HospitalDataService(
            DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository,
            MapNodeRepository mapNodeRepository,
            MapEdgeRepository mapEdgeRepository) {
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.mapNodeRepository = mapNodeRepository;
        this.mapEdgeRepository = mapEdgeRepository;
    }

    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAllByOrderByIdAsc();
    }

    public Doctor getDoctorById(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("未找到该医师信息"));
    }

    @Transactional
    public Doctor toggleDoctorStatus(Long id) {
        Doctor doc = getDoctorById(id);
        if ("IDLE".equalsIgnoreCase(doc.getStatus())) {
            doc.setStatus("BUSY");
            doc.setQueueCount(Math.max(6, doc.getQueueCount() + 6));
            doc.setEstWaitMin(doc.getQueueCount() * 4);
        } else {
            doc.setStatus("IDLE");
            doc.setQueueCount(0);
            doc.setEstWaitMin(3);
        }
        return doctorRepository.save(doc);
    }

    public Map<String, Object> getHospitalMapData() {
        List<MapNode> nodes = mapNodeRepository.findAllByOrderByFloorAscNodeIdAsc();
        List<MapEdge> edges = mapEdgeRepository.findAll();
        List<Doctor> doctors = doctorRepository.findAllByOrderByIdAsc();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("floors", List.of(
                Map.of("floor", 1, "name", "1F 门诊大厅与中心取药房", "y", 0.0, "subtitle", "入口大厅 · 导诊台 · 挂号收费 · 中心取药房 · 急诊"),
                Map.of("floor", 2, "name", "2F 内科综合诊区与检验科", "y", 5.5, "subtitle", "呼吸内科 · 消化内科 · 心血管内科 · 全科门诊 · 检验抽血"),
                Map.of("floor", 3, "name", "3F 外科专科与影像中心", "y", 11.0, "subtitle", "骨科 · 皮肤科 · 耳鼻喉科 · 神经内科 · 儿科 · CT/B超影像")
        ));
        result.put("nodes", nodes);
        result.put("edges", edges);
        result.put("doctors", doctors);
        return result;
    }

    public List<Map<String, Object>> getMedicationCatalog() {
        return List.of(
                Map.of("name", "阿莫西林克拉维酸钾片", "spec", "0.375g × 14片/盒", "price", 28.50,
                        "efficacy", "广谱青霉素类抗菌药，用于敏感菌引起的上呼吸道感染、急性支气管炎、扁桃体炎等细菌感染",
                        "dosage", "口服，成人一次1片，每8小时一次，饭后服用", "caution", "青霉素过敏者禁用；服药期间禁酒"),
                Map.of("name", "布洛芬缓释胶囊", "spec", "0.3g × 20粒/盒", "price", 19.80,
                        "efficacy", "解热镇痛抗炎药，用于缓解感冒引起的发热、头痛、咽痛及关节肌肉轻中度疼痛",
                        "dosage", "口服，成人一次1粒，一日2次（早晚各一次），体温超过38.5℃或疼痛时服用", "caution", "消化道溃疡患者慎用；避免与阿司匹林同服"),
                Map.of("name", "复方鲜竹沥液", "spec", "10ml × 12支/盒", "price", 24.00,
                        "efficacy", "清热化痰、止咳平喘，用于痰热咳嗽、痰黄黏稠及支气管炎辅助止咳化痰",
                        "dosage", "口服，一次20ml（2支），一日2-3次", "caution", "风寒咳嗽（白稀痰）不宜服用；服药期间忌辛辣油腻"),
                Map.of("name", "奥美拉唑肠溶胶囊", "spec", "20mg × 14粒/盒", "price", 26.00,
                        "efficacy", "质子泵抑制剂，强效抑制胃酸分泌，用于胃炎、胃溃疡、反酸烧心及胃痛缓解",
                        "dosage", "口服，一次1粒，一日1-2次，早餐前30分钟温水整粒吞服", "caution", "不可咀嚼或压碎胶囊；长期服用需遵医嘱"),
                Map.of("name", "蒙脱石散", "spec", "3g × 10袋/盒", "price", 18.50,
                        "efficacy", "消化道黏膜保护剂，吸附肠道致病菌及毒素，用于成人及儿童急慢性腹泻",
                        "dosage", "温水冲服，一次1袋，一日3次；急性腹泻首次可加倍", "caution", "需与其他口服药间隔至少1-2小时服用"),
                Map.of("name", "双歧杆菌三联活菌胶囊", "spec", "0.21g × 24粒/盒", "price", 36.00,
                        "efficacy", "肠道微生态益生菌制剂，调节肠道菌群失衡，改善腹泻、腹胀与消化不良",
                        "dosage", "饭后温水（低于40℃）送服，一次2-4粒，一日2次", "caution", "避免用热水送服，与抗菌药物错开2小时"),
                Map.of("name", "氯雷他定片", "spec", "10mg × 12片/盒", "price", 22.00,
                        "efficacy", "第二代抗组胺抗过敏药，缓解过敏性鼻炎打喷嚏流涕、荨麻疹及皮肤瘙痒红斑",
                        "dosage", "口服，成人一次1片，一日1次", "caution", "嗜睡反应较轻，但驾驶及高空作业者仍需注意"),
                Map.of("name", "糠酸莫米松乳膏", "spec", "10g/支", "price", 29.00,
                        "efficacy", "外用中效糖皮质激素，抗炎止痒抗过敏，用于湿疹、神经性皮炎及过敏性皮炎",
                        "dosage", "外用，取适量薄涂于患处，每日1次", "caution", "避免涂抹眼周及破溃皮肤，连续使用不超过2周"),
                Map.of("name", "双氯芬酸钠凝胶", "spec", "20g/支", "price", 31.50,
                        "efficacy", "外用非甾体消炎镇痛药，快速缓解关节扭伤、肌肉拉伤、颈肩腰腿局部肿痛",
                        "dosage", "外用，按痛处面积取适量轻揉涂抹，一日3-4次", "caution", "仅限完整皮肤外用，切勿接触开放性伤口"),
                Map.of("name", "佐米曲普坦片", "spec", "2.5mg × 3片/盒", "price", 45.00,
                        "efficacy", "选择性5-HT1受体激动剂，用于成人伴或不伴先兆的急性偏头痛发作止痛",
                        "dosage", "偏头痛发作时尽早口服1片，24小时内不超过2片", "caution", "未控制的高血压及冠心病患者禁用")
        );
    }
}
