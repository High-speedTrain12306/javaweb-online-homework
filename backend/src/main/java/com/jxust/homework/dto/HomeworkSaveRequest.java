package com.jxust.homework.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 教师新建 / 修改作业请求
 */
public record HomeworkSaveRequest(
        Long teachingClassId,
        String title,
        String content,
        BigDecimal totalScore,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime deadline,
        Integer allowLate,
        String attachmentName,
        String attachmentUrl
) {
}