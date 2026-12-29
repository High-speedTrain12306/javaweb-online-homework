package com.jxust.homework.controller;

import com.jxust.homework.common.PageResult;
import com.jxust.homework.common.Result;
import com.jxust.homework.dto.SubmissionSaveRequest;
import com.jxust.homework.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 学生端接口（/api/student/**）：工作台、我的课程、我的作业、提交、成绩
 */
@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(studentService.dashboard());
    }

    @GetMapping("/teaching-classes")
    public Result<PageResult<Map<String, Object>>> classes(@RequestParam(defaultValue = "1") long page,
                                                           @RequestParam(defaultValue = "10") long size) {
        return Result.ok(studentService.classes(page, size));
    }

    @GetMapping("/teaching-classes/{id}")
    public Result<Map<String, Object>> classDetail(@PathVariable Long id) {
        return Result.ok(studentService.classDetail(id));
    }

    @GetMapping("/homeworks")
    public Result<PageResult<Map<String, Object>>> homeworks(@RequestParam(required = false) Long teachingClassId,
                                                             @RequestParam(required = false) String status,
                                                             @RequestParam(defaultValue = "1") long page,
                                                             @RequestParam(defaultValue = "10") long size) {
        return Result.ok(studentService.homeworks(teachingClassId, status, page, size));
    }

    @GetMapping("/homeworks/{id}")
    public Result<Map<String, Object>> homeworkDetail(@PathVariable Long id) {
        return Result.ok(studentService.homeworkDetail(id));
    }

    @PostMapping("/homeworks/{id}/submission")
    public Result<Map<String, Object>> submit(@PathVariable Long id, @RequestBody SubmissionSaveRequest req) {
        return Result.ok(studentService.submit(id, req));
    }

    @GetMapping("/scores")
    public Result<PageResult<Map<String, Object>>> scores(@RequestParam(required = false) Long teachingClassId,
                                                          @RequestParam(defaultValue = "1") long page,
                                                          @RequestParam(defaultValue = "10") long size) {
        return Result.ok(studentService.scores(teachingClassId, page, size));
    }
}