package com.jxust.homework.controller;

import com.jxust.homework.common.PageResult;
import com.jxust.homework.common.Result;
import com.jxust.homework.entity.Major;
import com.jxust.homework.service.MajorService;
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
@RequestMapping("/api/admin/majors")
@RequiredArgsConstructor
public class AdminMajorController {

    private final MajorService majorService;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(required = false) Long collegeId,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size) {
        return Result.ok(majorService.page(collegeId, keyword, page, size));
    }

    @PostMapping
    public Result<Major> create(@Valid @RequestBody Major major) {
        return Result.ok(majorService.create(major));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody Major major) {
        majorService.update(id, major);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        majorService.delete(id);
        return Result.ok();
    }
}