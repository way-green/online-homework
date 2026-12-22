package com.codehive.homework.mapper;

import com.codehive.homework.entity.GradeLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface GradeLogMapper {

    @Insert("""
            insert into grade_log(submission_id, operator_id, operator_name, change_type, old_score, new_score, reason)
            values(#{submissionId}, #{operatorId}, #{operatorName}, #{changeType}, #{oldScore}, #{newScore}, #{reason})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(GradeLog log);

    @Select("select * from grade_log where submission_id = #{submissionId} order by id desc")
    List<GradeLog> listBySubmission(Long submissionId);
}