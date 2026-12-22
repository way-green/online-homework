package com.codehive.homework.service;

import com.codehive.homework.common.AuthContext;
import com.codehive.homework.common.BizException;
import com.codehive.homework.dto.AppealCreateRequest;
import com.codehive.homework.dto.AppealHandleRequest;
import com.codehive.homework.entity.Appeal;
import com.codehive.homework.entity.AssignmentQuestion;
import com.codehive.homework.entity.GradeLog;
import com.codehive.homework.entity.Submission;
import com.codehive.homework.entity.SubmissionAnswer;
import com.codehive.homework.entity.TeachClass;
import com.codehive.homework.mapper.AppealMapper;
import com.codehive.homework.mapper.AssignmentQuestionMapper;
import com.codehive.homework.mapper.GradeLogMapper;
import com.codehive.homework.mapper.SubmissionAnswerMapper;
import com.codehive.homework.mapper.SubmissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppealService {

    private final AppealMapper appealMapper;
    private final SubmissionMapper submissionMapper;
    private final SubmissionAnswerMapper submissionAnswerMapper;
    private final AssignmentQuestionMapper assignmentQuestionMapper;
    private final GradeLogMapper gradeLogMapper;
    private final SubmissionService submissionService;
    private final PermissionService permissionService;
    private final NotificationService notificationService;

    @Transactional
    public Appeal create(AppealCreateRequest req) {
        Long uid = AuthContext.userId();
        Submission sub = submissionMapper.findById(req.getSubmissionId());
        if (sub == null || !sub.getStudentId().equals(uid)) {
            throw new BizException(404, "提交记录不存在");
        }
        if (!"GRADED".equals(sub.getStatus())) {
            throw new BizException(400, "作业尚未批改完成，暂不能申请复核");
        }
        AssignmentQuestion aq = assignmentQuestionMapper.findById(req.getQuestionId());
        if (aq == null || !aq.getAssignmentId().equals(sub.getAssignmentId())) {
            throw new BizException(400, "申诉的题目不属于本次作业");
        }
        if (SubmissionService.isObjective(aq.getType())) {
            throw new BizException(400, "客观题由系统自动判分，如对答案有疑问请联系教师线下核实");
        }
        List<SubmissionAnswer> answers = submissionAnswerMapper.listBySubmission(sub.getId());
        SubmissionAnswer target = answers.stream()
                .filter(x -> x.getAssignmentQuestionId().equals(req.getQuestionId())).findFirst().orElse(null);
        if (target == null || target.getGraded() == null || target.getGraded() == 0) {
            throw new BizException(400, "该题尚未评分，无法申诉");
        }
        if (appealMapper.countPendingSame(sub.getId(), req.getQuestionId()) > 0) {
            throw new BizException(400, "该题已有正在处理中的复核申请，请耐心等待");
        }
        Appeal appeal = new Appeal();
        appeal.setSubmissionId(sub.getId());
        appeal.setStudentId(uid);
        appeal.setQuestionId(req.getQuestionId());
        appeal.setReason(req.getReason().trim());
        appealMapper.insert(appeal);
        TeachClass tc = permissionService.requireTeachClass(sub.getTeachClassId());
        notificationService.send(tc.getTeacherId(), "新的成绩复核申请：《" + sub.getAssignmentTitle() + "》",
                "学生 " + AuthContext.get().realName() + " 对一道主观题的评分提出复核申请，请及时处理。", "APPEAL");
        return appealMapper.findById(appeal.getId());
    }

    public List<Appeal> myAppeals() {
        return appealMapper.search(AuthContext.userId(), null, null);
    }

    public List<Appeal> listForHandler(String status) {
        if (AuthContext.get().isAdmin()) {
            return appealMapper.search(null, null, status);
        }
        return appealMapper.search(null, AuthContext.userId(), status);
    }

    @Transactional
    public Appeal handle(Long id, AppealHandleRequest req) {
        Appeal appeal = appealMapper.findById(id);
        if (appeal == null) {
            throw new BizException(404, "申诉记录不存在");
        }
        TeachClass tc = permissionService.requireTeachClass(appeal.getTeachClassId());
        permissionService.assertCanViewClass(tc);
        if (!"PENDING".equals(appeal.getStatus())) {
            throw new BizException(400, "该申诉已处理，不能重复处理");
        }
        boolean accept = Boolean.TRUE.equals(req.getAccept());
        String reply = req.getReply().trim();
        LocalDateTime now = LocalDateTime.now();
        Submission sub = submissionMapper.findById(appeal.getSubmissionId());
        if (accept) {
            BigDecimal adjust = req.getAdjustScore();
            if (adjust == null) {
                throw new BizException(400, "同意改分时必须填写调整后的题目得分");
            }
            adjust = adjust.setScale(1, RoundingMode.HALF_UP);
            if (adjust.compareTo(BigDecimal.ZERO) < 0 || adjust.compareTo(appeal.getMaxScore()) > 0) {
                throw new BizException(400, "调整后的得分应在 0 - " + appeal.getMaxScore().stripTrailingZeros().toPlainString() + " 之间");
            }
            List<SubmissionAnswer> answers = submissionAnswerMapper.listBySubmission(sub.getId());
            SubmissionAnswer target = answers.stream()
                    .filter(x -> x.getAssignmentQuestionId().equals(appeal.getQuestionId())).findFirst().orElse(null);
            if (target == null) {
                throw new BizException(400, "未找到对应的作答记录");
            }
            BigDecimal oldTotal = sub.getTotalScore();
            BigDecimal oldQuestionScore = target.getScore();
            submissionAnswerMapper.updateScore(target.getId(), adjust);
            if (req.getReply() != null && !req.getReply().isBlank()) {
                submissionAnswerMapper.updateComment(target.getId(), "复核改分：" + reply);
            }
            submissionService.recalcSubmission(sub);
            GradeLog log = new GradeLog();
            log.setSubmissionId(sub.getId());
            log.setOperatorId(AuthContext.userId());
            log.setOperatorName(AuthContext.get().realName());
            log.setChangeType("APPEAL");
            log.setOldScore(oldTotal);
            log.setNewScore(sub.getTotalScore());
            log.setReason("成绩复核改分：" + reply);
            gradeLogMapper.insert(log);
            appealMapper.handle(id, "ACCEPTED", reply, adjust, AuthContext.userId(), now);
            notificationService.send(appeal.getStudentId(), "成绩复核通过：《" + sub.getAssignmentTitle() + "》",
                    "该题得分由 " + fmt(oldQuestionScore) + " 分调整为 " + fmt(adjust) + " 分，最终成绩 "
                            + fmt(sub.getTotalScore()) + " / " + fmt(sub.getAssignmentTotalScore()) + " 分。教师意见：" + reply,
                    "APPEAL_RESULT");
        } else {
            appealMapper.handle(id, "REJECTED", reply, null, AuthContext.userId(), now);
            notificationService.send(appeal.getStudentId(), "成绩复核结果：《" + sub.getAssignmentTitle() + "》",
                    "本次复核申请未通过。教师意见：" + reply, "APPEAL_RESULT");
        }
        return appealMapper.findById(id);
    }

    private String fmt(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }
}