package com.jxust.homework.dto;

import java.math.BigDecimal;

/**
 * 教师批改 / 退回请求
 * action = GRADE：{score, comment}；action = RETURN：{comment}
 */
public record GradeRequest(
        String action,
        BigDecimal score,
        String comment
) {
}