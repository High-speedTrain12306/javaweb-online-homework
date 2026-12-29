package com.jxust.homework.controller;

import com.jxust.homework.common.PageResult;
import com.jxust.homework.common.Result;
import com.jxust.homework.dto.StatusRequest;
import com.jxust.homework.dto.UserSaveRequest;
import com.jxust.homework.entity.SysUser;
import com.jxust.homework.service.SysUserService;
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

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final SysUserService userService;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(required = false) String role,
                                                        @RequestParam(required = false) Long collegeId,
                                                        @RequestParam(required = false) Long majorId,
                                                        @RequestParam(required = false) Long classId,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size) {
        return Result.ok(userService.page(role, collegeId, majorId, classId, status, keyword, page, size));
    }

    @GetMapping("/options")
    public Result<List<Map<String, Object>>> options(@RequestParam String role,
                                                     @RequestParam(required = false) Long collegeId) {
        return Result.ok(userService.options(role, collegeId));
    }

    @GetMapping("/{id}")
    public Result<SysUser> detail(@PathVariable Long id) {
        return Result.ok(userService.detail(id));
    }

    @PostMapping
    public Result<SysUser> create(@Valid @RequestBody UserSaveRequest req) {
        return Result.ok(userService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UserSaveRequest req) {
        userService.update(id, req);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        userService.updateStatus(id, req.status());
        return Result.ok();
    }

    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        userService.resetPassword(id);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }
}