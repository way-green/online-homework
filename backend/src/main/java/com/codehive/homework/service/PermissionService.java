package com.codehive.homework.service;

import com.codehive.homework.common.AuthContext;
import com.codehive.homework.common.BizException;
import com.codehive.homework.entity.TeachClass;
import com.codehive.homework.mapper.TeachClassMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 教学班维度的数据权限校验：教师管自己教的班，助教协作自己带的班，管理员全局。
 */
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final TeachClassMapper teachClassMapper;

    public TeachClass requireTeachClass(Long id) {
        TeachClass tc = teachClassMapper.findById(id);
        if (tc == null) {
            throw new BizException(404, "教学班不存在");
        }
        return tc;
    }

    public boolean isClassTeacher(TeachClass tc) {
        return Objects.equals(tc.getTeacherId(), AuthContext.userId());
    }

    public boolean isClassAssistant(TeachClass tc) {
        return Objects.equals(tc.getAssistantId(), AuthContext.userId());
    }

    /** 可查看班级数据（作业、批改、学情）：管理员、授课教师、助教 */
    public void assertCanViewClass(TeachClass tc) {
        if (AuthContext.get().isAdmin() || isClassTeacher(tc) || isClassAssistant(tc)) {
            return;
        }
        throw new BizException(403, "无权访问该教学班的数据");
    }

    /** 可管理作业与题库（创建、修改、发布、删除）：管理员或授课教师 */
    public void assertCanEditClass(TeachClass tc) {
        if (AuthContext.get().isAdmin() || isClassTeacher(tc)) {
            return;
        }
        throw new BizException(403, "只有授课教师可以管理该教学班的作业");
    }

    public void assertEnrolled(Long teachClassId, Long studentId) {
        if (teachClassMapper.isEnrolled(teachClassId, studentId) == 0) {
            throw new BizException(403, "你不在该教学班名单中");
        }
    }
}