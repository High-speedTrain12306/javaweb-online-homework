package com.jxust.homework.controller;

import com.jxust.homework.common.PageResult;
import com.jxust.homework.common.Result;
import com.jxust.homework.dto.AddStudentsRequest;
import com.jxust.homework.dto.BatchStudentsRequest;
import com.jxust.homework.entity.TeachingClass;
import com.jxust.homework.service.TeachingClassService;
import jakarta.validation.Valid;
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

@RestController
@RequestMapping("/api/admin/teaching-classes")
@RequiredArgsConstructor
public class AdminTeachingClassController {

    private final TeachingClassService teachingClassService;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(required = false) String semester,
                                                        @RequestParam(required = false) Long collegeId,
                                                        @RequestParam(required = false) Long teacherId,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size) {
        return Result.ok(teachingClassService.page(semester, collegeId, teacherId, keyword, page, size));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(teachingClassService.detail(id));
    }

    @PostMapping
    public Result<TeachingClass> create(@Valid @RequestBody TeachingClass tc) {
        return Result.ok(teachingClassService.create(tc));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody TeachingClass tc) {
        teachingClassService.update(id, tc);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        teachingClassService.delete(id);
        return Result.ok();
    }

    @GetMapping("/{id}/students")
    public Result<PageResult<Map<String, Object>>> students(@PathVariable Long id,
                                                            @RequestParam(required = false) String keyword,
                                                            @RequestParam(defaultValue = "1") long page,
                                                            @RequestParam(defaultValue = "10") long size) {
        return Result.ok(teachingClassService.studentsPage(id, keyword, page, size));
    }

    @GetMapping("/{id}/student-candidates")
    public Result<PageResult<Map<String, Object>>> candidates(@PathVariable Long id,
                                                              @RequestParam(required = false) Long classId,
                                                              @RequestParam(required = false) String keyword,
                                                              @RequestParam(defaultValue = "1") long page,
                                                              @RequestParam(defaultValue = "10") long size) {
        return Result.ok(teachingClassService.candidatesPage(id, classId, keyword, page, size));
    }

    @PostMapping("/{id}/students")
    public Result<Map<String, Object>> addStudents(@PathVariable Long id,
                                                   @Valid @RequestBody AddStudentsRequest req) {
        return Result.ok(teachingClassService.addStudents(id, req.studentIds()));
    }

    @PostMapping("/{id}/students/batch")
    public Result<Map<String, Object>> batchAddStudents(@PathVariable Long id,
                                                        @Valid @RequestBody BatchStudentsRequest req) {
        return Result.ok(teachingClassService.batchAddByClasses(id, req.classIds()));
    }

    @DeleteMapping("/{id}/students/{studentId}")
    public Result<Void> removeStudent(@PathVariable Long id, @PathVariable Long studentId) {
        teachingClassService.removeStudent(id, studentId);
        return Result.ok();
    }
}