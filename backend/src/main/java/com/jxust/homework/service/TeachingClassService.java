package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.PageResult;
import com.jxust.homework.entity.Course;
import com.jxust.homework.entity.Homework;
import com.jxust.homework.entity.SysUser;
import com.jxust.homework.entity.TeachingClass;
import com.jxust.homework.entity.TeachingClassStudent;
import com.jxust.homework.mapper.CourseMapper;
import com.jxust.homework.mapper.HomeworkMapper;
import com.jxust.homework.mapper.SysUserMapper;
import com.jxust.homework.mapper.TeachingClassMapper;
import com.jxust.homework.mapper.TeachingClassStudentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TeachingClassService {

    private final TeachingClassMapper teachingClassMapper;
    private final CourseMapper courseMapper;
    private final SysUserMapper userMapper;
    private final TeachingClassStudentMapper tcsMapper;
    private final HomeworkMapper homeworkMapper;

    public PageResult<Map<String, Object>> page(String semester, Long collegeId, Long teacherId,
                                                String keyword, long page, long size) {
        IPage<Map<String, Object>> p = teachingClassMapper.selectTeachingClassPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)),
                semester, collegeId, teacherId, keyword);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    public Map<String, Object> detail(Long id) {
        require(id);
        return teachingClassMapper.selectDetailById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public TeachingClass create(TeachingClass tc) {
        tc.setId(null);
        validateRefs(tc);
        checkCodeUnique(tc.getClassCode(), null);
        if (tc.getCapacity() == null) {
            tc.setCapacity(60);
        }
        if (tc.getStatus() == null) {
            tc.setStatus(1);
        }
        teachingClassMapper.insert(tc);
        return tc;
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TeachingClass tc) {
        TeachingClass existing = require(id);
        validateRefs(tc);
        checkCodeUnique(tc.getClassCode(), id);
        if (tc.getCapacity() == null) {
            tc.setCapacity(existing.getCapacity());
        }
        if (tc.getStatus() == null) {
            tc.setStatus(existing.getStatus());
        }
        tc.setId(id);
        teachingClassMapper.updateById(tc);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        if (tcsMapper.selectCount(new LambdaQueryWrapper<TeachingClassStudent>()
                .eq(TeachingClassStudent::getTeachingClassId, id)) > 0) {
            throw BusinessException.conflict("该教学班已有选课学生，无法删除");
        }
        if (homeworkMapper.selectCount(new LambdaQueryWrapper<Homework>()
                .eq(Homework::getTeachingClassId, id)) > 0) {
            throw BusinessException.conflict("该教学班已有作业，无法删除");
        }
        teachingClassMapper.deleteById(id);
    }

    public PageResult<Map<String, Object>> studentsPage(Long id, String keyword, long page, long size) {
        require(id);
        IPage<Map<String, Object>> p = teachingClassMapper.selectStudentsPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)), id, keyword);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    public PageResult<Map<String, Object>> candidatesPage(Long id, Long classId, String keyword, long page, long size) {
        require(id);
        IPage<Map<String, Object>> p = userMapper.selectStudentCandidates(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)), id, classId, keyword);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> addStudents(Long id, List<Long> studentIds) {
        TeachingClass tc = require(id);
        return addStudentsInternal(tc, studentIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchAddByClasses(Long id, List<Long> classIds) {
        TeachingClass tc = require(id);
        List<SysUser> students = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getClassId, classIds)
                .eq(SysUser::getRole, "STUDENT")
                .eq(SysUser::getStatus, 1)
                .orderByAsc(SysUser::getUsername));
        if (students.isEmpty()) {
            throw BusinessException.badRequest("所选行政班下没有可添加的学生");
        }
        List<Long> ids = students.stream().map(SysUser::getId).toList();
        return addStudentsInternal(tc, ids);
    }

    @Transactional(rollbackFor = Exception.class)
    public void removeStudent(Long id, Long studentId) {
        require(id);
        int rows = tcsMapper.delete(new LambdaQueryWrapper<TeachingClassStudent>()
                .eq(TeachingClassStudent::getTeachingClassId, id)
                .eq(TeachingClassStudent::getStudentId, studentId));
        if (rows == 0) {
            throw BusinessException.notFound("该学生不在教学班中");
        }
    }

    private Map<String, Object> addStudentsInternal(TeachingClass tc, List<Long> studentIds) {
        Long classId = tc.getId();
        Set<Long> existing = tcsMapper.selectList(new LambdaQueryWrapper<TeachingClassStudent>()
                        .eq(TeachingClassStudent::getTeachingClassId, classId))
                .stream().map(TeachingClassStudent::getStudentId).collect(Collectors.toSet());

        List<Long> distinctIds = studentIds.stream().filter(Objects::nonNull).distinct().toList();
        List<Long> toAdd = new ArrayList<>();
        int skipped = 0;
        for (Long sid : distinctIds) {
            if (existing.contains(sid)) {
                skipped++;
                continue;
            }
            SysUser user = userMapper.selectById(sid);
            if (user == null || !"STUDENT".equals(user.getRole())) {
                skipped++;
                continue;
            }
            toAdd.add(sid);
        }
        if (existing.size() + toAdd.size() > tc.getCapacity()) {
            throw BusinessException.conflict("超出教学班容量（当前 " + existing.size()
                    + " 人，容量 " + tc.getCapacity() + " 人）");
        }
        for (Long sid : toAdd) {
            TeachingClassStudent tcs = new TeachingClassStudent();
            tcs.setTeachingClassId(classId);
            tcs.setStudentId(sid);
            tcsMapper.insert(tcs);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("addedCount", toAdd.size());
        result.put("skippedCount", skipped);
        return result;
    }

    private void validateRefs(TeachingClass tc) {
        Course course = courseMapper.selectById(tc.getCourseId());
        if (course == null) {
            throw BusinessException.badRequest("所选课程不存在");
        }
        SysUser teacher = userMapper.selectById(tc.getTeacherId());
        if (teacher == null || !"TEACHER".equals(teacher.getRole())) {
            throw BusinessException.badRequest("授课教师不存在或角色不正确");
        }
        if (tc.getStatus() != null && (tc.getStatus() < 0 || tc.getStatus() > 2)) {
            throw BusinessException.badRequest("教学班状态不合法");
        }
    }

    private TeachingClass require(Long id) {
        TeachingClass tc = teachingClassMapper.selectById(id);
        if (tc == null) {
            throw BusinessException.notFound("教学班不存在");
        }
        return tc;
    }

    private void checkCodeUnique(String code, Long excludeId) {
        LambdaQueryWrapper<TeachingClass> qw = new LambdaQueryWrapper<TeachingClass>()
                .eq(TeachingClass::getClassCode, code);
        if (excludeId != null) {
            qw.ne(TeachingClass::getId, excludeId);
        }
        if (teachingClassMapper.selectCount(qw) > 0) {
            throw BusinessException.conflict("教学班编号已存在");
        }
    }
}