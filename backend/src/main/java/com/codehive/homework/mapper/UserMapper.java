package com.codehive.homework.mapper;

import com.codehive.homework.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface UserMapper {

    @Select("""
            select u.*, m.name as major_name, c.name as class_name
            from sys_user u
            left join major m on m.id = u.major_id
            left join clazz c on c.id = u.class_id
            where u.username = #{username}
            """)
    User findByUsername(String username);

    @Select("""
            select u.*, m.name as major_name, c.name as class_name
            from sys_user u
            left join major m on m.id = u.major_id
            left join clazz c on c.id = u.class_id
            where u.id = #{id}
            """)
    User findById(Long id);

    @Select("""
            <script>
            select u.*, m.name as major_name, c.name as class_name
            from sys_user u
            left join major m on m.id = u.major_id
            left join clazz c on c.id = u.class_id
            <where>
              <if test="role != null and role != ''"> and u.role = #{role}</if>
              <if test="majorId != null"> and u.major_id = #{majorId}</if>
              <if test="classId != null"> and u.class_id = #{classId}</if>
              <if test="keyword != null and keyword != ''">
                and (u.username like concat('%', #{keyword}, '%')
                  or u.real_name like concat('%', #{keyword}, '%')
                  or u.student_no like concat('%', #{keyword}, '%')
                  or u.staff_no like concat('%', #{keyword}, '%'))
              </if>
            </where>
            order by u.id desc
            </script>
            """)
    List<User> search(@Param("role") String role, @Param("majorId") Long majorId,
                      @Param("classId") Long classId, @Param("keyword") String keyword);

    @Insert("""
            insert into sys_user(username, password, real_name, role, student_no, staff_no, gender, email, phone, major_id, class_id, title, status)
            values(#{username}, #{password}, #{realName}, #{role}, #{studentNo}, #{staffNo}, #{gender}, #{email}, #{phone}, #{majorId}, #{classId}, #{title}, #{status})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);

    @Update("""
            <script>
            update sys_user
            <set>
              <if test="realName != null">real_name = #{realName},</if>
              <if test="role != null">role = #{role},</if>
              <if test="studentNo != null">student_no = #{studentNo},</if>
              <if test="staffNo != null">staff_no = #{staffNo},</if>
              <if test="gender != null">gender = #{gender},</if>
              <if test="email != null">email = #{email},</if>
              <if test="phone != null">phone = #{phone},</if>
              <if test="majorId != null">major_id = #{majorId},</if>
              <if test="classId != null">class_id = #{classId},</if>
              <if test="title != null">title = #{title},</if>
              <if test="status != null">status = #{status},</if>
              <if test="password != null">password = #{password},</if>
            </set>
            where id = #{id}
            </script>
            """)
    int update(User user);

    @Update("""
            update sys_user set real_name = #{realName}, role = #{role}, student_no = #{studentNo,jdbcType=VARCHAR},
              staff_no = #{staffNo,jdbcType=VARCHAR}, gender = #{gender}, email = #{email,jdbcType=VARCHAR},
              phone = #{phone,jdbcType=VARCHAR}, major_id = #{majorId,jdbcType=BIGINT}, class_id = #{classId,jdbcType=BIGINT},
              title = #{title,jdbcType=VARCHAR}, status = #{status}
            where id = #{id}
            """)
    int updateProfile(User user);

    @Update("update sys_user set status = #{status} where id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Update("update sys_user set password = #{password} where id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("password") String password);

    @Select("select * from sys_user where role = #{role} and status = 1 order by id")
    List<User> findActiveByRole(String role);

    @Select("select * from sys_user where role = #{role} order by id")
    List<User> findByRole(String role);

    @Select("select count(*) from sys_user where role = #{role} and status = 1")
    int countActiveByRole(String role);

    @Select("select count(*) from sys_user where username = #{username}")
    int countByUsername(String username);

    @Select("select count(*) from sys_user where student_no = #{studentNo}")
    int countByStudentNo(String studentNo);

    @Select("""
            select u.*, c.name as class_name from sys_user u
            left join clazz c on c.id = u.class_id
            where u.role = 'STUDENT' and u.status = 1 and u.class_id = #{classId}
            order by u.student_no
            """)
    List<User> findStudentsByClassId(Long classId);

    @Select("select count(*) from sys_user")
    int countAll();

    @Select("select count(*) from sys_user where role = 'STUDENT' and status = 1")
    int countStudents();
}