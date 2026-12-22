package com.codehive.homework.mapper;

import com.codehive.homework.entity.Question;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface QuestionMapper {

    @Select("""
            <script>
            select q.*, c.name as course_name, kp.name as knowledge_point_name, u.real_name as creator_name
            from question q
            join course c on c.id = q.course_id
            left join knowledge_point kp on kp.id = q.knowledge_point_id
            left join sys_user u on u.id = q.created_by
            <where>
              <if test="courseId != null"> and q.course_id = #{courseId}</if>
              <if test="knowledgePointId != null"> and q.knowledge_point_id = #{knowledgePointId}</if>
              <if test="type != null and type != ''"> and q.type = #{type}</if>
              <if test="difficulty != null"> and q.difficulty = #{difficulty}</if>
              <if test="keyword != null and keyword != ''"> and q.stem like concat('%', #{keyword}, '%')</if>
            </where>
            order by q.id desc
            </script>
            """)
    List<Question> search(@Param("courseId") Long courseId, @Param("knowledgePointId") Long knowledgePointId,
                          @Param("type") String type, @Param("difficulty") Integer difficulty,
                          @Param("keyword") String keyword);

    @Select("""
            select q.*, c.name as course_name, kp.name as knowledge_point_name, u.real_name as creator_name
            from question q
            join course c on c.id = q.course_id
            left join knowledge_point kp on kp.id = q.knowledge_point_id
            left join sys_user u on u.id = q.created_by
            where q.id = #{id}
            """)
    Question findById(Long id);

    @Insert("""
            insert into question(course_id, knowledge_point_id, type, difficulty, stem, options_json, answer, analysis,
              default_score, language, created_by)
            values(#{courseId}, #{knowledgePointId}, #{type}, #{difficulty}, #{stem}, #{optionsJson}, #{answer}, #{analysis},
              #{defaultScore}, #{language}, #{createdBy})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Question question);

    @Update("""
            update question set course_id = #{courseId}, knowledge_point_id = #{knowledgePointId}, type = #{type},
              difficulty = #{difficulty}, stem = #{stem}, options_json = #{optionsJson}, answer = #{answer},
              analysis = #{analysis}, default_score = #{defaultScore}, language = #{language}
            where id = #{id}
            """)
    int update(Question question);

    @Delete("delete from question where id = #{id}")
    int delete(Long id);

    @Select("select count(*) from question where course_id = #{courseId}")
    int countByCourse(Long courseId);

    @Select("select count(*) from question")
    int countAll();
}