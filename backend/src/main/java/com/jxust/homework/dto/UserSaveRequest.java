package com.jxust.homework.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 管理员新增 / 修改用户请求
 */
public record UserSaveRequest(
        String username,
        @NotBlank(message = "姓名不能为空") @Size(max = 50, message = "姓名不能超过 50 个字符") String realName,
        @NotBlank(message = "角色不能为空") String role,
        Integer gender,
        @Size(max = 20, message = "手机号不能超过 20 个字符") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 100, message = "邮箱不能超过 100 个字符") String email,
        Long collegeId,
        Long majorId,
        Long classId,
        @Size(max = 30, message = "职称不能超过 30 个字符") String title
) {
}