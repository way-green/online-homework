package com.codehive.homework.service;

import com.codehive.homework.common.AuthContext;
import com.codehive.homework.common.BizException;
import com.codehive.homework.common.PageResult;
import com.codehive.homework.entity.KnowledgePoint;
import com.codehive.homework.entity.Question;
import com.codehive.homework.mapper.CourseMapper;
import com.codehive.homework.mapper.KnowledgePointMapper;
import com.codehive.homework.mapper.QuestionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class QuestionService {

    private static final Set<String> TYPES = Set.of("SINGLE", "MULTIPLE", "JUDGE", "SHORT", "CODE");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final QuestionMapper questionMapper;
    private final KnowledgePointMapper knowledgePointMapper;
    private final CourseMapper courseMapper;

    // ---------- 知识点 ----------
    public List<KnowledgePoint> listKnowledgePoints(Long courseId) {
        return knowledgePointMapper.listByCourse(courseId);
    }

    public KnowledgePoint saveKnowledgePoint(KnowledgePoint kp) {
        if (kp.getCourseId() == null || courseMapper.findById(kp.getCourseId()) == null) {
            throw new BizException(400, "请选择有效的课程");
        }
        if (kp.getName() == null || kp.getName().isBlank()) {
            throw new BizException(400, "知识点名称不能为空");
        }
        kp.setName(kp.getName().trim());
        if (knowledgePointMapper.countByName(kp.getCourseId(), kp.getName(), kp.getId()) > 0) {
            throw new BizException(400, "该课程下已存在同名知识点");
        }
        if (kp.getSortOrder() == null) {
            kp.setSortOrder(0);
        }
        if (kp.getId() == null) {
            knowledgePointMapper.insert(kp);
        } else {
            knowledgePointMapper.update(kp);
        }
        return knowledgePointMapper.findById(kp.getId());
    }

    public void deleteKnowledgePoint(Long id) {
        if (knowledgePointMapper.countQuestions(id) > 0) {
            throw new BizException(400, "该知识点下仍有题目，无法删除");
        }
        knowledgePointMapper.delete(id);
    }

    // ---------- 题库 ----------
    public PageResult<Question> pageQuestions(Long courseId, Long knowledgePointId, String type,
                                              Integer difficulty, String keyword, int page, int size) {
        List<Question> all = questionMapper.search(courseId, knowledgePointId, type, difficulty, keyword);
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 100);
        int from = Math.min((p - 1) * s, all.size());
        int to = Math.min(from + s, all.size());
        return PageResult.of(new ArrayList<>(all.subList(from, to)), all.size(), p, s);
    }

    public Question getQuestion(Long id) {
        Question q = questionMapper.findById(id);
        if (q == null) {
            throw new BizException(404, "题目不存在");
        }
        return q;
    }

    public Question createQuestion(Question q) {
        validate(q);
        q.setCreatedBy(AuthContext.userId());
        questionMapper.insert(q);
        return questionMapper.findById(q.getId());
    }

    public Question updateQuestion(Long id, Question q) {
        Question exist = questionMapper.findById(id);
        if (exist == null) {
            throw new BizException(404, "题目不存在");
        }
        q.setId(id);
        validate(q);
        questionMapper.update(q);
        return questionMapper.findById(id);
    }

    public void deleteQuestion(Long id) {
        // 作业题目采用快照存储，删除题库题目不影响历史作业
        questionMapper.delete(id);
    }

    private void validate(Question q) {
        if (q.getType() == null || !TYPES.contains(q.getType())) {
            throw new BizException(400, "题型不合法");
        }
        if (q.getCourseId() == null || courseMapper.findById(q.getCourseId()) == null) {
            throw new BizException(400, "请选择有效的课程");
        }
        if (q.getKnowledgePointId() != null) {
            KnowledgePoint kp = knowledgePointMapper.findById(q.getKnowledgePointId());
            if (kp == null || !kp.getCourseId().equals(q.getCourseId())) {
                throw new BizException(400, "知识点必须属于所选课程");
            }
        }
        if (q.getStem() == null || q.getStem().isBlank()) {
            throw new BizException(400, "题干不能为空");
        }
        if (q.getDifficulty() == null || q.getDifficulty() < 1 || q.getDifficulty() > 3) {
            q.setDifficulty(2);
        }
        if (q.getDefaultScore() == null || q.getDefaultScore().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(400, "默认分值必须大于 0");
        }
        String answer = q.getAnswer() == null ? "" : q.getAnswer().trim();
        switch (q.getType()) {
            case "SINGLE" -> {
                List<String> keys = optionKeys(q.getOptionsJson());
                if (keys.size() < 2) {
                    throw new BizException(400, "单选题至少需要两个选项");
                }
                answer = answer.toUpperCase();
                if (!keys.contains(answer)) {
                    throw new BizException(400, "单选题正确答案必须是选项之一");
                }
                q.setAnswer(answer);
                q.setLanguage(null);
            }
            case "MULTIPLE" -> {
                List<String> keys = optionKeys(q.getOptionsJson());
                if (keys.size() < 2) {
                    throw new BizException(400, "多选题至少需要两个选项");
                }
                String norm = normalizeMultiple(answer);
                if (norm.isEmpty()) {
                    throw new BizException(400, "请设置多选题正确答案");
                }
                for (char c : norm.toCharArray()) {
                    if (!keys.contains(String.valueOf(c))) {
                        throw new BizException(400, "多选题正确答案必须来自选项");
                    }
                }
                q.setAnswer(norm);
                q.setLanguage(null);
            }
            case "JUDGE" -> {
                String norm = normalizeJudge(answer);
                if (norm.isEmpty()) {
                    throw new BizException(400, "判断题答案只能为 T（正确）或 F（错误）");
                }
                q.setAnswer(norm);
                q.setLanguage(null);
            }
            case "SHORT" -> {
                q.setOptionsJson(null);
                q.setLanguage(null);
                q.setAnswer(answer);
            }
            case "CODE" -> {
                q.setOptionsJson(null);
                if (q.getLanguage() == null || q.getLanguage().isBlank()) {
                    throw new BizException(400, "编程题请选择编程语言");
                }
                q.setLanguage(q.getLanguage().trim());
                q.setAnswer(answer);
            }
            default -> throw new BizException(400, "题型不合法");
        }
    }

    private List<String> optionKeys(String optionsJson) {
        List<String> keys = new ArrayList<>();
        if (optionsJson == null || optionsJson.isBlank()) {
            return keys;
        }
        try {
            JsonNode arr = MAPPER.readTree(optionsJson);
            if (arr.isArray()) {
                for (JsonNode n : arr) {
                    String key = n.path("key").asText("").trim().toUpperCase();
                    String text = n.path("text").asText("").trim();
                    if (key.isEmpty() || text.isEmpty()) {
                        throw new BizException(400, "每个选项都需要填写编号与内容");
                    }
                    if (keys.contains(key)) {
                        throw new BizException(400, "选项编号不能重复");
                    }
                    keys.add(key);
                }
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(400, "选项格式错误");
        }
        return keys;
    }

    public static String normalizeMultiple(String raw) {
        if (raw == null) {
            return "";
        }
        TreeSet<Character> set = new TreeSet<>();
        for (char c : raw.toUpperCase().toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                set.add(c);
            }
        }
        StringBuilder sb = new StringBuilder();
        set.forEach(sb::append);
        return sb.toString();
    }

    public static String normalizeJudge(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim().toUpperCase();
        if ("T".equals(s) || "TRUE".equals(s)) {
            return "T";
        }
        if ("F".equals(s) || "FALSE".equals(s)) {
            return "F";
        }
        return "";
    }
}