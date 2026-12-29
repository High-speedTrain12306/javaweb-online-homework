package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.PageResult;
import com.jxust.homework.entity.College;
import com.jxust.homework.entity.Course;
import com.jxust.homework.entity.Major;
import com.jxust.homework.entity.SysUser;
import com.jxust.homework.mapper.CollegeMapper;
import com.jxust.homework.mapper.CourseMapper;
import com.jxust.homework.mapper.MajorMapper;
import com.jxust.homework.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CollegeService {

    private final CollegeMapper collegeMapper;
    private final MajorMapper majorMapper;
    private final CourseMapper courseMapper;
    private final SysUserMapper userMapper;

    public PageResult<College> page(String keyword, long page, long size) {
        LambdaQueryWrapper<College> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(College::getCollegeName, keyword).or().like(College::getCollegeCode, keyword));
        }
        qw.orderByAsc(College::getSortOrder).orderByAsc(College::getId);
        Page<College> p = collegeMapper.selectPage(new Page<>(Math.max(page, 1), clampSize(size)), qw);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    public List<College> listAll() {
        return collegeMapper.selectList(new LambdaQueryWrapper<College>()
                .orderByAsc(College::getSortOrder).orderByAsc(College::getId));
    }

    @Transactional(rollbackFor = Exception.class)
    public College create(College college) {
        college.setId(null);
        if (college.getSortOrder() == null) {
            college.setSortOrder(0);
        }
        checkCodeUnique(college.getCollegeCode(), null);
        collegeMapper.insert(college);
        return college;
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, College college) {
        require(id);
        checkCodeUnique(college.getCollegeCode(), id);
        college.setId(id);
        collegeMapper.updateById(college);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        if (majorMapper.selectCount(new LambdaQueryWrapper<Major>().eq(Major::getCollegeId, id)) > 0) {
            throw BusinessException.conflict("该学院下存在专业，无法删除");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getCollegeId, id)) > 0) {
            throw BusinessException.conflict("该学院下存在用户，无法删除");
        }
        if (courseMapper.selectCount(new LambdaQueryWrapper<Course>().eq(Course::getCollegeId, id)) > 0) {
            throw BusinessException.conflict("该学院下存在课程，无法删除");
        }
        collegeMapper.deleteById(id);
    }

    private College require(Long id) {
        College college = collegeMapper.selectById(id);
        if (college == null) {
            throw BusinessException.notFound("学院不存在");
        }
        return college;
    }

    private void checkCodeUnique(String code, Long excludeId) {
        LambdaQueryWrapper<College> qw = new LambdaQueryWrapper<College>().eq(College::getCollegeCode, code);
        if (excludeId != null) {
            qw.ne(College::getId, excludeId);
        }
        if (collegeMapper.selectCount(qw) > 0) {
            throw BusinessException.conflict("学院代码已存在");
        }
    }

    private long clampSize(long size) {
        return Math.min(Math.max(size, 1), 50);
    }
}