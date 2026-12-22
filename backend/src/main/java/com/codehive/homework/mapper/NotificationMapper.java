package com.codehive.homework.mapper;

import com.codehive.homework.entity.Notification;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface NotificationMapper {

    @Insert("insert into notification(user_id, title, content, type) values(#{userId}, #{title}, #{content}, #{type})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Notification notification);

    @Select("select * from notification where user_id = #{userId} order by id desc limit 100")
    List<Notification> listByUser(Long userId);

    @Select("select count(*) from notification where user_id = #{userId} and is_read = 0")
    int unreadCount(Long userId);

    @Update("update notification set is_read = 1 where id = #{id} and user_id = #{userId}")
    int markRead(@Param("id") Long id, @Param("userId") Long userId);

    @Update("update notification set is_read = 1 where user_id = #{userId} and is_read = 0")
    int markAllRead(Long userId);
}