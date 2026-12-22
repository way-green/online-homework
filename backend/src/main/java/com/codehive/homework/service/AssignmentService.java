package com.codehive.homework.service;

import com.codehive.homework.common.AuthContext;
import com.codehive.homework.common.BizException;
import com.codehive.homework.common.PageResult;
import com.codehive.homework.dto.AssignmentSaveRequest;
import com.codehive.homework.entity.Assignment;
import com.codehive.homework.entity.AssignmentQuestion;
import com.codehive.homework.entity.Question;
import com.codehive.homework.entity.Submission;
import com.codehive.homework.entity.SubmissionAnswer;
import com.codehive.homework.entity.TeachClass;
import com.codehive.homework.entity.User;
import com.codehive.homework.mapper.AssignmentMapper;
import com.codehive.homework.mapper.AssignmentQuestionMapper;
import com.codehive.homework.mapper.QuestionMapper;
import com.codehive.homework.mapper.SubmissionAnswerMapper;
import com.codehive.homework.mapper.SubmissionMapper;
import com.codehive.homework.mapper.TeachClassMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AssignmentMapper assignmentMapper;
    private final AssignmentQuestionMapper assignmentQuestionMapper;
    private final QuestionMapper questionMapper;
    private final TeachClassMapper teachClassMapper;
    private final SubmissionMapper submissionMapper;
    private final SubmissionAnswerMapper submissionAnswerMapper;
    private final PermissionService permissionService;
    private final NotificationService notificationService;

    // ---------- 教师 / 助教 / 管理员端 ----------
    public PageResult<Assignment> pageAssignments(Long teachClassId, String status, String keyword, int page, int size) {
        String role = AuthContext.role();
        Long uid = AuthContext.userId();
        Long teacherId = "TEACHER".equals(role) ? uid : null;
        Long assistantId = "ASSISTANT".equals(role) ? uid : null;
        List<Assignment> all = assignmentMapper.search(teachClassId, status, keyword, teacherId, assistantId);
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 100);
        int from = Math.min((p - 1) * s, all.size());
        int to = Math.min(from + s, all.size());
        return PageResult.of(new ArrayList<>(all.subList(from, to)), all.size(), p, s);
    }

    public Map<String, Object> getDetail(Long id) {
        Assignment assignment = requireAssignment(id);
        TeachClass tc = permissionService.requireTeachClass(assignment.getTeachClassId());
        permissionService.assertCanViewClass(tc);
        List<AssignmentQuestion> questions = assignmentQuestionMapper.listByAssignment(id);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("assignment", assignment);
        map.put("questions", questions);
        return map;
    }

    private Assignment requireAssignment(Long id) {
        Assignment a = assignmentMapper.findById(id);
        if (a == null) {
            throw new BizException(404, "作业不存在");
        }
        return a;
    }

    @Transactional
    public Assignment create(AssignmentSaveRequest req) {
        TeachClass tc = permissionService.requireTeachClass(req.getTeachClassId());
        permissionService.assertCanEditClass(tc);
        BigDecimal totalScore = validateAndSum(req, tc.getCourseId());
        Assignment a = new Assignment();
        applyRequest(a, req, totalScore);
        a.setStatus("DRAFT");
        a.setCreatedBy(AuthContext.userId());
        assignmentMapper.insert(a);
        saveSnapshots(a.getId(), req.getQuestions());
        return assignmentMapper.findById(a.getId());
    }

    @Transactional
    public Assignment update(Long id, AssignmentSaveRequest req) {
        Assignment exist = requireAssignment(id);
        if (!"DRAFT".equals(exist.getStatus())) {
            throw new BizException(400, "已发布的作业不能再修改题目与设置");
        }
        TeachClass tc = permissionService.requireTeachClass(req.getTeachClassId());
        permissionService.assertCanEditClass(tc);
        BigDecimal totalScore = validateAndSum(req, tc.getCourseId());
        Assignment a = new Assignment();
        a.setId(id);
        applyRequest(a, req, totalScore);
        assignmentMapper.update(a);
        assignmentQuestionMapper.deleteByAssignment(id);
        saveSnapshots(id, req.getQuestions());
        return assignmentMapper.findById(id);
    }

    private void applyRequest(Assignment a, AssignmentSaveRequest req, BigDecimal totalScore) {
        a.setTeachClassId(req.getTeachClassId());
        a.setTitle(req.getTitle().trim());
        a.setDescription(req.getDescription());
        a.setStartTime(req.getStartTime());
        a.setDeadline(req.getDeadline());
        a.setAllowLate(req.getAllowLate() == null ? 0 : req.getAllowLate());
        a.setLatePenalty(req.getLatePenalty() == null ? 0 : req.getLatePenalty());
        a.setShuffleQuestions(req.getShuffleQuestions() == null ? 0 : req.getShuffleQuestions());
        a.setTotalScore(totalScore);
    }

    private BigDecimal validateAndSum(AssignmentSaveRequest req, Long courseId) {
        if (!req.getDeadline().isAfter(req.getStartTime())) {
            throw new BizException(400, "截止时间必须晚于开始时间");
        }
        int allowLate = req.getAllowLate() == null ? 0 : req.getAllowLate();
        int penalty = req.getLatePenalty() == null ? 0 : req.getLatePenalty();
        if (allowLate == 1 && (penalty < 0 || penalty > 100)) {
            throw new BizException(400, "迟交扣分比例应在 0-100 之间");
        }
        if (req.getQuestions() == null || req.getQuestions().isEmpty()) {
            throw new BizException(400, "请至少选择一道题目");
        }
        Set<Long> seen = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        for (AssignmentSaveRequest.QuestionItem item : req.getQuestions()) {
            if (item.getQuestionId() == null || item.getScore() == null) {
                throw new BizException(400, "题目与分值不能为空");
            }
            if (item.getScore().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(400, "题目分值必须大于 0");
            }
            if (!seen.add(item.getQuestionId())) {
                throw new BizException(400, "同一道题目不能重复加入作业");
            }
            Question q = questionMapper.findById(item.getQuestionId());
            if (q == null) {
                throw new BizException(400, "所选题目不存在（ID=" + item.getQuestionId() + "）");
            }
            if (!q.getCourseId().equals(courseId)) {
                throw new BizException(400, "题目「" + abbreviate(q.getStem()) + "」不属于该教学班的课程题库");
            }
            total = total.add(item.getScore());
        }
        return total.setScale(1, java.math.RoundingMode.HALF_UP);
    }

    private String abbreviate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 16 ? s.substring(0, 16) + "…" : s;
    }

    private void saveSnapshots(Long assignmentId, List<AssignmentSaveRequest.QuestionItem> items) {
        int order = 1;
        for (AssignmentSaveRequest.QuestionItem item : items) {
            Question q = questionMapper.findById(item.getQuestionId());
            AssignmentQuestion aq = new AssignmentQuestion();
            aq.setAssignmentId(assignmentId);
            aq.setQuestionId(q.getId());
            aq.setType(q.getType());
            aq.setKnowledgePointId(q.getKnowledgePointId());
            aq.setKnowledgePointName(q.getKnowledgePointName());
            aq.setDifficulty(q.getDifficulty());
            aq.setStem(q.getStem());
            aq.setOptionsJson(q.getOptionsJson());
            aq.setAnswer(q.getAnswer());
            aq.setAnalysis(q.getAnalysis());
            aq.setLanguage(q.getLanguage());
            aq.setScore(item.getScore().setScale(1, java.math.RoundingMode.HALF_UP));
            aq.setSortOrder(order++);
            assignmentQuestionMapper.insert(aq);
        }
    }

    @Transactional
    public void publish(Long id) {
        Assignment a = requireAssignment(id);
        if (!"DRAFT".equals(a.getStatus())) {
            throw new BizException(400, "只有草稿状态的作业可以发布");
        }
        TeachClass tc = permissionService.requireTeachClass(a.getTeachClassId());
        permissionService.assertCanEditClass(tc);
        List<AssignmentQuestion> questions = assignmentQuestionMapper.listByAssignment(id);
        if (questions.isEmpty()) {
            throw new BizException(400, "作业中没有题目，无法发布");
        }
        if (!a.getDeadline().isAfter(LocalDateTime.now())) {
            throw new BizException(400, "截止时间已过，请先修改截止时间再发布");
        }
        assignmentMapper.updateStatus(id, "PUBLISHED", LocalDateTime.now());
        for (User stu : teachClassMapper.listStudents(a.getTeachClassId())) {
            notificationService.send(stu.getId(), "新作业发布：《" + a.getTitle() + "》",
                    "课程「" + tc.getCourseName() + "」发布了新作业，截止时间 " + a.getDeadline().format(FMT)
                            + "，共 " + questions.size() + " 题，满分 " + a.getTotalScore().stripTrailingZeros().toPlainString() + " 分。",
                    "ASSIGNMENT");
        }
    }

    public void close(Long id) {
        Assignment a = requireAssignment(id);
        if (!"PUBLISHED".equals(a.getStatus())) {
            throw new BizException(400, "只有已发布的作业可以截止/归档");
        }
        TeachClass tc = permissionService.requireTeachClass(a.getTeachClassId());
        permissionService.assertCanEditClass(tc);
        assignmentMapper.updateStatus(id, "CLOSED", a.getPublishedAt());
    }

    @Transactional
    public void delete(Long id) {
        Assignment a = requireAssignment(id);
        if (!"DRAFT".equals(a.getStatus())) {
            throw new BizException(400, "已发布的作业不能删除，只能关闭");
        }
        TeachClass tc = permissionService.requireTeachClass(a.getTeachClassId());
        permissionService.assertCanEditClass(tc);
        assignmentQuestionMapper.deleteByAssignment(id);
        assignmentMapper.delete(id);
    }

    // ---------- 学生端 ----------
    public List<Assignment> listForStudent() {
        Long uid = AuthContext.userId();
        List<Assignment> list = assignmentMapper.listForStudent(uid);
        LocalDateTime now = LocalDateTime.now();
        list.forEach(a -> a.setDisplayStatus(computeDisplayStatus(a, now)));
        return list;
    }

    public static String computeDisplayStatus(Assignment a, LocalDateTime now) {
        String sub = a.getSubmissionStatus();
        if ("GRADED".equals(sub)) {
            return "GRADED";
        }
        if ("SUBMITTED".equals(sub)) {
            return "SUBMITTED";
        }
        if (!"PUBLISHED".equals(a.getStatus())) {
            return "CLOSED";
        }
        if (now.isBefore(a.getStartTime())) {
            return "UPCOMING";
        }
        if (!now.isAfter(a.getDeadline())) {
            return "TODO";
        }
        if (a.getAllowLate() != null && a.getAllowLate() == 1) {
            return "TODO";
        }
        return "EXPIRED";
    }

    public Map<String, Object> studentDetail(Long id) {
        Long uid = AuthContext.userId();
        Assignment a = requireAssignment(id);
        if ("DRAFT".equals(a.getStatus())) {
            throw new BizException(404, "作业不存在或尚未发布");
        }
        permissionService.assertEnrolled(a.getTeachClassId(), uid);
        List<AssignmentQuestion> questions = assignmentQuestionMapper.listByAssignment(id);
        Submission submission = submissionMapper.findByAssignmentAndStudent(id, uid);
        List<SubmissionAnswer> answers = submission == null ? new ArrayList<>() : submissionAnswerMapper.listBySubmission(submission.getId());
        boolean reveal = submission != null && "GRADED".equals(submission.getStatus());
        if (!reveal) {
            for (AssignmentQuestion q : questions) {
                q.setAnswer(null);
                q.setAnalysis(null);
            }
            for (SubmissionAnswer ans : answers) {
                ans.setCorrectAnswer(null);
                ans.setAnalysis(null);
                ans.setIsCorrect(null);
                ans.setScore(null);
                ans.setComment(null);
            }
            if (submission != null) {
                submission.setTotalScore(null);
                submission.setRawScore(null);
                submission.setObjectiveScore(null);
                submission.setSubjectiveScore(null);
                submission.setTeacherComment(null);
                submission.setGradedAt(null);
            }
        }
        // 补充该学生视角下的状态与成绩字段（供前端作答 / 待批改 / 已批改三种模式判断）
        Assignment mine = assignmentMapper.listForStudent(uid).stream()
                .filter(x -> x.getId().equals(id)).findFirst().orElse(null);
        if (mine != null) {
            a.setSubmissionId(mine.getSubmissionId());
            a.setSubmissionStatus(mine.getSubmissionStatus());
            if ("GRADED".equals(mine.getSubmissionStatus())) {
                a.setMyScore(mine.getMyScore());
                a.setMyRawScore(mine.getMyRawScore());
                a.setMyLate(mine.getMyLate());
            }
            a.setDisplayStatus(computeDisplayStatus(mine, LocalDateTime.now()));
        } else {
            a.setDisplayStatus(computeDisplayStatus(a, LocalDateTime.now()));
        }
        if (submission != null && "GRADED".equals(submission.getStatus()) && submission.getTotalScore() != null) {
            a.setMyRank(submissionMapper.countGradedAhead(id, submission.getTotalScore()));
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("assignment", a);
        map.put("questions", questions);
        map.put("submission", submission);
        map.put("answers", answers);
        map.put("serverTime", LocalDateTime.now());
        return map;
    }
}