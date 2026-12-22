package com.codehive.homework.service;

import com.codehive.homework.common.AuthContext;
import com.codehive.homework.common.BizException;
import com.codehive.homework.dto.GradeRequest;
import com.codehive.homework.dto.SubmissionSaveRequest;
import com.codehive.homework.entity.Assignment;
import com.codehive.homework.entity.AssignmentQuestion;
import com.codehive.homework.entity.GradeLog;
import com.codehive.homework.entity.Submission;
import com.codehive.homework.entity.SubmissionAnswer;
import com.codehive.homework.entity.TeachClass;
import com.codehive.homework.mapper.AssignmentMapper;
import com.codehive.homework.mapper.AssignmentQuestionMapper;
import com.codehive.homework.mapper.GradeLogMapper;
import com.codehive.homework.mapper.SubmissionAnswerMapper;
import com.codehive.homework.mapper.SubmissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SubmissionService {

    private static final BigDecimal ZERO = new BigDecimal("0.0");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SubmissionMapper submissionMapper;
    private final SubmissionAnswerMapper submissionAnswerMapper;
    private final AssignmentMapper assignmentMapper;
    private final AssignmentQuestionMapper assignmentQuestionMapper;
    private final GradeLogMapper gradeLogMapper;
    private final PermissionService permissionService;
    private final NotificationService notificationService;

    public static boolean isObjective(String type) {
        return "SINGLE".equals(type) || "MULTIPLE".equals(type) || "JUDGE".equals(type);
    }

    // ---------- 学生：保存草稿 ----------
    @Transactional
    public Map<String, Object> saveDraft(Long assignmentId, SubmissionSaveRequest req) {
        Long uid = AuthContext.userId();
        Assignment a = requirePublished(assignmentId);
        permissionService.assertEnrolled(a.getTeachClassId(), uid);
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(a.getStartTime())) {
            throw new BizException(400, "作业尚未开始，暂不能作答");
        }
        if (now.isAfter(a.getDeadline())) {
            throw new BizException(400, "已超过截止时间，不能再保存草稿");
        }
        Submission exist = submissionMapper.findByAssignmentAndStudent(assignmentId, uid);
        if (exist != null && !"DRAFT".equals(exist.getStatus())) {
            throw new BizException(400, "作业已提交，不能再保存草稿");
        }
        List<AssignmentQuestion> questions = assignmentQuestionMapper.listByAssignment(assignmentId);
        Map<Long, String> answerMap = toAnswerMap(req);

        Submission sub = exist != null ? exist : new Submission();
        sub.setAssignmentId(assignmentId);
        sub.setStudentId(uid);
        sub.setStatus("DRAFT");
        sub.setObjectiveScore(ZERO);
        sub.setSubjectiveScore(ZERO);
        sub.setRawScore(ZERO);
        sub.setTotalScore(ZERO);
        sub.setIsLate(0);
        sub.setSubmittedAt(null);
        sub.setGradedBy(null);
        sub.setGradedAt(null);
        sub.setTeacherComment(null);
        if (exist == null) {
            submissionMapper.insert(sub);
        } else {
            submissionMapper.update(sub);
            submissionAnswerMapper.deleteBySubmission(sub.getId());
        }
        List<SubmissionAnswer> answers = new ArrayList<>();
        for (AssignmentQuestion q : questions) {
            SubmissionAnswer ans = new SubmissionAnswer();
            ans.setSubmissionId(sub.getId());
            ans.setAssignmentQuestionId(q.getId());
            ans.setAnswerText(trimToNull(answerMap.get(q.getId())));
            ans.setIsCorrect(null);
            ans.setScore(ZERO);
            ans.setGraded(0);
            answers.add(ans);
        }
        if (!answers.isEmpty()) {
            submissionAnswerMapper.batchInsert(answers);
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("submissionId", sub.getId());
        map.put("savedAt", now);
        return map;
    }

    // ---------- 学生：正式提交（客观题自动判分） ----------
    @Transactional
    public Map<String, Object> submit(Long assignmentId, SubmissionSaveRequest req) {
        Long uid = AuthContext.userId();
        Assignment a = requirePublished(assignmentId);
        permissionService.assertEnrolled(a.getTeachClassId(), uid);
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(a.getStartTime())) {
            throw new BizException(400, "作业尚未开始，暂不能提交");
        }
        Submission exist = submissionMapper.findByAssignmentAndStudent(assignmentId, uid);
        if (exist != null && !"DRAFT".equals(exist.getStatus())) {
            throw new BizException(400, "作业已提交，请勿重复提交");
        }
        boolean late = now.isAfter(a.getDeadline());
        if (late && (a.getAllowLate() == null || a.getAllowLate() != 1)) {
            throw new BizException(400, "已超过截止时间，无法提交");
        }
        List<AssignmentQuestion> questions = assignmentQuestionMapper.listByAssignment(assignmentId);
        if (questions.isEmpty()) {
            throw new BizException(400, "该作业没有题目");
        }
        Map<Long, String> answerMap = toAnswerMap(req);
        List<SubmissionAnswer> answers = new ArrayList<>();
        BigDecimal objectiveScore = new BigDecimal("0.0");
        boolean hasSubjective = false;
        for (AssignmentQuestion q : questions) {
            SubmissionAnswer ans = new SubmissionAnswer();
            ans.setAssignmentQuestionId(q.getId());
            ans.setAnswerText(trimToNull(answerMap.get(q.getId())));
            if (isObjective(q.getType())) {
                BigDecimal ratio = objectiveRatio(q.getType(), q.getAnswer(), ans.getAnswerText());
                ans.setIsCorrect(ratio.compareTo(BigDecimal.ONE) == 0 ? 1 : 0);
                BigDecimal got = q.getScore().multiply(ratio).setScale(1, RoundingMode.HALF_UP);
                ans.setScore(got);
                ans.setGraded(1);
                objectiveScore = objectiveScore.add(got);
            } else {
                ans.setIsCorrect(null);
                ans.setScore(ZERO);
                ans.setGraded(0);
                hasSubjective = true;
            }
            answers.add(ans);
        }
        objectiveScore = objectiveScore.setScale(1, RoundingMode.HALF_UP);

        Submission sub = exist != null ? exist : new Submission();
        sub.setAssignmentId(assignmentId);
        sub.setStudentId(uid);
        sub.setObjectiveScore(objectiveScore);
        sub.setSubjectiveScore(ZERO);
        sub.setRawScore(objectiveScore);
        sub.setIsLate(late ? 1 : 0);
        sub.setTotalScore(applyPenalty(objectiveScore, late, a.getLatePenalty()));
        sub.setSubmittedAt(now);
        sub.setGradedBy(null);
        sub.setGradedAt(null);
        sub.setTeacherComment(null);
        boolean autoFinish = !hasSubjective;
        sub.setStatus(autoFinish ? "GRADED" : "SUBMITTED");
        if (autoFinish) {
            sub.setGradedAt(now);
        }
        if (exist == null) {
            submissionMapper.insert(sub);
        } else {
            submissionMapper.update(sub);
            submissionAnswerMapper.deleteBySubmission(sub.getId());
        }
        for (SubmissionAnswer ans : answers) {
            ans.setSubmissionId(sub.getId());
        }
        submissionAnswerMapper.batchInsert(answers);

        if (autoFinish) {
            writeLog(sub.getId(), uid, "系统自动判分", "AUTO", null, sub.getTotalScore(),
                    "全部为客观题，提交后自动判分");
            notificationService.send(uid, "作业已自动批改：《" + a.getTitle() + "》",
                    "本次得分 " + fmt(sub.getTotalScore()) + " / " + fmt(a.getTotalScore()) + " 分"
                            + (late ? "（已按迟交规则扣分）" : "") + "。", "GRADE");
        } else {
            notificationService.send(uid, "作业提交成功：《" + a.getTitle() + "》",
                    "客观题已自动判分，主观题等待教师批改。" + (late ? "本次提交标记为迟交。" : ""), "ASSIGNMENT");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("submissionId", sub.getId());
        map.put("autoGraded", autoFinish);
        map.put("status", sub.getStatus());
        map.put("objectiveScore", objectiveScore);
        map.put("isLate", late ? 1 : 0);
        map.put("message", autoFinish ? "提交成功，系统已完成自动判分" : "提交成功，请等待教师批改");
        return map;
    }

    private Assignment requirePublished(Long assignmentId) {
        Assignment a = assignmentMapper.findById(assignmentId);
        if (a == null || "DRAFT".equals(a.getStatus())) {
            throw new BizException(404, "作业不存在或尚未发布");
        }
        if ("CLOSED".equals(a.getStatus())) {
            throw new BizException(400, "作业已关闭，无法再提交");
        }
        return a;
    }

    private Map<Long, String> toAnswerMap(SubmissionSaveRequest req) {
        Map<Long, String> map = new HashMap<>();
        if (req != null && req.getAnswers() != null) {
            for (SubmissionSaveRequest.AnswerItem item : req.getAnswers()) {
                if (item.getAssignmentQuestionId() != null) {
                    map.put(item.getAssignmentQuestionId(), item.getAnswerText());
                }
            }
        }
        return map;
    }

    private String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    // ---------- 自动判分规则 ----------
    public static String normalizeObjective(String type, String raw) {
        if (raw == null) {
            return "";
        }
        return switch (type) {
            case "SINGLE" -> raw.trim().toUpperCase();
            case "JUDGE" -> QuestionService.normalizeJudge(raw);
            case "MULTIPLE" -> QuestionService.normalizeMultiple(raw);
            default -> raw.trim();
        };
    }

    /**
     * 客观题得分比例：单选/判断全对得 1；多选全对得 1、错选得 0、漏选按比例得分。
     */
    public static BigDecimal objectiveRatio(String type, String correctAnswer, String studentAnswer) {
        String std = normalizeObjective(type, correctAnswer);
        String stu = normalizeObjective(type, studentAnswer);
        if (stu.isEmpty() || std.isEmpty()) {
            return BigDecimal.ZERO;
        }
        if ("MULTIPLE".equals(type)) {
            for (char c : stu.toCharArray()) {
                if (std.indexOf(c) < 0) {
                    return BigDecimal.ZERO;
                }
            }
            if (stu.equals(std)) {
                return BigDecimal.ONE;
            }
            return new BigDecimal(stu.length()).divide(new BigDecimal(std.length()), 4, RoundingMode.HALF_UP);
        }
        return stu.equals(std) ? BigDecimal.ONE : BigDecimal.ZERO;
    }

    public static BigDecimal applyPenalty(BigDecimal raw, boolean late, Integer penaltyPercent) {
        BigDecimal result = raw;
        if (late) {
            int p = penaltyPercent == null ? 0 : Math.max(0, Math.min(100, penaltyPercent));
            result = raw.multiply(BigDecimal.valueOf(100 - p)).divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
        }
        return result.setScale(1, RoundingMode.HALF_UP);
    }

    // ---------- 教师 / 助教：批改中心 ----------
    public List<Submission> teacherSearch(Long assignmentId, Long teachClassId, String status, String keyword) {
        String role = AuthContext.role();
        Long uid = AuthContext.userId();
        Long teacherId = null;
        Long assistantId = null;
        if (assignmentId != null) {
            Assignment a = assignmentMapper.findById(assignmentId);
            if (a == null) {
                throw new BizException(404, "作业不存在");
            }
            TeachClass tc = permissionService.requireTeachClass(a.getTeachClassId());
            permissionService.assertCanViewClass(tc);
        } else if ("TEACHER".equals(role)) {
            teacherId = uid;
        } else if ("ASSISTANT".equals(role)) {
            assistantId = uid;
        }
        return submissionMapper.search(assignmentId, teachClassId, teacherId, assistantId, null, status, keyword, true);
    }

    public Map<String, Object> detail(Long id) {
        Submission sub = requireSubmission(id);
        AuthContext.CurrentUser cur = AuthContext.get();
        boolean isStudent = cur.isStudent();
        if (isStudent) {
            if (!sub.getStudentId().equals(cur.id())) {
                throw new BizException(403, "无权查看他人的提交");
            }
        } else {
            TeachClass tc = permissionService.requireTeachClass(sub.getTeachClassId());
            permissionService.assertCanViewClass(tc);
        }
        List<SubmissionAnswer> answers = submissionAnswerMapper.listBySubmission(id);
        List<GradeLog> logs = gradeLogMapper.listBySubmission(id);
        boolean reveal = !isStudent || "GRADED".equals(sub.getStatus());
        if (!reveal) {
            for (SubmissionAnswer ans : answers) {
                ans.setCorrectAnswer(null);
                ans.setAnalysis(null);
                ans.setIsCorrect(null);
                ans.setScore(null);
                ans.setComment(null);
            }
            sub.setTotalScore(null);
            sub.setRawScore(null);
            sub.setObjectiveScore(null);
            sub.setSubjectiveScore(null);
            sub.setTeacherComment(null);
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("submission", sub);
        map.put("answers", answers);
        map.put("logs", isStudent ? List.of() : logs);
        return map;
    }

    private Submission requireSubmission(Long id) {
        Submission sub = submissionMapper.findById(id);
        if (sub == null) {
            throw new BizException(404, "提交记录不存在");
        }
        return sub;
    }

    @Transactional
    public Submission grade(Long id, GradeRequest req) {
        Submission sub = requireSubmission(id);
        TeachClass tc = permissionService.requireTeachClass(sub.getTeachClassId());
        permissionService.assertCanViewClass(tc);
        if (!"SUBMITTED".equals(sub.getStatus()) && !"GRADED".equals(sub.getStatus())) {
            throw new BizException(400, "该提交当前状态不可批改");
        }
        String oldStatus = sub.getStatus();
        BigDecimal oldTotal = sub.getTotalScore();
        List<SubmissionAnswer> answers = submissionAnswerMapper.listBySubmission(id);
        Map<Long, SubmissionAnswer> answerMap = new HashMap<>();
        answers.forEach(ans -> answerMap.put(ans.getId(), ans));
        if (req.getAnswers() != null) {
            for (GradeRequest.GradeItem item : req.getAnswers()) {
                if (item.getAnswerId() == null) {
                    continue;
                }
                SubmissionAnswer ans = answerMap.get(item.getAnswerId());
                if (ans == null) {
                    throw new BizException(400, "提交答案不存在（ID=" + item.getAnswerId() + "）");
                }
                if (isObjective(ans.getQuestionType())) {
                    throw new BizException(400, "客观题由系统自动判分，不能人工打分");
                }
                if (item.getScore() == null) {
                    throw new BizException(400, "请填写主观题得分");
                }
                BigDecimal score = item.getScore().setScale(1, RoundingMode.HALF_UP);
                if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(ans.getMaxScore()) > 0) {
                    throw new BizException(400, "主观题得分应在 0 - " + fmt(ans.getMaxScore()) + " 之间");
                }
                submissionAnswerMapper.grade(ans.getId(), score, item.getComment());
            }
        }
        boolean finish = req.getFinish() == null || req.getFinish();
        List<SubmissionAnswer> fresh = submissionAnswerMapper.listBySubmission(id);
        if (finish) {
            for (SubmissionAnswer ans : fresh) {
                if (!isObjective(ans.getQuestionType()) && (ans.getGraded() == null || ans.getGraded() == 0)) {
                    throw new BizException(400, "仍有主观题未评分，无法完成批改");
                }
            }
        }
        LocalDateTime now = LocalDateTime.now();
        if (req.getTeacherComment() != null) {
            sub.setTeacherComment(req.getTeacherComment());
        }
        if (finish) {
            sub.setStatus("GRADED");
            sub.setGradedBy(AuthContext.userId());
            sub.setGradedAt(now);
        }
        recalcSubmission(sub);
        if (finish) {
            boolean regrade = "GRADED".equals(oldStatus);
            String operator = AuthContext.get().realName();
            String reason = regrade
                    ? (req.getTeacherComment() == null || req.getTeacherComment().isBlank() ? "教师复核并修改成绩" : req.getTeacherComment())
                    : "教师批改完成";
            writeLog(sub.getId(), AuthContext.userId(), operator, regrade ? "REGRADE" : "MANUAL",
                    oldStatus.equals("GRADED") ? oldTotal : null, sub.getTotalScore(), reason);
            if (regrade) {
                notificationService.send(sub.getStudentId(), "作业成绩已更新：《" + sub.getAssignmentTitle() + "》",
                        "教师复核后成绩调整为 " + fmt(sub.getTotalScore()) + " / " + fmt(sub.getAssignmentTotalScore())
                                + " 分，请查看详情。", "GRADE");
            } else {
                notificationService.send(sub.getStudentId(), "作业批改完成：《" + sub.getAssignmentTitle() + "》",
                        "本次得分 " + fmt(sub.getTotalScore()) + " / " + fmt(sub.getAssignmentTotalScore()) + " 分，快去看看评语吧。",
                        "GRADE");
            }
        }
        return submissionMapper.findById(sub.getId());
    }

    /**
     * 根据各题得分重新汇总整份提交（含迟交扣分）。
     */
    public void recalcSubmission(Submission sub) {
        List<SubmissionAnswer> answers = submissionAnswerMapper.listBySubmission(sub.getId());
        BigDecimal objective = new BigDecimal("0.0");
        BigDecimal subjective = new BigDecimal("0.0");
        for (SubmissionAnswer ans : answers) {
            BigDecimal score = ans.getScore() == null ? BigDecimal.ZERO : ans.getScore();
            if (isObjective(ans.getQuestionType())) {
                objective = objective.add(score);
            } else {
                subjective = subjective.add(score);
            }
        }
        objective = objective.setScale(1, RoundingMode.HALF_UP);
        subjective = subjective.setScale(1, RoundingMode.HALF_UP);
        BigDecimal raw = objective.add(subjective).setScale(1, RoundingMode.HALF_UP);
        sub.setObjectiveScore(objective);
        sub.setSubjectiveScore(subjective);
        sub.setRawScore(raw);
        sub.setTotalScore(applyPenalty(raw, sub.getIsLate() != null && sub.getIsLate() == 1, sub.getLatePenalty()));
        submissionMapper.update(sub);
    }

    private void writeLog(Long submissionId, Long operatorId, String operatorName, String changeType,
                          BigDecimal oldScore, BigDecimal newScore, String reason) {
        GradeLog log = new GradeLog();
        log.setSubmissionId(submissionId);
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setChangeType(changeType);
        log.setOldScore(oldScore);
        log.setNewScore(newScore);
        log.setReason(reason);
        gradeLogMapper.insert(log);
    }

    // ---------- 成绩导出 ----------
    public byte[] exportCsv(Long assignmentId) {
        Assignment a = assignmentMapper.findById(assignmentId);
        if (a == null) {
            throw new BizException(404, "作业不存在");
        }
        TeachClass tc = permissionService.requireTeachClass(a.getTeachClassId());
        permissionService.assertCanViewClass(tc);
        StringBuilder sb = new StringBuilder();
        sb.append("学号,姓名,班级,状态,原始分,最终分,是否迟交,提交时间,批改时间,满分\n");
        for (Map<String, Object> row : submissionMapper.listForExport(assignmentId)) {
            sb.append(csv(row.get("studentNo"))).append(',')
                    .append(csv(row.get("studentName"))).append(',')
                    .append(csv(row.get("className"))).append(',')
                    .append(csv(statusLabel((String) row.get("status")))).append(',')
                    .append(csv(row.get("rawScore") == null ? "" : row.get("rawScore").toString())).append(',')
                    .append(csv(row.get("totalScore") == null ? "" : row.get("totalScore").toString())).append(',')
                    .append(csv(row.get("isLate") != null && "1".equals(row.get("isLate").toString()) ? "是" : "否")).append(',')
                    .append(csv(formatTime(row.get("submittedAt")))).append(',')
                    .append(csv(formatTime(row.get("gradedAt")))).append(',')
                    .append(csv(fmt(a.getTotalScore()))).append('\n');
        }
        byte[] bom = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] body = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[bom.length + body.length];
        System.arraycopy(bom, 0, out, 0, bom.length);
        System.arraycopy(body, 0, out, bom.length, body.length);
        return out;
    }

    private String statusLabel(String status) {
        if (status == null) {
            return "未提交";
        }
        return switch (status) {
            case "DRAFT" -> "草稿";
            case "SUBMITTED" -> "待批改";
            case "GRADED" -> "已批改";
            default -> status;
        };
    }

    private String formatTime(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof LocalDateTime dt) {
            return dt.format(FMT);
        }
        return value.toString().replace('T', ' ');
    }

    private String csv(Object v) {
        String s = v == null ? "" : v.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private String fmt(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }
}