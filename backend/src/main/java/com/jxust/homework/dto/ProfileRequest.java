package com.jxust.homework.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @Size(max = 20, message = "手机号不能超过 20 个字符") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 100, message = "邮箱不能超过 100 个字符") String email,
        @Size(max = 255, message = "头像地址过长") String avatar
) {
}