package com.jxust.homework.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jxust.homework.common.Result;
import com.jxust.homework.entity.AdminClass;
import com.jxust.homework.entity.College;
import com.jxust.homework.entity.Major;
import com.jxust.homework.mapper.AdminClassMapper;
import com.jxust.homework.mapper.CollegeMapper;
import com.jxust.homework.mapper.MajorMapper;
import com.jxust.homework.mapper.TeachingClassMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 公共下拉选项接口（登录后任意角色可访问）
 */
@RestController
@RequestMapping("/api/common")
@RequiredArgsConstructor
public class CommonController {

    private final CollegeMapper collegeMapper;
    private final MajorMapper majorMapper;
    private final AdminClassMapper adminClassMapper;
    private final TeachingClassMapper teachingClassMapper;

    @GetMapping("/colleges")
    public Result<List<College>> colleges() {
        return Result.ok(collegeMapper.selectList(new LambdaQueryWrapper<College>()
                .orderByAsc(College::getSortOrder).orderByAsc(College::getId)));
    }

    @GetMapping("/majors")
    public Result<List<Major>> majors(@RequestParam(required = false) Long collegeId) {
        LambdaQueryWrapper<Major> qw = new LambdaQueryWrapper<>();
        if (collegeId != null) {
            qw.eq(Major::getCollegeId, collegeId);
        }
        qw.orderByAsc(Major::getId);
        return Result.ok(majorMapper.selectList(qw));
    }

    @GetMapping("/classes")
    public Result<List<AdminClass>> classes(@RequestParam(required = false) Long majorId) {
        LambdaQueryWrapper<AdminClass> qw = new LambdaQueryWrapper<>();
        if (majorId != null) {
            qw.eq(AdminClass::getMajorId, majorId);
        }
        qw.orderByDesc(AdminClass::getGrade).orderByAsc(AdminClass::getId);
        return Result.ok(adminClassMapper.selectList(qw));
    }

    @GetMapping("/semesters")
    public Result<List<String>> semesters() {
        List<String> list = new ArrayList<>(teachingClassMapper.selectSemesters());
        return Result.ok(list);
    }
}