package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.PageResult;
import com.jxust.homework.entity.AdminClass;
import com.jxust.homework.entity.SysUser;
import com.jxust.homework.mapper.AdminClassMapper;
import com.jxust.homework.mapper.MajorMapper;
import com.jxust.homework.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminClassService {

    private final AdminClassMapper adminClassMapper;
    private final MajorMapper majorMapper;
    private final SysUserMapper userMapper;

    public PageResult<Map<String, Object>> page(Long majorId, Integer grade, String keyword, long page, long size) {
        IPage<Map<String, Object>> p = adminClassMapper.selectClassPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)), majorId, grade, keyword);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public AdminClass create(AdminClass adminClass) {
        adminClass.setId(null);
        if (majorMapper.selectById(adminClass.getMajorId()) == null) {
            throw BusinessException.badRequest("所属专业不存在");
        }
        adminClassMapper.insert(adminClass);
        return adminClass;
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, AdminClass adminClass) {
        require(id);
        if (majorMapper.selectById(adminClass.getMajorId()) == null) {
            throw BusinessException.badRequest("所属专业不存在");
        }
        adminClass.setId(id);
        adminClassMapper.updateById(adminClass);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getClassId, id)) > 0) {
            throw BusinessException.conflict("该班级下存在学生，无法删除");
        }
        adminClassMapper.deleteById(id);
    }

    private AdminClass require(Long id) {
        AdminClass adminClass = adminClassMapper.selectById(id);
        if (adminClass == null) {
            throw BusinessException.notFound("行政班不存在");
        }
        return adminClass;
    }
}