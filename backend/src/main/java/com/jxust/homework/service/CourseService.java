package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.PageResult;
import com.jxust.homework.entity.Course;
import com.jxust.homework.entity.TeachingClass;
import com.jxust.homework.mapper.CollegeMapper;
import com.jxust.homework.mapper.CourseMapper;
import com.jxust.homework.mapper.TeachingClassMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseMapper courseMapper;
    private final CollegeMapper collegeMapper;
    private final TeachingClassMapper teachingClassMapper;

    public PageResult<Map<String, Object>> page(Long collegeId, Integer courseType, String keyword, long page, long size) {
        IPage<Map<String, Object>> p = courseMapper.selectCoursePage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)), collegeId, courseType, keyword);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public Course create(Course course) {
        course.setId(null);
        if (collegeMapper.selectById(course.getCollegeId()) == null) {
            throw BusinessException.badRequest("开课学院不存在");
        }
        if (course.getCourseType() != 1 && course.getCourseType() != 2) {
            throw BusinessException.badRequest("课程类型只能为必修或选修");
        }
        checkCodeUnique(course.getCourseCode(), null);
        courseMapper.insert(course);
        return course;
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, Course course) {
        require(id);
        if (collegeMapper.selectById(course.getCollegeId()) == null) {
            throw BusinessException.badRequest("开课学院不存在");
        }
        if (course.getCourseType() != 1 && course.getCourseType() != 2) {
            throw BusinessException.badRequest("课程类型只能为必修或选修");
        }
        checkCodeUnique(course.getCourseCode(), id);
        course.setId(id);
        courseMapper.updateById(course);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        if (teachingClassMapper.selectCount(new LambdaQueryWrapper<TeachingClass>()
                .eq(TeachingClass::getCourseId, id)) > 0) {
            throw BusinessException.conflict("该课程下存在教学班，无法删除");
        }
        courseMapper.deleteById(id);
    }

    private Course require(Long id) {
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw BusinessException.notFound("课程不存在");
        }
        return course;
    }

    private void checkCodeUnique(String code, Long excludeId) {
        LambdaQueryWrapper<Course> qw = new LambdaQueryWrapper<Course>().eq(Course::getCourseCode, code);
        if (excludeId != null) {
            qw.ne(Course::getId, excludeId);
        }
        if (courseMapper.selectCount(qw) > 0) {
            throw BusinessException.conflict("课程代码已存在");
        }
    }
}