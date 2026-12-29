package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.dto.LoginRequest;
import com.jxust.homework.dto.PasswordRequest;
import com.jxust.homework.dto.ProfileRequest;
import com.jxust.homework.entity.AdminClass;
import com.jxust.homework.entity.College;
import com.jxust.homework.entity.Major;
import com.jxust.homework.entity.SysUser;
import com.jxust.homework.mapper.AdminClassMapper;
import com.jxust.homework.mapper.CollegeMapper;
import com.jxust.homework.mapper.MajorMapper;
import com.jxust.homework.mapper.SysUserMapper;
import com.jxust.homework.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录认证与个人中心
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final CollegeMapper collegeMapper;
    private final MajorMapper majorMapper;
    private final AdminClassMapper adminClassMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public Map<String, Object> login(LoginRequest req) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.username().trim()));
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword())) {
            throw BusinessException.badRequest("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(update);

        String token = jwtUtil.generateToken(user.getId(), user.getRole());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("user", buildUserInfo(user));
        return data;
    }

    public Map<String, Object> getUserInfo(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return buildUserInfo(user);
    }

    public void updatePassword(Long userId, PasswordRequest req) {
        if (req.newPassword().length() < 6 || req.newPassword().length() > 20) {
            throw BusinessException.badRequest("新密码长度需为 6~20 位");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        if (!passwordEncoder.matches(req.oldPassword(), user.getPassword())) {
            throw BusinessException.badRequest("原密码不正确");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(req.newPassword()));
        userMapper.updateById(update);
    }

    public Map<String, Object> updateProfile(Long userId, ProfileRequest req) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        user.setPhone(req.phone());
        user.setEmail(req.email());
        user.setAvatar(req.avatar());
        userMapper.updateById(user);
        return buildUserInfo(userMapper.selectById(userId));
    }

    private Map<String, Object> buildUserInfo(SysUser u) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("id", u.getId());
        info.put("username", u.getUsername());
        info.put("realName", u.getRealName());
        info.put("role", u.getRole());
        info.put("avatar", u.getAvatar());
        info.put("gender", u.getGender());
        info.put("phone", u.getPhone());
        info.put("email", u.getEmail());
        info.put("title", u.getTitle());

        College college = u.getCollegeId() == null ? null : collegeMapper.selectById(u.getCollegeId());
        Major major = u.getMajorId() == null ? null : majorMapper.selectById(u.getMajorId());
        AdminClass adminClass = u.getClassId() == null ? null : adminClassMapper.selectById(u.getClassId());

        info.put("collegeId", u.getCollegeId());
        info.put("collegeName", college == null ? null : college.getCollegeName());
        info.put("majorId", u.getMajorId());
        info.put("majorName", major == null ? null : major.getMajorName());
        info.put("classId", u.getClassId());
        info.put("className", adminClass == null ? null : adminClass.getClassName());
        return info;
    }

    /**
     * 去除敏感字段后的用户对象（供其他服务复用）
     */
    public SysUser safeUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        user.setPassword(null);
        return user;
    }

    public boolean hasText(String s) {
        return StringUtils.hasText(s);
    }
}