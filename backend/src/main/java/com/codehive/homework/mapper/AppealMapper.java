package com.codehive.homework.mapper;

import com.codehive.homework.entity.Appeal;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AppealMapper {

    String BASE_SELECT = """
            select ap.*, stu.real_name as student_name, stu.student_no,
              a.title as assignment_title, a.total_score as assignment_total_score, a.teach_class_id,
              aq.stem as question_stem, aq.type as question_type, aq.score as max_score,
              sa.score as old_score, tc.name as teach_class_name, c.name as course_name,
              hu.real_name as handler_name, tc.teacher_id, tc.assistant_id
            from appeal ap
            join sys_user stu on stu.id = ap.student_id
            join submission s on s.id = ap.submission_id
            join assignment a on a.id = s.assignment_id
            join teach_class tc on tc.id = a.teach_class_id
            join course c on c.id = tc.course_id
            join assignment_question aq on aq.id = ap.question_id
            join submission_answer sa on sa.submission_id = ap.submission_id and sa.assignment_question_id = ap.question_id
            left join sys_user hu on hu.id = ap.handled_by
            """;

    @Insert("""
            insert into appeal(submission_id, student_id, question_id, reason, status, created_at)
            values(#{submissionId}, #{studentId}, #{questionId}, #{reason}, 'PENDING', now())
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Appeal appeal);

    @Select(BASE_SELECT + " where ap.id = #{id}")
    Appeal findById(Long id);

    @Select("""
            <script>
            """ + BASE_SELECT + """
            <where>
              <if test="studentId != null"> and ap.student_id = #{studentId}</if>
              <if test="teacherId != null"> and (tc.teacher_id = #{teacherId} or tc.assistant_id = #{teacherId})</if>
              <if test="status != null and status != ''"> and ap.status = #{status}</if>
            </where>
            order by ap.id desc
            </script>
            """)
    List<Appeal> search(@Param("studentId") Long studentId, @Param("teacherId") Long teacherId,
                        @Param("status") String status);

    @Update("""
            update appeal set status = #{status}, reply = #{reply}, adjust_score = #{adjustScore},
              handled_by = #{handledBy}, handled_at = #{handledAt}
            where id = #{id}
            """)
    int handle(@Param("id") Long id, @Param("status") String status, @Param("reply") String reply,
               @Param("adjustScore") BigDecimal adjustScore, @Param("handledBy") Long handledBy,
               @Param("handledAt") LocalDateTime handledAt);

    @Select("select count(*) from appeal where submission_id = #{submissionId} and question_id = #{questionId} and status = 'PENDING'")
    int countPendingSame(@Param("submissionId") Long submissionId, @Param("questionId") Long questionId);

    @Select("""
            select count(*) from appeal ap
            join submission s on s.id = ap.submission_id
            join assignment a on a.id = s.assignment_id
            join teach_class tc on tc.id = a.teach_class_id
            where ap.status = 'PENDING' and (tc.teacher_id = #{uid} or tc.assistant_id = #{uid})
            """)
    int countPendingForUser(Long uid);

    @Select("select count(*) from appeal where status = 'PENDING'")
    int countPendingAll();

    @Select("select count(*) from appeal")
    int countAll();
}