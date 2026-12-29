package com.jxust.homework.controller;

import com.jxust.homework.common.PageResult;
import com.jxust.homework.common.Result;
import com.jxust.homework.dto.GradeRequest;
import com.jxust.homework.dto.HomeworkSaveRequest;
import com.jxust.homework.entity.Homework;
import com.jxust.homework.entity.Submission;
import com.jxust.homework.service.TeacherHomeworkService;
import com.jxust.homework.service.TeacherService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 教师端接口（/api/teacher/**）：工作台、我的教学班、作业管理、批改中心、统计
 */
@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;
    private final TeacherHomeworkService teacherHomeworkService;

    // ---------- 工作台 ----------

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(teacherService.dashboard());
    }

    // ---------- 教学班 ----------

    @GetMapping("/teaching-classes")
    public Result<PageResult<Map<String, Object>>> classes(@RequestParam(required = false) String semester,
                                                           @RequestParam(required = false) String keyword,
                                                           @RequestParam(defaultValue = "1") long page,
                                                           @RequestParam(defaultValue = "10") long size) {
        return Result.ok(teacherService.classes(semester, keyword, page, size));
    }

    @GetMapping("/teaching-classes/{id}")
    public Result<Map<String, Object>> classDetail(@PathVariable Long id) {
        return Result.ok(teacherService.classDetail(id));
    }

    @GetMapping("/teaching-classes/{id}/students")
    public Result<PageResult<Map<String, Object>>> classStudents(@PathVariable Long id,
                                                                 @RequestParam(required = false) String keyword,
                                                                 @RequestParam(defaultValue = "1") long page,
                                                                 @RequestParam(defaultValue = "10") long size) {
        return Result.ok(teacherService.classStudents(id, keyword, page, size));
    }

    @GetMapping("/teaching-classes/{id}/grades")
    public Result<PageResult<Map<String, Object>>> classGrades(@PathVariable Long id,
                                                               @RequestParam(defaultValue = "1") long page,
                                                               @RequestParam(defaultValue = "10") long size) {
        return Result.ok(teacherService.classGrades(id, page, size));
    }

    // ---------- 作业管理 ----------

    @GetMapping("/homeworks")
    public Result<PageResult<Map<String, Object>>> homeworks(@RequestParam(required = false) Long teachingClassId,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(defaultValue = "1") long page,
                                                             @RequestParam(defaultValue = "10") long size) {
        return Result.ok(teacherHomeworkService.page(teachingClassId, status, keyword, page, size));
    }

    @GetMapping("/homeworks/{id}")
    public Result<Map<String, Object>> homeworkDetail(@PathVariable Long id) {
        return Result.ok(teacherHomeworkService.detail(id));
    }

    @PostMapping("/homeworks")
    public Result<Homework> createHomework(@RequestBody HomeworkSaveRequest req) {
        return Result.ok(teacherHomeworkService.create(req));
    }

    @PutMapping("/homeworks/{id}")
    public Result<Homework> updateHomework(@PathVariable Long id, @RequestBody HomeworkSaveRequest req) {
        return Result.ok(teacherHomeworkService.update(id, req));
    }

    @PutMapping("/homeworks/{id}/publish")
    public Result<Map<String, Object>> publishHomework(@PathVariable Long id) {
        return Result.ok(teacherHomeworkService.publish(id));
    }

    @DeleteMapping("/homeworks/{id}")
    public Result<Void> deleteHomework(@PathVariable Long id) {
        teacherHomeworkService.delete(id);
        return Result.ok();
    }

    // ---------- 批改中心 ----------

    @GetMapping("/homeworks/{id}/submissions")
    public Result<PageResult<Map<String, Object>>> submissions(@PathVariable Long id,
                                                               @RequestParam(required = false) String status,
                                                               @RequestParam(required = false) Integer late,
                                                               @RequestParam(required = false) String keyword,
                                                               @RequestParam(defaultValue = "1") long page,
                                                               @RequestParam(defaultValue = "10") long size) {
        return Result.ok(teacherHomeworkService.submissions(id, status, late, keyword, page, size));
    }

    @GetMapping("/homeworks/{id}/statistics")
    public Result<Map<String, Object>> statistics(@PathVariable Long id) {
        return Result.ok(teacherHomeworkService.statistics(id));
    }

    @GetMapping("/submissions/{id}")
    public Result<Map<String, Object>> submissionDetail(@PathVariable Long id) {
        return Result.ok(teacherHomeworkService.submissionDetail(id));
    }

    @PutMapping("/submissions/{id}/grade")
    public Result<Submission> grade(@PathVariable Long id, @RequestBody GradeRequest req) {
        return Result.ok(teacherHomeworkService.grade(id, req));
    }
}