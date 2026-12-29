package com.jxust.homework.dto;

import java.util.List;

/**
 * 学生提交作业请求：文字作答 + 已上传的附件列表
 */
public record SubmissionSaveRequest(
        String content,
        List<FileItem> files
) {
    public record FileItem(
            String fileName,
            String fileUrl,
            Long fileSize,
            String fileType
    ) {
    }
}