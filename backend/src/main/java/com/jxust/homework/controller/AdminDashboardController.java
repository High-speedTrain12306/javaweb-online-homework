package com.jxust.homework.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jxust.homework.common.Result;
import com.jxust.homework.entity.SysUser;
import com.jxust.homework.mapper.AdminClassMapper;
import com.jxust.homework.mapper.CollegeMapper;
import com.jxust.homework.mapper.CourseMapper;
import com.jxust.homework.mapper.MajorMapper;
import com.jxust.homework.mapper.SysUserMapper;
import com.jxust.homework.mapper.TeachingClassMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final CollegeMapper collegeMapper;
    private final MajorMapper majorMapper;
    private final AdminClassMapper adminClassMapper;
    private final SysUserMapper userMapper;
    private final CourseMapper courseMapper;
    private final TeachingClassMapper teachingClassMapper;

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("collegeCount", collegeMapper.selectCount(null));
        data.put("majorCount", majorMapper.selectCount(null));
        data.put("classCount", adminClassMapper.selectCount(null));
        data.put("teacherCount", userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "TEACHER")));
        data.put("studentCount", userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "STUDENT")));
        data.put("courseCount", courseMapper.selectCount(null));
        data.put("teachingClassCount", teachingClassMapper.selectCount(null));
        data.put("majorStudentStats", majorMapper.selectMajorStudentStats());
        data.put("teachingClassStats", teachingClassMapper.selectDashboardStats());
        return Result.ok(data);
    }
}