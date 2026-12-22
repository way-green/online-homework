package com.codehive.homework.mapper;

import com.codehive.homework.entity.AssignmentQuestion;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AssignmentQuestionMapper {

    @Select("select * from assignment_question where assignment_id = #{assignmentId} order by sort_order, id")
    List<AssignmentQuestion> listByAssignment(Long assignmentId);

    @Select("select * from assignment_question where id = #{id}")
    AssignmentQuestion findById(Long id);

    @Insert("""
            insert into assignment_question(assignment_id, question_id, type, knowledge_point_id, knowledge_point_name,
              difficulty, stem, options_json, answer, analysis, language, score, sort_order)
            values(#{assignmentId}, #{questionId}, #{type}, #{knowledgePointId}, #{knowledgePointName},
              #{difficulty}, #{stem}, #{optionsJson}, #{answer}, #{analysis}, #{language}, #{score}, #{sortOrder})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AssignmentQuestion aq);

    @Delete("delete from assignment_question where assignment_id = #{assignmentId}")
    int deleteByAssignment(Long assignmentId);
}