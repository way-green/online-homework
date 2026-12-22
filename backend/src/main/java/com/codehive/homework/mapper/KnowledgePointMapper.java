package com.codehive.homework.mapper;

import com.codehive.homework.entity.KnowledgePoint;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface KnowledgePointMapper {

    @Select("""
            select kp.*, c.name as course_name,
              (select count(*) from question q where q.knowledge_point_id = kp.id) as question_count
            from knowledge_point kp join course c on c.id = kp.course_id
            where kp.course_id = #{courseId}
            order by kp.sort_order, kp.id
            """)
    List<KnowledgePoint> listByCourse(Long courseId);

    @Select("select * from knowledge_point where id = #{id}")
    KnowledgePoint findById(Long id);

    @Insert("insert into knowledge_point(course_id, name, description, sort_order) values(#{courseId}, #{name}, #{description}, #{sortOrder})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(KnowledgePoint kp);

    @Update("update knowledge_point set course_id = #{courseId}, name = #{name}, description = #{description}, sort_order = #{sortOrder} where id = #{id}")
    int update(KnowledgePoint kp);

    @Delete("delete from knowledge_point where id = #{id}")
    int delete(Long id);

    @Select("select count(*) from question where knowledge_point_id = #{id}")
    int countQuestions(Long id);

    @Select("select count(*) from knowledge_point where course_id = #{courseId} and name = #{name} and (#{excludeId} is null or id != #{excludeId})")
    int countByName(@org.apache.ibatis.annotations.Param("courseId") Long courseId,
                    @org.apache.ibatis.annotations.Param("name") String name,
                    @org.apache.ibatis.annotations.Param("excludeId") Long excludeId);
}