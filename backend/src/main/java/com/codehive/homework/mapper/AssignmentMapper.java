package com.codehive.homework.mapper;

import com.codehive.homework.entity.Assignment;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AssignmentMapper {

    String BASE_SELECT = """
            select a.*, tc.name as teach_class_name, c.name as course_name, c.code as course_code,
              tu.real_name as teacher_name,
              (select count(*) from assignment_question aq where aq.assignment_id = a.id) as question_count,
              (select count(*) from teach_class_student x where x.teach_class_id = a.teach_class_id) as student_count,
              (select count(*) from submission s where s.assignment_id = a.id and s.status in ('SUBMITTED', 'GRADED')) as submitted_count,
              (select count(*) from submission s where s.assignment_id = a.id and s.status = 'GRADED') as graded_count,
              (select count(*) from submission s where s.assignment_id = a.id and s.status = 'SUBMITTED') as pending_count
            from assignment a
            join teach_class tc on tc.id = a.teach_class_id
            join course c on c.id = tc.course_id
            join sys_user tu on tu.id = tc.teacher_id
            """;

    @Select("""
            <script>
            """ + BASE_SELECT + """
            <where>
              <if test="teachClassId != null"> and a.teach_class_id = #{teachClassId}</if>
              <if test="status != null and status != ''"> and a.status = #{status}</if>
              <if test="keyword != null and keyword != ''"> and a.title like concat('%', #{keyword}, '%')</if>
              <if test="teacherId != null"> and tc.teacher_id = #{teacherId}</if>
              <if test="assistantId != null"> and tc.assistant_id = #{assistantId}</if>
            </where>
            order by a.id desc
            </script>
            """)
    List<Assignment> search(@Param("teachClassId") Long teachClassId, @Param("status") String status,
                            @Param("keyword") String keyword, @Param("teacherId") Long teacherId,
                            @Param("assistantId") Long assistantId);

    @Select(BASE_SELECT + " where a.id = #{id}")
    Assignment findById(Long id);

    @Select("""
            select a.*, tc.name as teach_class_name, c.name as course_name, c.code as course_code,
              tu.real_name as teacher_name,
              (select count(*) from assignment_question aq where aq.assignment_id = a.id) as question_count,
              (select count(*) from teach_class_student x where x.teach_class_id = a.teach_class_id) as student_count,
              s.id as submission_id, s.status as submission_status, s.total_score as my_score,
              s.raw_score as my_raw_score, s.is_late as my_late
            from assignment a
            join teach_class tc on tc.id = a.teach_class_id
            join course c on c.id = tc.course_id
            join sys_user tu on tu.id = tc.teacher_id
            join teach_class_student tcs on tcs.teach_class_id = a.teach_class_id and tcs.student_id = #{studentId}
            left join submission s on s.assignment_id = a.id and s.student_id = #{studentId}
            where a.status != 'DRAFT'
            order by a.deadline asc
            """)
    List<Assignment> listForStudent(Long studentId);

    @Insert("""
            insert into assignment(teach_class_id, title, description, start_time, deadline, allow_late, late_penalty,
              total_score, shuffle_questions, status, created_by, published_at)
            values(#{teachClassId}, #{title}, #{description}, #{startTime}, #{deadline}, #{allowLate}, #{latePenalty},
              #{totalScore}, #{shuffleQuestions}, #{status}, #{createdBy}, #{publishedAt})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Assignment assignment);

    @Update("""
            update assignment set teach_class_id = #{teachClassId}, title = #{title}, description = #{description},
              start_time = #{startTime}, deadline = #{deadline}, allow_late = #{allowLate}, late_penalty = #{latePenalty},
              total_score = #{totalScore}, shuffle_questions = #{shuffleQuestions}
            where id = #{id}
            """)
    int update(Assignment assignment);

    @Update("update assignment set status = #{status}, published_at = #{publishedAt} where id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") String status, @Param("publishedAt") java.time.LocalDateTime publishedAt);

    @Delete("delete from assignment where id = #{id}")
    int delete(Long id);

    @Select("select count(*) from assignment")
    int countAll();

    @Select("select count(*) from assignment where teach_class_id = #{teachClassId}")
    int countByTeachClass(Long teachClassId);

    @Select("select count(*) from assignment where created_by = #{teacherId}")
    int countByTeacher(Long teacherId);

    @Select("""
            select a.*, tc.name as teach_class_name, c.name as course_name, tu.real_name as teacher_name,
              (select count(*) from teach_class_student x where x.teach_class_id = a.teach_class_id) as student_count,
              (select count(*) from submission s where s.assignment_id = a.id and s.status = 'SUBMITTED') as pending_count
            from assignment a
            join teach_class tc on tc.id = a.teach_class_id
            join course c on c.id = tc.course_id
            join sys_user tu on tu.id = tc.teacher_id
            where tc.teacher_id = #{teacherId} or tc.assistant_id = #{teacherId}
            order by a.id desc limit 8
            """)
    List<Assignment> recentForTeacher(Long teacherId);
}