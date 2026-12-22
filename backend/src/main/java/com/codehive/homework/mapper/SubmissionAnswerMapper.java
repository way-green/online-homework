package com.codehive.homework.mapper;

import com.codehive.homework.entity.SubmissionAnswer;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface SubmissionAnswerMapper {

    String DETAIL_SELECT = """
            select sa.*, aq.assignment_id, aq.type as question_type, aq.stem, aq.options_json,
              aq.answer as correct_answer, aq.analysis, aq.knowledge_point_name, aq.language,
              aq.score as max_score, aq.sort_order
            from submission_answer sa
            join assignment_question aq on aq.id = sa.assignment_question_id
            """;

    @Select(DETAIL_SELECT + " where sa.submission_id = #{submissionId} order by aq.sort_order, aq.id")
    List<SubmissionAnswer> listBySubmission(Long submissionId);

    @Select(DETAIL_SELECT + " where sa.id = #{id}")
    SubmissionAnswer findById(Long id);

    @Insert("""
            <script>
            insert into submission_answer(submission_id, assignment_question_id, answer_text, is_correct, score, graded, comment)
            values
            <foreach collection="list" item="a" separator=",">
              (#{a.submissionId}, #{a.assignmentQuestionId}, #{a.answerText,jdbcType=VARCHAR}, #{a.isCorrect,jdbcType=INTEGER},
               #{a.score}, #{a.graded}, #{a.comment,jdbcType=VARCHAR})
            </foreach>
            </script>
            """)
    int batchInsert(@Param("list") List<SubmissionAnswer> list);

    @Delete("delete from submission_answer where submission_id = #{submissionId}")
    int deleteBySubmission(Long submissionId);

    @Update("update submission_answer set score = #{score}, comment = #{comment,jdbcType=VARCHAR}, graded = 1 where id = #{id}")
    int grade(@Param("id") Long id, @Param("score") BigDecimal score, @Param("comment") String comment);

    @Update("update submission_answer set score = #{score}, graded = 1 where id = #{id}")
    int updateScore(@Param("id") Long id, @Param("score") BigDecimal score);

    @Update("update submission_answer set comment = #{comment} where id = #{id}")
    int updateComment(@Param("id") Long id, @Param("comment") String comment);
}