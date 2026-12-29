package com.jxust.homework.common;

import java.util.List;

/**
 * 分页返回体：{ list, total, page, size }
 */
public record PageResult<T>(List<T> list, long total, long page, long size) {
}