package com.codehive.homework.mapper;

import com.codehive.homework.entity.Course;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CourseMapper {

    @Select("""
            select c.*,
              (select count(*) from teach_class tc where tc.course_id = c.id) as teach_class_count,
              (select count(*) from question q where q.course_id = c.id) as question_count
            from course c order by c.id
            """)
    List<Course> listAll();

    @Select("select * from course where id = #{id}")
    Course findById(Long id);

    @Insert("insert into course(code, name, credit, category, description) values(#{code}, #{name}, #{credit}, #{category}, #{description})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Course course);

    @Update("update course set code = #{code}, name = #{name}, credit = #{credit}, category = #{category}, description = #{description} where id = #{id}")
    int update(Course course);

    @Delete("delete from course where id = #{id}")
    int delete(Long id);

    @Select("select count(*) from teach_class where course_id = #{courseId}")
    int countTeachClasses(Long courseId);
}