package com.codehive.homework.mapper;

import com.codehive.homework.entity.Major;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface MajorMapper {

    @Select("""
            select m.*,
              (select count(*) from clazz c where c.major_id = m.id) as class_count,
              (select count(*) from sys_user u where u.major_id = m.id and u.role = 'STUDENT') as student_count
            from major m order by m.id
            """)
    List<Major> listAll();

    @Select("select * from major where id = #{id}")
    Major findById(Long id);

    @Insert("insert into major(code, name, college) values(#{code}, #{name}, #{college})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Major major);

    @Update("update major set code = #{code}, name = #{name}, college = #{college} where id = #{id}")
    int update(Major major);

    @Delete("delete from major where id = #{id}")
    int delete(Long id);
}