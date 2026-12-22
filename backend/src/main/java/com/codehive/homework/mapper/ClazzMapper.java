package com.codehive.homework.mapper;

import com.codehive.homework.entity.Clazz;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ClazzMapper {

    @Select("""
            select c.*, m.name as major_name,
              (select count(*) from sys_user u where u.class_id = c.id and u.role = 'STUDENT') as student_count
            from clazz c join major m on m.id = c.major_id
            order by c.grade desc, c.id
            """)
    List<Clazz> listAll();

    @Select("""
            select c.*, m.name as major_name,
              (select count(*) from sys_user u where u.class_id = c.id and u.role = 'STUDENT') as student_count
            from clazz c join major m on m.id = c.major_id
            where c.major_id = #{majorId} order by c.grade desc, c.id
            """)
    List<Clazz> listByMajor(Long majorId);

    @Select("""
            select c.*, m.name as major_name,
              (select count(*) from sys_user u where u.class_id = c.id and u.role = 'STUDENT') as student_count
            from clazz c join major m on m.id = c.major_id
            where c.id = #{id}
            """)
    Clazz findById(Long id);

    @Insert("insert into clazz(code, name, grade, major_id) values(#{code}, #{name}, #{grade}, #{majorId})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Clazz clazz);

    @Update("update clazz set code = #{code}, name = #{name}, grade = #{grade}, major_id = #{majorId} where id = #{id}")
    int update(Clazz clazz);

    @Delete("delete from clazz where id = #{id}")
    int delete(Long id);

    @Select("select count(*) from clazz where major_id = #{majorId}")
    int countByMajor(Long majorId);

    @Select("select count(*) from sys_user where class_id = #{classId}")
    int countStudents(Long classId);
}