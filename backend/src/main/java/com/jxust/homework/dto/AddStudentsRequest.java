package com.jxust.homework.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record AddStudentsRequest(
        @NotEmpty(message = "请至少选择一名学生") List<Long> studentIds
) {
}