package com.codehive.homework.mapper;

import com.codehive.homework.entity.Submission;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface SubmissionMapper {

    String DETAIL_SELECT = """
            select s.*, stu.real_name as student_name, stu.student_no, cl.name as class_name,
              a.title as assignment_title, a.total_score as assignment_total_score, a.deadline, a.allow_late,
              a.late_penalty, a.teach_class_id, tc.name as teach_class_name, tc.teacher_id, tc.assistant_id,
              c.name as course_name
            from submission s
            join sys_user stu on stu.id = s.student_id
            left join clazz cl on cl.id = stu.class_id
            join assignment a on a.id = s.assignment_id
            join teach_class tc on tc.id = a.teach_class_id
            join course c on c.id = tc.course_id
            """;

    @Select(DETAIL_SELECT + " where s.assignment_id = #{assignmentId} and s.student_id = #{studentId}")
    Submission findByAssignmentAndStudent(@Param("assignmentId") Long assignmentId, @Param("studentId") Long studentId);

    @Select("select count(*) + 1 from submission where assignment_id = #{assignmentId} and status = 'GRADED' and total_score > #{score}")
    int countGradedAhead(@Param("assignmentId") Long assignmentId, @Param("score") java.math.BigDecimal score);

    @Select(DETAIL_SELECT + " where s.id = #{id}")
    Submission findById(Long id);

    @Select("""
            <script>
            """ + DETAIL_SELECT + """
            <where>
              <if test="assignmentId != null"> and s.assignment_id = #{assignmentId}</if>
              <if test="teachClassId != null"> and a.teach_class_id = #{teachClassId}</if>
              <if test="teacherId != null"> and tc.teacher_id = #{teacherId}</if>
              <if test="assistantId != null"> and tc.assistant_id = #{assistantId}</if>
              <if test="studentId != null"> and s.student_id = #{studentId}</if>
              <if test="status != null and status != ''"> and s.status = #{status}</if>
              <if test="excludeDraft"> and s.status != 'DRAFT'</if>
              <if test="keyword != null and keyword != ''">
                and (stu.real_name like concat('%', #{keyword}, '%') or stu.student_no like concat('%', #{keyword}, '%'))
              </if>
            </where>
            order by s.id desc
            </script>
            """)
    List<Submission> search(@Param("assignmentId") Long assignmentId, @Param("teachClassId") Long teachClassId,
                           @Param("teacherId") Long teacherId, @Param("assistantId") Long assistantId,
                           @Param("studentId") Long studentId, @Param("status") String status,
                           @Param("keyword") String keyword, @Param("excludeDraft") boolean excludeDraft);

    @Insert("""
            insert into submission(assignment_id, student_id, status, objective_score, subjective_score, total_score, raw_score,
              is_late, submitted_at, graded_by, graded_at, teacher_comment, created_at, updated_at)
            values(#{assignmentId}, #{studentId}, #{status}, #{objectiveScore}, #{subjectiveScore}, #{totalScore}, #{rawScore},
              #{isLate}, #{submittedAt}, #{gradedBy}, #{gradedAt}, #{teacherComment}, now(), now())
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Submission submission);

    @Update("""
            update submission set status = #{status}, objective_score = #{objectiveScore}, subjective_score = #{subjectiveScore},
              total_score = #{totalScore}, raw_score = #{rawScore}, is_late = #{isLate}, submitted_at = #{submittedAt},
              graded_by = #{gradedBy}, graded_at = #{gradedAt}, teacher_comment = #{teacherComment}, updated_at = now()
            where id = #{id}
            """)
    int update(Submission submission);

    @Select("""
            select count(*) from submission s
            join assignment a on a.id = s.assignment_id
            join teach_class tc on tc.id = a.teach_class_id
            where s.status = 'SUBMITTED' and (tc.teacher_id = #{uid} or tc.assistant_id = #{uid})
            """)
    int countPendingGradeForUser(Long uid);

    @Select("select count(*) from submission where status = 'SUBMITTED'")
    int countPendingGradeAll();

    @Select("select count(*) from submission")
    int countAll();

    @Select("select count(*) from submission where status in ('SUBMITTED', 'GRADED')")
    int countSubmittedAll();

    @Select("select count(*) from submission where status = 'GRADED'")
    int countGradedAll();

    @Select("select count(distinct s.student_id) from submission s join assignment a on a.id = s.assignment_id where a.teach_class_id = #{teachClassId}")
    int countParticipants(Long teachClassId);

    @Select("""
            select u.student_no as studentNo, u.real_name as studentName, cl.name as className,
              s.id as submissionId, s.status as status, s.raw_score as rawScore, s.total_score as totalScore,
              s.is_late as isLate, s.submitted_at as submittedAt, s.graded_at as gradedAt
            from assignment a
            join teach_class_student tcs on tcs.teach_class_id = a.teach_class_id
            join sys_user u on u.id = tcs.student_id
            left join clazz cl on cl.id = u.class_id
            left join submission s on s.assignment_id = a.id and s.student_id = u.id
            where a.id = #{assignmentId}
            order by u.student_no
            """)
    List<Map<String, Object>> listForExport(Long assignmentId);
}