package com.codehive.homework.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface AnalyticsMapper {

    @Select("""
            select m.id as id, m.name as name,
              (select count(*) from sys_user u where u.major_id = m.id and u.role = 'STUDENT' and u.status = 1) as studentCount,
              (select count(*) from clazz c where c.major_id = m.id) as classCount
            from major m order by studentCount desc
            """)
    List<Map<String, Object>> majorStats();

    @Select("""
            select c.id as id, c.name as name,
              (select count(*) from teach_class tc where tc.course_id = c.id) as teachClassCount,
              (select count(*) from assignment a join teach_class tc on tc.id = a.teach_class_id where tc.course_id = c.id) as assignmentCount,
              (select count(*) from submission s join assignment a on a.id = s.assignment_id join teach_class tc on tc.id = a.teach_class_id
                where tc.course_id = c.id and s.status in ('SUBMITTED', 'GRADED')) as submissionCount,
              (select round(avg(s.total_score / a.total_score * 100), 1) from submission s join assignment a on a.id = s.assignment_id
                join teach_class tc on tc.id = a.teach_class_id
                where tc.course_id = c.id and s.status = 'GRADED' and a.total_score > 0) as avgRate
            from course c order by submissionCount desc
            """)
    List<Map<String, Object>> courseStats();

    @Select("""
            select case
                     when s.raw_score / a.total_score * 100 >= 90 then '优秀'
                     when s.raw_score / a.total_score * 100 >= 80 then '良好'
                     when s.raw_score / a.total_score * 100 >= 70 then '中等'
                     when s.raw_score / a.total_score * 100 >= 60 then '及格'
                     else '不及格' end as name,
                   count(*) as value
            from submission s join assignment a on a.id = s.assignment_id
            where s.status = 'GRADED' and a.total_score > 0
            group by name
            """)
    List<Map<String, Object>> overallDistribution();

    @Select("""
            select case
                     when s.raw_score / a.total_score * 100 >= 90 then '优秀'
                     when s.raw_score / a.total_score * 100 >= 80 then '良好'
                     when s.raw_score / a.total_score * 100 >= 70 then '中等'
                     when s.raw_score / a.total_score * 100 >= 60 then '及格'
                     else '不及格' end as name,
                   count(*) as value
            from submission s join assignment a on a.id = s.assignment_id
            where a.teach_class_id = #{teachClassId} and s.status = 'GRADED' and a.total_score > 0
            group by name
            """)
    List<Map<String, Object>> classDistribution(Long teachClassId);

    @Select("""
            select aq.knowledge_point_name as name, round(avg(sa.score / aq.score * 100), 1) as mastery,
              count(distinct aq.id) as questionCount
            from submission_answer sa
            join submission s on s.id = sa.submission_id
            join assignment_question aq on aq.id = sa.assignment_question_id
            join assignment a on a.id = s.assignment_id
            where a.teach_class_id = #{teachClassId} and s.status = 'GRADED'
              and aq.knowledge_point_id is not null and aq.score > 0
            group by aq.knowledge_point_name order by mastery
            """)
    List<Map<String, Object>> classKnowledge(Long teachClassId);

    @Select("""
            select u.id as studentId, u.real_name as studentName, u.student_no as studentNo, cl.name as className,
              count(s.id) as gradedCount,
              round(avg(s.total_score / a.total_score * 100), 1) as avgRate,
              round(avg(s.raw_score / a.total_score * 100), 1) as avgRawRate,
              coalesce(sum(case when s.is_late = 1 then 1 else 0 end), 0) as lateCount
            from teach_class_student tcs
            join sys_user u on u.id = tcs.student_id
            left join clazz cl on cl.id = u.class_id
            left join (
              select s.* from submission s join assignment a2 on a2.id = s.assignment_id
              where a2.teach_class_id = #{teachClassId} and s.status = 'GRADED'
            ) s on s.student_id = u.id
            left join assignment a on a.id = s.assignment_id
            where tcs.teach_class_id = #{teachClassId}
            group by u.id, u.real_name, u.student_no, cl.name
            order by avgRate desc
            """)
    List<Map<String, Object>> classRanking(Long teachClassId);

    @Select("""
            select a.id as assignmentId, a.title as title, a.deadline as deadline, a.status as status,
              a.total_score as totalScore,
              (select count(*) from teach_class_student x where x.teach_class_id = a.teach_class_id) as studentCount,
              count(s.id) as submittedCount,
              coalesce(sum(case when s.status = 'GRADED' then 1 else 0 end), 0) as gradedCount,
              round(avg(case when s.status = 'GRADED' then s.total_score end), 1) as avgScore,
              round(avg(case when s.status = 'GRADED' then s.total_score / a.total_score * 100 end), 1) as avgRate
            from assignment a
            left join submission s on s.assignment_id = a.id and s.status in ('SUBMITTED', 'GRADED')
            where a.teach_class_id = #{teachClassId}
            group by a.id, a.title, a.deadline, a.status, a.total_score, a.teach_class_id
            order by a.deadline desc
            """)
    List<Map<String, Object>> classAssignmentStats(Long teachClassId);

    @Select("""
            select aq.id as questionId, aq.sort_order as sortOrder, aq.type as type, aq.stem as stem,
              aq.score as maxScore, aq.knowledge_point_name as knowledgePointName,
              count(sa.id) as answeredCount,
              coalesce(sum(case when sa.is_correct = 0 then 1 else 0 end), 0) as wrongCount,
              round(avg(sa.score), 1) as avgScore,
              round(avg(sa.score / aq.score * 100), 1) as avgRate
            from assignment_question aq
            left join (
              select sa.* from submission_answer sa join submission s on s.id = sa.submission_id where s.status = 'GRADED'
            ) sa on sa.assignment_question_id = aq.id
            where aq.assignment_id = #{assignmentId}
            group by aq.id, aq.sort_order, aq.type, aq.stem, aq.score, aq.knowledge_point_name
            order by aq.sort_order, aq.id
            """)
    List<Map<String, Object>> questionStats(Long assignmentId);

    @Select("""
            select a.id as assignmentId, a.title as title, a.total_score as totalScore,
              s.total_score as myScore, s.raw_score as rawScore,
              round(s.total_score / a.total_score * 100, 1) as rate, s.graded_at as gradedAt, c.name as courseName
            from submission s
            join assignment a on a.id = s.assignment_id
            join teach_class tc on tc.id = a.teach_class_id
            join course c on c.id = tc.course_id
            where s.student_id = #{studentId} and s.status = 'GRADED' and a.total_score > 0
            order by s.graded_at
            """)
    List<Map<String, Object>> studentTrend(Long studentId);

    @Select("""
            select aq.knowledge_point_name as name, round(avg(sa.score / aq.score * 100), 1) as mastery,
              count(distinct aq.id) as questionCount
            from submission_answer sa
            join submission s on s.id = sa.submission_id
            join assignment_question aq on aq.id = sa.assignment_question_id
            where s.student_id = #{studentId} and s.status = 'GRADED'
              and aq.knowledge_point_id is not null and aq.score > 0
            group by aq.knowledge_point_name order by mastery
            """)
    List<Map<String, Object>> studentKnowledge(Long studentId);

    @Select("""
            <script>
            select sa.id as answerId, a.id as assignmentId, a.title as assignmentTitle, c.name as courseName,
              aq.stem as stem, aq.options_json as optionsJson, aq.answer as correctAnswer, sa.answer_text as myAnswer,
              aq.analysis as analysis, aq.knowledge_point_name as knowledgePointName, aq.type as type,
              aq.difficulty as difficulty, s.submitted_at as submittedAt, aq.score as maxScore, sa.score as myScore
            from submission_answer sa
            join submission s on s.id = sa.submission_id
            join assignment a on a.id = s.assignment_id
            join teach_class tc on tc.id = a.teach_class_id
            join course c on c.id = tc.course_id
            join assignment_question aq on aq.id = sa.assignment_question_id
            where s.student_id = #{studentId} and s.status = 'GRADED'
              and aq.type in ('SINGLE', 'MULTIPLE', 'JUDGE') and sa.is_correct = 0
            <if test="courseId != null"> and tc.course_id = #{courseId}</if>
            order by s.submitted_at desc
            </script>
            """)
    List<Map<String, Object>> wrongBook(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Select("""
            <script>
            select aq.knowledge_point_name as name, count(*) as wrongCount
            from submission_answer sa
            join submission s on s.id = sa.submission_id
            join assignment a on a.id = s.assignment_id
            join teach_class tc on tc.id = a.teach_class_id
            join assignment_question aq on aq.id = sa.assignment_question_id
            where s.student_id = #{studentId} and s.status = 'GRADED'
              and aq.type in ('SINGLE', 'MULTIPLE', 'JUDGE') and sa.is_correct = 0
              and aq.knowledge_point_name is not null
            <if test="courseId != null"> and tc.course_id = #{courseId}</if>
            group by aq.knowledge_point_name order by wrongCount desc
            </script>
            """)
    List<Map<String, Object>> wrongKpStats(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Select("""
            select
              (select count(*) from assignment a where a.teach_class_id = #{teachClassId} and a.status in ('PUBLISHED', 'CLOSED'))
                * (select count(*) from teach_class_student t where t.teach_class_id = #{teachClassId}) as expected,
              (select count(*) from submission s join assignment a on a.id = s.assignment_id
                where a.teach_class_id = #{teachClassId} and a.status in ('PUBLISHED', 'CLOSED') and s.status = 'GRADED') as graded,
              (select count(*) from submission s join assignment a on a.id = s.assignment_id
                where a.teach_class_id = #{teachClassId} and a.status in ('PUBLISHED', 'CLOSED') and s.status = 'SUBMITTED') as submitted,
              (select count(*) from submission s join assignment a on a.id = s.assignment_id
                where a.teach_class_id = #{teachClassId} and a.status in ('PUBLISHED', 'CLOSED') and s.status = 'DRAFT') as draft
            """)
    Map<String, Object> classSubmissionStatus(Long teachClassId);

    @Select("""
            select coalesce(round(avg(s.total_score / a.total_score * 100), 1), 0) as avgRate,
              coalesce(round(avg(s.raw_score / a.total_score * 100), 1), 0) as avgRawRate,
              count(*) as gradedCount
            from submission s join assignment a on a.id = s.assignment_id
            where a.teach_class_id = #{teachClassId} and s.status = 'GRADED' and a.total_score > 0
            """)
    Map<String, Object> classAvgRate(Long teachClassId);

    @Select("""
            select count(distinct tcs.student_id)
            from teach_class_student tcs join teach_class tc on tc.id = tcs.teach_class_id
            where tc.teacher_id = #{uid} or tc.assistant_id = #{uid}
            """)
    int countStudentsOfUser(Long uid);
}