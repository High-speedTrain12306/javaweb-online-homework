package com.jxust.homework.service;

import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 附件存储：白名单校验 + 按日期分目录 + UUID 重命名
 */
@Slf4j
@Service
public class FileStorageService {

    /** 允许的扩展名（R12） */
    private static final Set<String> ALLOWED_EXT = Set.of(
            "zip", "rar", "7z", "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "java", "py", "c", "cpp", "jpg", "jpeg", "png"
    );
    private static final long MAX_SIZE = 20L * 1024 * 1024;

    private final Path uploadRoot;

    public FileStorageService(@Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public Map<String, Object> store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw BusinessException.badRequest("单个文件不能超过 20MB");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        original = StringUtils.cleanPath(original.replace("\\", "/"));
        int slash = original.lastIndexOf('/');
        if (slash >= 0) {
            original = original.substring(slash + 1);
        }
        original = original.trim();
        if (original.isEmpty() || original.contains("..")) {
            throw BusinessException.badRequest("文件名不合法");
        }
        if (original.length() > 200) {
            throw BusinessException.badRequest("文件名过长（最多 200 个字符）");
        }
        int dot = original.lastIndexOf('.');
        String ext = dot < 0 ? "" : original.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXT.contains(ext)) {
            throw BusinessException.badRequest("不支持的文件类型：" + (ext.isEmpty() ? "无扩展名" : ext)
                    + "，允许 zip/rar/7z/pdf/doc/docx/xls/xlsx/ppt/pptx/txt/java/py/c/cpp/jpg/jpeg/png");
        }

        String dateDir = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = uploadRoot.resolve(dateDir);
        Path target = dir.resolve(storedName).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw BusinessException.badRequest("非法的文件路径");
        }
        try {
            Files.createDirectories(dir);
            file.transferTo(target.toFile());
        } catch (IOException e) {
            log.error("保存上传文件失败：{}", target, e);
            throw new BusinessException(Result.ERROR, "文件保存失败，请稍后再试");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fileName", original);
        data.put("fileUrl", "/uploads/" + dateDir + "/" + storedName);
        data.put("fileSize", file.getSize());
        data.put("fileType", ext);
        return data;
    }
}