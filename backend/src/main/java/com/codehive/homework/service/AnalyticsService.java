package com.codehive.homework.service;

import com.codehive.homework.common.AuthContext;
import com.codehive.homework.entity.Assignment;
import com.codehive.homework.entity.TeachClass;
import com.codehive.homework.mapper.AnalyticsMapper;
import com.codehive.homework.mapper.AppealMapper;
import com.codehive.homework.mapper.AssignmentMapper;
import com.codehive.homework.mapper.ClazzMapper;
import com.codehive.homework.mapper.CourseMapper;
import com.codehive.homework.mapper.MajorMapper;
import com.codehive.homework.mapper.NotificationMapper;
import com.codehive.homework.mapper.SubmissionMapper;
import com.codehive.homework.mapper.TeachClassMapper;
import com.codehive.homework.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final AnalyticsMapper analyticsMapper;
    private final TeachClassMapper teachClassMapper;
    private final AssignmentMapper assignmentMapper;
    private final SubmissionMapper submissionMapper;
    private final AppealMapper appealMapper;
    private final MajorMapper majorMapper;
    private final ClazzMapper clazzMapper;
    private final CourseMapper courseMapper;
    private final UserMapper userMapper;
    private final NotificationMapper notificationMapper;
    private final AssignmentService assignmentService;
    private final PermissionService permissionService;

    /** 教师 / 助教 / 管理员查看教学班学情 */
    public Map<String, Object> classOverview(Long teachClassId) {
        TeachClass tc = permissionService.requireTeachClass(teachClassId);
        permissionService.assertCanViewClass(tc);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("teachClass", tc);
        result.put("studentCount", tc.getStudentCount());
        Map<String, Object> avg = analyticsMapper.classAvgRate(teachClassId);
        result.put("avgRate", avg == null ? 0 : avg.get("avgRate"));
        result.put("avgRawRate", avg == null ? 0 : avg.get("avgRawRate"));
        result.put("gradedCount", avg == null ? 0 : avg.get("gradedCount"));

        Map<String, Object> rawStatus = analyticsMapper.classSubmissionStatus(teachClassId);
        long expected = toLong(rawStatus == null ? null : rawStatus.get("expected"));
        long graded = toLong(rawStatus == null ? null : rawStatus.get("graded"));
        long submitted = toLong(rawStatus == null ? null : rawStatus.get("submitted"));
        long draft = toLong(rawStatus == null ? null : rawStatus.get("draft"));
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("expected", expected);
        status.put("graded", graded);
        status.put("submitted", submitted);
        status.put("draft", draft);
        status.put("notSubmitted", Math.max(0, expected - graded - submitted - draft));
        result.put("submissionStatus", status);

        result.put("distribution", analyticsMapper.classDistribution(teachClassId));
        result.put("knowledge", analyticsMapper.classKnowledge(teachClassId));
        result.put("ranking", analyticsMapper.classRanking(teachClassId));
        result.put("assignments", analyticsMapper.classAssignmentStats(teachClassId));
        return result;
    }

    /** 管理员驾驶舱 */
    public Map<String, Object> adminDashboard() {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("majorCount", majorMapper.listAll().size());
        stats.put("classCount", clazzMapper.listAll().size());
        stats.put("courseCount", courseMapper.listAll().size());
        stats.put("studentCount", userMapper.countStudents());
        stats.put("teacherCount", userMapper.countActiveByRole("TEACHER"));
        stats.put("assistantCount", userMapper.countActiveByRole("ASSISTANT"));
        stats.put("teachClassCount", teachClassMapper.countAll());
        stats.put("assignmentCount", assignmentMapper.countAll());
        stats.put("submissionCount", submissionMapper.countSubmittedAll());
        stats.put("gradedCount", submissionMapper.countGradedAll());
        stats.put("pendingGradeCount", submissionMapper.countPendingGradeAll());
        stats.put("pendingAppealCount", appealMapper.countPendingAll());
        result.put("stats", stats);
        result.put("majorStats", analyticsMapper.majorStats());
        result.put("courseStats", analyticsMapper.courseStats());
        result.put("semesterStats", teachClassMapper.semesterStats());
        result.put("distribution", analyticsMapper.overallDistribution());
        List<Assignment> all = assignmentMapper.search(null, null, null, null, null);
        result.put("recentAssignments", new ArrayList<>(all.subList(0, Math.min(8, all.size()))));
        return result;
    }

    /** 教师 / 助教工作台 */
    public Map<String, Object> teacherDashboard() {
        Long uid = AuthContext.userId();
        List<TeachClass> teachClasses = AuthContext.get().isAssistant()
                ? teachClassMapper.listByAssistant(uid)
                : teachClassMapper.listByTeacher(uid);
        int assignmentCount = teachClasses.stream().mapToInt(tc -> tc.getAssignmentCount() == null ? 0 : tc.getAssignmentCount()).sum();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("teachClasses", teachClasses);
        result.put("teachClassCount", teachClasses.size());
        result.put("assignmentCount", assignmentCount);
        result.put("studentCount", analyticsMapper.countStudentsOfUser(uid));
        result.put("pendingGradeCount", submissionMapper.countPendingGradeForUser(uid));
        result.put("pendingAppealCount", appealMapper.countPendingForUser(uid));
        result.put("recentAssignments", assignmentMapper.recentForTeacher(uid));
        return result;
    }

    /** 学生个人学情 */
    public Map<String, Object> studentAnalytics() {
        Long uid = AuthContext.userId();
        List<Map<String, Object>> trend = analyticsMapper.studentTrend(uid);
        List<Map<String, Object>> knowledge = analyticsMapper.studentKnowledge(uid);
        List<Map<String, Object>> wrongKp = analyticsMapper.wrongKpStats(uid, null);
        List<Assignment> assignments = assignmentMapper.listForStudent(uid);
        LocalDateTimeNow now = new LocalDateTimeNow();
        long todo = 0;
        long submitted = 0;
        long graded = 0;
        for (Assignment a : assignments) {
            a.setDisplayStatus(AssignmentService.computeDisplayStatus(a, now.value));
            if ("TODO".equals(a.getDisplayStatus()) || "UPCOMING".equals(a.getDisplayStatus())) {
                todo++;
            } else if ("SUBMITTED".equals(a.getDisplayStatus())) {
                submitted++;
            } else if ("GRADED".equals(a.getDisplayStatus())) {
                graded++;
            }
        }
        int wrongCount = wrongKp.stream().mapToInt(m -> (int) toLong(m.get("wrongCount"))).sum();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("gradedCount", trend.size());
        result.put("avgRate", averageRate(trend));
        result.put("trend", trend);
        result.put("knowledge", knowledge);
        result.put("wrongKp", wrongKp);
        result.put("wrongCount", wrongCount);
        result.put("todoCount", todo);
        result.put("submittedCount", submitted);
        result.put("gradedTodoCount", graded);
        return result;
    }

    /** 学生首页工作台 */
    public Map<String, Object> studentDashboard() {
        Long uid = AuthContext.userId();
        List<Assignment> assignments = assignmentService.listForStudent();
        List<Assignment> todoList = new ArrayList<>();
        for (Assignment a : assignments) {
            if ("TODO".equals(a.getDisplayStatus()) || "UPCOMING".equals(a.getDisplayStatus())) {
                todoList.add(a);
            }
        }
        todoList.sort(Comparator.comparing(Assignment::getDeadline));
        List<Map<String, Object>> trend = analyticsMapper.studentTrend(uid);
        List<Map<String, Object>> recentGraded = new ArrayList<>(trend);
        java.util.Collections.reverse(recentGraded);
        if (recentGraded.size() > 5) {
            recentGraded = new ArrayList<>(recentGraded.subList(0, 5));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("todoCount", todoList.size());
        result.put("todoList", new ArrayList<>(todoList.subList(0, Math.min(5, todoList.size()))));
        result.put("gradedCount", trend.size());
        result.put("avgRate", averageRate(trend));
        result.put("recentGraded", recentGraded);
        result.put("knowledge", analyticsMapper.studentKnowledge(uid));
        result.put("unread", notificationMapper.unreadCount(uid));
        result.put("wrongCount", analyticsMapper.wrongKpStats(uid, null).stream().mapToInt(m -> (int) toLong(m.get("wrongCount"))).sum());
        return result;
    }

    /** 单次作业的逐题得分统计（教师批改页使用） */
    public List<Map<String, Object>> assignmentQuestionStats(Long assignmentId) {
        Assignment a = assignmentMapper.findById(assignmentId);
        if (a == null) {
            throw new com.codehive.homework.common.BizException(404, "作业不存在");
        }
        TeachClass tc = permissionService.requireTeachClass(a.getTeachClassId());
        permissionService.assertCanViewClass(tc);
        return analyticsMapper.questionStats(assignmentId);
    }

    /** 学生错题本 */
    public Map<String, Object> wrongBook(Long courseId) {
        Long uid = AuthContext.userId();
        List<Map<String, Object>> list = analyticsMapper.wrongBook(uid, courseId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", list);
        result.put("total", list.size());
        result.put("knowledge", analyticsMapper.wrongKpStats(uid, courseId));
        return result;
    }

    private BigDecimal averageRate(List<Map<String, Object>> trend) {
        if (trend.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        for (Map<String, Object> row : trend) {
            Object v = row.get("rate");
            if (v != null) {
                sum = sum.add(new BigDecimal(v.toString()));
                count++;
            }
        }
        if (count == 0) {
            return BigDecimal.ZERO;
        }
        return sum.divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP);
    }

    private long toLong(Object v) {
        if (v == null) {
            return 0L;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(v.toString());
    }

    private static class LocalDateTimeNow {
        final java.time.LocalDateTime value = java.time.LocalDateTime.now();
    }
}