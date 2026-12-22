package com.codehive.homework.service;

import com.codehive.homework.common.AuthContext;
import com.codehive.homework.common.BizException;
import com.codehive.homework.common.JwtUtil;
import com.codehive.homework.common.PasswordUtil;
import com.codehive.homework.dto.LoginRequest;
import com.codehive.homework.dto.PasswordChangeRequest;
import com.codehive.homework.dto.RegisterRequest;
import com.codehive.homework.entity.Clazz;
import com.codehive.homework.entity.User;
import com.codehive.homework.mapper.ClazzMapper;
import com.codehive.homework.mapper.MajorMapper;
import com.codehive.homework.mapper.TeachClassMapper;
import com.codehive.homework.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final MajorMapper majorMapper;
    private final ClazzMapper clazzMapper;
    private final TeachClassMapper teachClassMapper;
    private final JwtUtil jwtUtil;

    public Map<String, Object> login(LoginRequest req) {
        User user = userMapper.findByUsername(req.getUsername().trim());
        if (user == null || !PasswordUtil.matches(req.getPassword(), user.getPassword())) {
            throw new BizException(400, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BizException(403, "账号已被停用，请联系管理员");
        }
        return buildLoginResult(user);
    }

    public Map<String, Object> register(RegisterRequest req) {
        String username = req.getUsername().trim();
        if (userMapper.countByUsername(username) > 0) {
            throw new BizException(400, "用户名已被占用");
        }
        if (userMapper.countByStudentNo(req.getStudentNo().trim()) > 0) {
            throw new BizException(400, "该学号已注册，请直接登录或联系管理员");
        }
        Clazz clazz = clazzMapper.findById(req.getClassId());
        if (clazz == null) {
            throw new BizException(400, "所选班级不存在");
        }
        if (!clazz.getMajorId().equals(req.getMajorId())) {
            throw new BizException(400, "所选班级与专业不匹配");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(PasswordUtil.hash(req.getPassword()));
        user.setRealName(req.getRealName().trim());
        user.setRole("STUDENT");
        user.setStudentNo(req.getStudentNo().trim());
        user.setGender(req.getGender() == null ? 1 : req.getGender());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setMajorId(req.getMajorId());
        user.setClassId(req.getClassId());
        user.setStatus(1);
        userMapper.insert(user);
        // 自动加入该行政班对应的教学班，注册后即可看到任课教师已发布的作业
        for (Long tcId : teachClassMapper.listTeachClassIdsByClazz(req.getClassId())) {
            teachClassMapper.addStudent(tcId, user.getId());
        }
        return buildLoginResult(userMapper.findById(user.getId()));
    }

    public User me() {
        User user = userMapper.findById(AuthContext.userId());
        if (user == null) {
            throw new BizException(401, "账号不存在");
        }
        user.setPassword(null);
        return user;
    }

    public void changePassword(PasswordChangeRequest req) {
        User user = userMapper.findById(AuthContext.userId());
        if (user == null || !PasswordUtil.matches(req.getOldPassword(), user.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        if (req.getOldPassword().equals(req.getNewPassword())) {
            throw new BizException(400, "新密码不能与原密码相同");
        }
        userMapper.updatePassword(user.getId(), PasswordUtil.hash(req.getNewPassword()));
    }

    public Map<String, Object> registerOptions() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("majors", majorMapper.listAll());
        map.put("classes", clazzMapper.listAll());
        return map;
    }

    private Map<String, Object> buildLoginResult(User user) {
        String token = jwtUtil.createToken(user.getId(), user.getRole());
        user.setPassword(null);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("token", token);
        map.put("user", user);
        return map;
    }
}