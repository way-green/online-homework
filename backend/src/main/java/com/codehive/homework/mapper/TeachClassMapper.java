package com.codehive.homework.mapper;

import com.codehive.homework.entity.TeachClass;
import com.codehive.homework.entity.User;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface TeachClassMapper {

    String BASE_SELECT = """
            select tc.*, c.name as course_name, c.code as course_code, c.credit,
              tu.real_name as teacher_name, au.real_name as assistant_name,
              (select count(*) from teach_class_student x where x.teach_class_id = tc.id) as student_count,
              (select count(*) from assignment a where a.teach_class_id = tc.id) as assignment_count
            from teach_class tc
            join course c on c.id = tc.course_id
            join sys_user tu on tu.id = tc.teacher_id
            left join sys_user au on au.id = tc.assistant_id
            """;

    @Select(BASE_SELECT + " order by tc.id desc")
    List<TeachClass> listAll();

    @Select(BASE_SELECT + " where tc.teacher_id = #{teacherId} order by tc.id desc")
    List<TeachClass> listByTeacher(Long teacherId);

    @Select(BASE_SELECT + " where tc.assistant_id = #{assistantId} order by tc.id desc")
    List<TeachClass> listByAssistant(Long assistantId);

    @Select(BASE_SELECT + " join teach_class_student tcs on tcs.teach_class_id = tc.id where tcs.student_id = #{studentId} order by tc.id desc")
    List<TeachClass> listByStudent(Long studentId);

    @Select(BASE_SELECT + " where tc.id = #{id}")
    TeachClass findById(Long id);

    @Insert("""
            insert into teach_class(code, name, course_id, semester, teacher_id, assistant_id, status)
            values(#{code}, #{name}, #{courseId}, #{semester}, #{teacherId}, #{assistantId}, #{status})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(TeachClass tc);

    @Update("""
            update teach_class set code = #{code}, name = #{name}, course_id = #{courseId}, semester = #{semester},
              teacher_id = #{teacherId}, assistant_id = #{assistantId}, status = #{status}
            where id = #{id}
            """)
    int update(TeachClass tc);

    @Delete("delete from teach_class where id = #{id}")
    int delete(Long id);

    @Select("select clazz_id from teach_class_clazz where teach_class_id = #{teachClassId}")
    List<Long> listClazzIds(Long teachClassId);

    @Delete("delete from teach_class_clazz where teach_class_id = #{teachClassId}")
    int deleteClazzRelations(Long teachClassId);

    @Insert("""
            <script>
            insert into teach_class_clazz(teach_class_id, clazz_id) values
            <foreach collection="clazzIds" item="cid" separator=",">
              (#{teachClassId}, #{cid})
            </foreach>
            </script>
            """)
    int insertClazzRelations(@Param("teachClassId") Long teachClassId, @Param("clazzIds") List<Long> clazzIds);

    @Delete("delete from teach_class_student where teach_class_id = #{teachClassId}")
    int deleteStudentRelations(Long teachClassId);

    @Insert("""
            <script>
            insert ignore into teach_class_student(teach_class_id, student_id)
            select #{teachClassId}, id from sys_user
            where role = 'STUDENT' and status = 1 and class_id in
            <foreach collection="clazzIds" item="cid" open="(" separator="," close=")">
              #{cid}
            </foreach>
            </script>
            """)
    int enrollStudentsFromClasses(@Param("teachClassId") Long teachClassId, @Param("clazzIds") List<Long> clazzIds);

    @Insert("insert ignore into teach_class_student(teach_class_id, student_id) values(#{teachClassId}, #{studentId})")
    int addStudent(@Param("teachClassId") Long teachClassId, @Param("studentId") Long studentId);

    @Select("select teach_class_id from teach_class_clazz where clazz_id = #{clazzId}")
    List<Long> listTeachClassIdsByClazz(Long clazzId);

    @Delete("delete from teach_class_student where teach_class_id = #{teachClassId} and student_id = #{studentId}")
    int removeStudent(@Param("teachClassId") Long teachClassId, @Param("studentId") Long studentId);

    @Select("""
            select u.*, c.name as class_name from teach_class_student tcs
            join sys_user u on u.id = tcs.student_id
            left join clazz c on c.id = u.class_id
            where tcs.teach_class_id = #{teachClassId}
            order by u.student_no
            """)
    List<User> listStudents(Long teachClassId);

    @Select("select count(*) from teach_class_student where teach_class_id = #{teachClassId} and student_id = #{studentId}")
    int isEnrolled(@Param("teachClassId") Long teachClassId, @Param("studentId") Long studentId);

    @Select("select count(*) from teach_class")
    int countAll();

    @Select("select count(*) from teach_class where teacher_id = #{teacherId} or assistant_id = #{teacherId}")
    int countByTeacherOrAssistant(Long teacherId);

    @Select("select count(*) from teach_class where code = #{code} and (#{excludeId} is null or id != #{excludeId})")
    int countByCode(@Param("code") String code, @Param("excludeId") Long excludeId);

    @Select("select count(*) from teach_class where course_id = #{courseId}")
    int countByCourse(Long courseId);

    @Select("select count(*) from teach_class where teacher_id = #{teacherId}")
    int countByTeacher(Long teacherId);

    @Select("select semester, count(*) as count from teach_class group by semester order by semester")
    List<Map<String, Object>> semesterStats();
}