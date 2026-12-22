package com.codehive.homework.service;

import com.codehive.homework.common.AuthContext;
import com.codehive.homework.common.BizException;
import com.codehive.homework.common.PasswordUtil;
import com.codehive.homework.dto.TeachClassSaveRequest;
import com.codehive.homework.dto.UserSaveRequest;
import com.codehive.homework.entity.Clazz;
import com.codehive.homework.entity.Course;
import com.codehive.homework.entity.Major;
import com.codehive.homework.entity.TeachClass;
import com.codehive.homework.entity.User;
import com.codehive.homework.mapper.AssignmentMapper;
import com.codehive.homework.mapper.ClazzMapper;
import com.codehive.homework.mapper.CourseMapper;
import com.codehive.homework.mapper.MajorMapper;
import com.codehive.homework.mapper.TeachClassMapper;
import com.codehive.homework.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final Set<String> ROLES = Set.of("ADMIN", "TEACHER", "ASSISTANT", "STUDENT");

    private final MajorMapper majorMapper;
    private final ClazzMapper clazzMapper;
    private final CourseMapper courseMapper;
    private final UserMapper userMapper;
    private final TeachClassMapper teachClassMapper;
    private final AssignmentMapper assignmentMapper;

    // ---------- 专业 ----------
    public List<Major> listMajors() {
        return majorMapper.listAll();
    }

    public Major saveMajor(Major major) {
        if (major.getCode() == null || major.getCode().isBlank() || major.getName() == null || major.getName().isBlank()) {
            throw new BizException(400, "专业编号和名称不能为空");
        }
        if (major.getId() == null) {
            majorMapper.insert(major);
        } else {
            majorMapper.update(major);
        }
        return majorMapper.findById(major.getId());
    }

    public void deleteMajor(Long id) {
        if (clazzMapper.countByMajor(id) > 0) {
            throw new BizException(400, "该专业下仍有班级，无法删除");
        }
        majorMapper.delete(id);
    }

    // ---------- 班级 ----------
    public List<Clazz> listClasses() {
        return clazzMapper.listAll();
    }

    public Clazz saveClass(Clazz clazz) {
        if (clazz.getCode() == null || clazz.getCode().isBlank() || clazz.getName() == null || clazz.getName().isBlank()) {
            throw new BizException(400, "班级编号和名称不能为空");
        }
        if (clazz.getMajorId() == null || majorMapper.findById(clazz.getMajorId()) == null) {
            throw new BizException(400, "所属专业不存在");
        }
        if (clazz.getId() == null) {
            clazzMapper.insert(clazz);
        } else {
            clazzMapper.update(clazz);
        }
        return clazzMapper.findById(clazz.getId());
    }

    public void deleteClass(Long id) {
        if (clazzMapper.countStudents(id) > 0) {
            throw new BizException(400, "该班级下仍有学生，无法删除");
        }
        clazzMapper.delete(id);
    }

    // ---------- 课程 ----------
    public List<Course> listCourses() {
        return courseMapper.listAll();
    }

    public Course saveCourse(Course course) {
        if (course.getCode() == null || course.getCode().isBlank() || course.getName() == null || course.getName().isBlank()) {
            throw new BizException(400, "课程编号和名称不能为空");
        }
        if (course.getId() == null) {
            courseMapper.insert(course);
        } else {
            courseMapper.update(course);
        }
        return courseMapper.findById(course.getId());
    }

    public void deleteCourse(Long id) {
        if (courseMapper.countTeachClasses(id) > 0) {
            throw new BizException(400, "该课程下仍有教学班，无法删除");
        }
        courseMapper.delete(id);
    }

    // ---------- 用户 ----------
    public List<User> listUsers(String role, Long majorId, Long classId, String keyword) {
        List<User> users = userMapper.search(role, majorId, classId, keyword);
        users.forEach(u -> u.setPassword(null));
        return users;
    }

    public User createUser(UserSaveRequest req) {
        if (!ROLES.contains(req.getRole())) {
            throw new BizException(400, "角色不合法");
        }
        String username = req.getUsername() == null ? "" : req.getUsername().trim();
        if (username.length() < 3) {
            throw new BizException(400, "用户名至少 3 位");
        }
        if (userMapper.countByUsername(username) > 0) {
            throw new BizException(400, "用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        String raw = req.getPassword() == null || req.getPassword().isBlank() ? "123456" : req.getPassword();
        user.setPassword(PasswordUtil.hash(raw));
        user.setRealName(req.getRealName());
        user.setRole(req.getRole());
        user.setGender(req.getGender() == null ? 1 : req.getGender());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        applyRoleFields(user, req);
        if ("STUDENT".equals(user.getRole())) {
            if (user.getStudentNo() == null || user.getStudentNo().isBlank()) {
                throw new BizException(400, "学生必须填写学号");
            }
            if (user.getClassId() == null) {
                throw new BizException(400, "学生必须选择班级");
            }
            if (userMapper.countByStudentNo(user.getStudentNo()) > 0) {
                throw new BizException(400, "学号已存在");
            }
            Clazz clazz = clazzMapper.findById(user.getClassId());
            if (clazz == null) {
                throw new BizException(400, "班级不存在");
            }
            user.setMajorId(clazz.getMajorId());
        } else {
            user.setStudentNo(null);
            user.setClassId(null);
        }
        userMapper.insert(user);
        // 新建学生时自动加入所在行政班对应的教学班，避免新学生看不到已发布的作业
        if ("STUDENT".equals(user.getRole()) && user.getClassId() != null) {
            for (Long tcId : teachClassMapper.listTeachClassIdsByClazz(user.getClassId())) {
                teachClassMapper.addStudent(tcId, user.getId());
            }
        }
        return userMapper.findById(user.getId());
    }

    public User updateUser(Long id, UserSaveRequest req) {
        User exist = userMapper.findById(id);
        if (exist == null) {
            throw new BizException(400, "用户不存在");
        }
        User user = new User();
        user.setId(id);
        user.setRealName(req.getRealName());
        user.setRole(req.getRole());
        user.setGender(req.getGender());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setStatus(req.getStatus());
        user.setTitle(req.getTitle());
        user.setStudentNo(req.getStudentNo() == null ? null : req.getStudentNo().trim());
        user.setStaffNo(req.getStaffNo() == null ? null : req.getStaffNo().trim());
        user.setClassId(null);
        user.setMajorId(null);
        if ("STUDENT".equals(req.getRole())) {
            if (user.getStudentNo() == null || user.getStudentNo().isBlank()) {
                throw new BizException(400, "学生必须填写学号");
            }
            if (req.getClassId() == null) {
                throw new BizException(400, "学生必须选择班级");
            }
            Clazz clazz = clazzMapper.findById(req.getClassId());
            if (clazz == null) {
                throw new BizException(400, "班级不存在");
            }
            user.setClassId(req.getClassId());
            user.setMajorId(clazz.getMajorId());
        } else {
            user.setStudentNo(null);
            user.setTitle(req.getTitle());
        }
        userMapper.updateProfile(user);
        return userMapper.findById(id);
    }

    private void applyRoleFields(User user, UserSaveRequest req) {
        if ("STUDENT".equals(user.getRole())) {
            user.setStudentNo(req.getStudentNo() == null ? null : req.getStudentNo().trim());
            user.setClassId(req.getClassId());
        } else {
            user.setStaffNo(req.getStaffNo());
            user.setTitle(req.getTitle());
        }
    }

    public void updateUserStatus(Long id, Integer status) {
        if (id.equals(AuthContext.userId())) {
            throw new BizException(400, "不能停用当前登录账号");
        }
        User exist = userMapper.findById(id);
        if (exist == null) {
            throw new BizException(400, "用户不存在");
        }
        userMapper.updateStatus(id, status);
    }

    public void resetPassword(Long id) {
        User exist = userMapper.findById(id);
        if (exist == null) {
            throw new BizException(400, "用户不存在");
        }
        userMapper.updatePassword(id, PasswordUtil.hash("123456"));
    }

    // ---------- 教学班 ----------
    public List<TeachClass> listTeachClasses() {
        List<TeachClass> list = teachClassMapper.listAll();
        list.forEach(tc -> tc.setClazzIds(teachClassMapper.listClazzIds(tc.getId())));
        return list;
    }

    public TeachClass getTeachClass(Long id) {
        TeachClass tc = teachClassMapper.findById(id);
        if (tc == null) {
            throw new BizException(404, "教学班不存在");
        }
        tc.setClazzIds(teachClassMapper.listClazzIds(id));
        return tc;
    }

    @Transactional
    public TeachClass saveTeachClass(TeachClassSaveRequest req) {
        if (!"TEACHER".equals(teacherRole(req.getTeacherId()))) {
            throw new BizException(400, "授课教师必须选择在职教师账号");
        }
        if (req.getAssistantId() != null && !"ASSISTANT".equals(teacherRole(req.getAssistantId()))) {
            throw new BizException(400, "助教必须选择助教账号");
        }
        if (courseMapper.findById(req.getCourseId()) == null) {
            throw new BizException(400, "课程不存在");
        }
        TeachClass tc = new TeachClass();
        tc.setCode(req.getCode().trim());
        tc.setName(req.getName().trim());
        tc.setCourseId(req.getCourseId());
        tc.setSemester(req.getSemester().trim());
        tc.setTeacherId(req.getTeacherId());
        tc.setAssistantId(req.getAssistantId());
        tc.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (teachClassMapper.countByCode(tc.getCode(), null) > 0) {
            throw new BizException(400, "教学班编号已存在");
        }
        teachClassMapper.insert(tc);
        Long id = tc.getId();
        syncClasses(id, req.getClazzIds());
        return getTeachClass(id);
    }

    @Transactional
    public TeachClass updateTeachClass(Long id, TeachClassSaveRequest req) {
        TeachClass exist = teachClassMapper.findById(id);
        if (exist == null) {
            throw new BizException(404, "教学班不存在");
        }
        if (!"TEACHER".equals(teacherRole(req.getTeacherId()))) {
            throw new BizException(400, "授课教师必须选择在职教师账号");
        }
        if (req.getAssistantId() != null && !"ASSISTANT".equals(teacherRole(req.getAssistantId()))) {
            throw new BizException(400, "助教必须选择助教账号");
        }
        if (courseMapper.findById(req.getCourseId()) == null) {
            throw new BizException(400, "课程不存在");
        }
        TeachClass tc = new TeachClass();
        tc.setId(id);
        tc.setCode(req.getCode().trim());
        tc.setName(req.getName().trim());
        tc.setCourseId(req.getCourseId());
        tc.setSemester(req.getSemester().trim());
        tc.setTeacherId(req.getTeacherId());
        tc.setAssistantId(req.getAssistantId());
        tc.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (teachClassMapper.countByCode(tc.getCode(), id) > 0) {
            throw new BizException(400, "教学班编号已存在");
        }
        teachClassMapper.update(tc);
        if (req.getClazzIds() != null) {
            // 更新时只重建“教学班-行政班”关联并用 insert ignore 补充学生，
            // 保留此前手动加入名单的学生，避免编辑教学班导致名单被清空。
            teachClassMapper.deleteClazzRelations(id);
            if (!req.getClazzIds().isEmpty()) {
                teachClassMapper.insertClazzRelations(id, req.getClazzIds());
                teachClassMapper.enrollStudentsFromClasses(id, req.getClazzIds());
            }
        }
        return getTeachClass(id);
    }

    private void syncClasses(Long teachClassId, List<Long> clazzIds) {
        teachClassMapper.deleteClazzRelations(teachClassId);
        teachClassMapper.deleteStudentRelations(teachClassId);
        if (clazzIds != null && !clazzIds.isEmpty()) {
            teachClassMapper.insertClazzRelations(teachClassId, clazzIds);
            teachClassMapper.enrollStudentsFromClasses(teachClassId, clazzIds);
        }
    }

    @Transactional
    public void deleteTeachClass(Long id) {
        if (assignmentMapper.countByTeachClass(id) > 0) {
            throw new BizException(400, "该教学班下已有作业，无法删除；可改为停用");
        }
        teachClassMapper.deleteClazzRelations(id);
        teachClassMapper.deleteStudentRelations(id);
        teachClassMapper.delete(id);
    }

    public void addStudent(Long teachClassId, Long studentId) {
        if (teachClassMapper.findById(teachClassId) == null) {
            throw new BizException(404, "教学班不存在");
        }
        User stu = userMapper.findById(studentId);
        if (stu == null || !"STUDENT".equals(stu.getRole())) {
            throw new BizException(400, "学生不存在");
        }
        teachClassMapper.addStudent(teachClassId, studentId);
    }

    public void removeStudent(Long teachClassId, Long studentId) {
        teachClassMapper.removeStudent(teachClassId, studentId);
    }

    public List<User> listClassStudents(Long teachClassId) {
        return teachClassMapper.listStudents(teachClassId).stream().peek(u -> u.setPassword(null)).toList();
    }

    public Map<String, Object> options() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("majors", majorMapper.listAll());
        map.put("classes", clazzMapper.listAll());
        map.put("courses", courseMapper.listAll());
        map.put("teachers", userMapper.findActiveByRole("TEACHER").stream().peek(u -> u.setPassword(null)).toList());
        map.put("assistants", userMapper.findActiveByRole("ASSISTANT").stream().peek(u -> u.setPassword(null)).toList());
        map.put("students", userMapper.findByRole("STUDENT").stream().peek(u -> u.setPassword(null)).toList());
        return map;
    }

    private String teacherRole(Long userId) {
        User u = userMapper.findById(userId);
        if (u == null || u.getStatus() == null || u.getStatus() == 0) {
            return null;
        }
        return u.getRole();
    }
}