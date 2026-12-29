package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.PageResult;
import com.jxust.homework.dto.UserSaveRequest;
import com.jxust.homework.entity.AdminClass;
import com.jxust.homework.entity.College;
import com.jxust.homework.entity.Major;
import com.jxust.homework.entity.Submission;
import com.jxust.homework.entity.SysUser;
import com.jxust.homework.entity.TeachingClass;
import com.jxust.homework.mapper.AdminClassMapper;
import com.jxust.homework.mapper.CollegeMapper;
import com.jxust.homework.mapper.MajorMapper;
import com.jxust.homework.mapper.SubmissionMapper;
import com.jxust.homework.mapper.SysUserMapper;
import com.jxust.homework.mapper.TeachingClassMapper;
import com.jxust.homework.mapper.TeachingClassStudentMapper;
import com.jxust.homework.entity.TeachingClassStudent;
import com.jxust.homework.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SysUserService {

    private static final String DEFAULT_PASSWORD = "123456";
    private static final Set<String> ROLES = Set.of("ADMIN", "TEACHER", "STUDENT");

    private final SysUserMapper userMapper;
    private final CollegeMapper collegeMapper;
    private final MajorMapper majorMapper;
    private final AdminClassMapper adminClassMapper;
    private final TeachingClassMapper teachingClassMapper;
    private final TeachingClassStudentMapper tcsMapper;
    private final SubmissionMapper submissionMapper;
    private final PasswordEncoder passwordEncoder;

    public PageResult<Map<String, Object>> page(String role, Long collegeId, Long majorId, Long classId,
                                                Integer status, String keyword, long page, long size) {
        IPage<Map<String, Object>> p = userMapper.selectUserPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)),
                role, collegeId, majorId, classId, status, keyword);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    public List<Map<String, Object>> options(String role, Long collegeId) {
        String r = normalizeRole(role);
        return userMapper.selectUserOptions(r, collegeId);
    }

    public SysUser detail(Long id) {
        return require(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public SysUser create(UserSaveRequest req) {
        String username = req.username() == null ? "" : req.username().trim();
        if (!StringUtils.hasText(username)) {
            throw BusinessException.badRequest("用户名不能为空");
        }
        if (username.length() > 50) {
            throw BusinessException.badRequest("用户名不能超过 50 个字符");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)) > 0) {
            throw BusinessException.conflict("用户名已存在");
        }
        String role = normalizeRole(req.role());
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setRole(role);
        user.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        user.setStatus(1);
        applyFields(user, req, role);
        userMapper.insert(user);
        user.setPassword(null);
        return user;
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, UserSaveRequest req) {
        SysUser user = require(id);
        String role = user.getRole();
        applyFields(user, req, role);
        userMapper.updateById(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw BusinessException.badRequest("状态只能为启用或禁用");
        }
        require(id);
        if (id.equals(UserContext.requireUserId()) && status == 0) {
            throw BusinessException.conflict("不能禁用当前登录账号");
        }
        SysUser update = new SysUser();
        update.setId(id);
        update.setStatus(status);
        userMapper.updateById(update);
    }

    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id) {
        require(id);
        SysUser update = new SysUser();
        update.setId(id);
        update.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        userMapper.updateById(update);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        SysUser user = require(id);
        if (id.equals(UserContext.requireUserId())) {
            throw BusinessException.conflict("不能删除当前登录账号");
        }
        if ("TEACHER".equals(user.getRole())) {
            if (teachingClassMapper.selectCount(new LambdaQueryWrapper<TeachingClass>()
                    .eq(TeachingClass::getTeacherId, id)) > 0) {
                throw BusinessException.conflict("该教师仍有任教的教学班，无法删除");
            }
        } else if ("STUDENT".equals(user.getRole())) {
            if (tcsMapper.selectCount(new LambdaQueryWrapper<TeachingClassStudent>()
                    .eq(TeachingClassStudent::getStudentId, id)) > 0
                    || submissionMapper.selectCount(new LambdaQueryWrapper<Submission>()
                    .eq(Submission::getStudentId, id)) > 0) {
                throw BusinessException.conflict("该学生存在选课或提交记录，无法删除");
            }
        }
        userMapper.deleteById(id);
    }

    private void applyFields(SysUser user, UserSaveRequest req, String role) {
        user.setRealName(req.realName().trim());
        user.setGender(req.gender() == null ? 0 : req.gender());
        user.setPhone(req.phone());
        user.setEmail(req.email());
        if ("ADMIN".equals(role)) {
            user.setCollegeId(null);
            user.setMajorId(null);
            user.setClassId(null);
            user.setTitle(null);
        } else if ("TEACHER".equals(role)) {
            if (req.collegeId() == null) {
                throw BusinessException.badRequest("教师必须选择所属学院");
            }
            College college = collegeMapper.selectById(req.collegeId());
            if (college == null) {
                throw BusinessException.badRequest("所属学院不存在");
            }
            user.setCollegeId(req.collegeId());
            user.setTitle(req.title());
            user.setMajorId(null);
            user.setClassId(null);
        } else {
            if (req.collegeId() == null || req.majorId() == null || req.classId() == null) {
                throw BusinessException.badRequest("学生必须选择所属学院、专业和行政班");
            }
            Major major = majorMapper.selectById(req.majorId());
            if (major == null || !major.getCollegeId().equals(req.collegeId())) {
                throw BusinessException.badRequest("所选专业不属于该学院");
            }
            AdminClass adminClass = adminClassMapper.selectById(req.classId());
            if (adminClass == null || !adminClass.getMajorId().equals(req.majorId())) {
                throw BusinessException.badRequest("所选行政班不属于该专业");
            }
            user.setCollegeId(req.collegeId());
            user.setMajorId(req.majorId());
            user.setClassId(req.classId());
            user.setTitle(null);
        }
    }

    private String normalizeRole(String role) {
        String r = role == null ? "" : role.trim().toUpperCase();
        if (!ROLES.contains(r)) {
            throw BusinessException.badRequest("角色不合法");
        }
        return r;
    }

    private SysUser require(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        user.setPassword(null);
        return user;
    }
}