package com.jxust.homework.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BatchStudentsRequest(
        @NotEmpty(message = "请至少选择一个行政班") List<Long> classIds
) {
}