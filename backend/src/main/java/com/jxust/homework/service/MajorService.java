package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.PageResult;
import com.jxust.homework.entity.AdminClass;
import com.jxust.homework.entity.Major;
import com.jxust.homework.entity.SysUser;
import com.jxust.homework.mapper.AdminClassMapper;
import com.jxust.homework.mapper.CollegeMapper;
import com.jxust.homework.mapper.MajorMapper;
import com.jxust.homework.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class MajorService {

    private final MajorMapper majorMapper;
    private final CollegeMapper collegeMapper;
    private final AdminClassMapper adminClassMapper;
    private final SysUserMapper userMapper;

    public PageResult<Map<String, Object>> page(Long collegeId, String keyword, long page, long size) {
        IPage<Map<String, Object>> p = majorMapper.selectMajorPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)), collegeId, keyword);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public Major create(Major major) {
        major.setId(null);
        if (collegeMapper.selectById(major.getCollegeId()) == null) {
            throw BusinessException.badRequest("所属学院不存在");
        }
        checkCodeUnique(major.getMajorCode(), null);
        majorMapper.insert(major);
        return major;
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, Major major) {
        require(id);
        if (collegeMapper.selectById(major.getCollegeId()) == null) {
            throw BusinessException.badRequest("所属学院不存在");
        }
        checkCodeUnique(major.getMajorCode(), id);
        major.setId(id);
        majorMapper.updateById(major);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        if (adminClassMapper.selectCount(new LambdaQueryWrapper<AdminClass>().eq(AdminClass::getMajorId, id)) > 0) {
            throw BusinessException.conflict("该专业下存在行政班，无法删除");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getMajorId, id)) > 0) {
            throw BusinessException.conflict("该专业下存在学生，无法删除");
        }
        majorMapper.deleteById(id);
    }

    private Major require(Long id) {
        Major major = majorMapper.selectById(id);
        if (major == null) {
            throw BusinessException.notFound("专业不存在");
        }
        return major;
    }

    private void checkCodeUnique(String code, Long excludeId) {
        LambdaQueryWrapper<Major> qw = new LambdaQueryWrapper<Major>().eq(Major::getMajorCode, code);
        if (excludeId != null) {
            qw.ne(Major::getId, excludeId);
        }
        if (majorMapper.selectCount(qw) > 0) {
            throw BusinessException.conflict("专业代码已存在");
        }
    }
}