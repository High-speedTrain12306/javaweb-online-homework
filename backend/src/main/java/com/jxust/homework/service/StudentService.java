package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.PageResult;
import com.jxust.homework.dto.SubmissionSaveRequest;
import com.jxust.homework.entity.Homework;
import com.jxust.homework.entity.Submission;
import com.jxust.homework.entity.SubmissionFile;
import com.jxust.homework.entity.TeachingClass;
import com.jxust.homework.entity.TeachingClassStudent;
import com.jxust.homework.mapper.HomeworkMapper;
import com.jxust.homework.mapper.SubmissionFileMapper;
import com.jxust.homework.mapper.SubmissionMapper;
import com.jxust.homework.mapper.TeachingClassMapper;
import com.jxust.homework.mapper.TeachingClassStudentMapper;
import com.jxust.homework.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 学生端：工作台、我的课程、我的作业、提交、成绩
 */
@Service
@RequiredArgsConstructor
public class StudentService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Set<String> MY_STATUS_FILTERS = Set.of("TODO", "SUBMITTED", "GRADED", "RETURNED", "OVERDUE");
    private static final int MAX_FILES = 10;

    private final HomeworkMapper homeworkMapper;
    private final SubmissionMapper submissionMapper;
    private final SubmissionFileMapper submissionFileMapper;
    private final TeachingClassMapper teachingClassMapper;
    private final TeachingClassStudentMapper tcsMapper;

    // ==================== 工作台 ====================

    public Map<String, Object> dashboard() {
        Long studentId = UserContext.requireUserId();
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> rows = homeworkMapper.selectStudentHomeworkList(studentId);

        int todoCount = 0;
        int upcomingCount = 0;
        int feedbackCount = 0;
        List<Map<String, Object>> todoHomeworks = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            fillState(row, now);
            String myStatus = String.valueOf(row.get("myStatus"));
            boolean canSubmit = Boolean.TRUE.equals(row.get("canSubmit"));
            LocalDateTime deadline = parse(row.get("deadline"));
            Integer subStatus = toInt(row.get("submissionStatus"));

            if (canSubmit && ("TODO".equals(myStatus) || "RETURNED".equals(myStatus))) {
                todoCount++;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", row.get("id"));
                item.put("homeworkId", row.get("id"));
                item.put("title", row.get("title"));
                item.put("courseName", row.get("courseName"));
                item.put("teachingClassName", row.get("teachingClassName"));
                item.put("deadline", row.get("deadline"));
                item.put("remainHours", row.get("remainHours"));
                item.put("myStatus", myStatus);
                todoHomeworks.add(item);
            }
            if (canSubmit && deadline != null && deadline.isAfter(now) && !deadline.isAfter(now.plusHours(48))) {
                upcomingCount++;
            }
            if (subStatus != null && subStatus == 2) {
                feedbackCount++;
            }
        }
        todoHomeworks.sort(Comparator.comparing(m -> String.valueOf(m.get("deadline"))));
        if (todoHomeworks.size() > 5) {
            todoHomeworks = new ArrayList<>(todoHomeworks.subList(0, 5));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("todoCount", todoCount);
        data.put("upcomingCount", upcomingCount);
        data.put("feedbackCount", feedbackCount);
        data.put("todoHomeworks", todoHomeworks);
        data.put("recentGrades", submissionMapper.selectRecentGrades(studentId, 5));
        return data;
    }

    // ==================== 我的课程 ====================

    public PageResult<Map<String, Object>> classes(long page, long size) {
        Long studentId = UserContext.requireUserId();
        IPage<Map<String, Object>> p = teachingClassMapper.selectStudentClassPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)), studentId);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    public Map<String, Object> classDetail(Long classId) {
        Long studentId = UserContext.requireUserId();
        requireMember(classId, studentId);
        return teachingClassMapper.selectStudentClassDetail(classId, studentId);
    }

    // ==================== 我的作业 ====================

    public PageResult<Map<String, Object>> homeworks(Long teachingClassId, String status, long page, long size) {
        Long studentId = UserContext.requireUserId();
        if (teachingClassId != null) {
            requireMember(teachingClassId, studentId);
        }
        String filter = null;
        if (StringUtils.hasText(status)) {
            filter = status.trim().toUpperCase(Locale.ROOT);
            if (!MY_STATUS_FILTERS.contains(filter)) {
                throw BusinessException.badRequest("状态筛选参数不合法（TODO/SUBMITTED/GRADED/RETURNED/OVERDUE）");
            }
        }
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> all = new ArrayList<>();
        for (Map<String, Object> row : homeworkMapper.selectStudentHomeworkList(studentId)) {
            if (teachingClassId != null && !teachingClassId.equals(toLong(row.get("teachingClassId")))) {
                continue;
            }
            row.remove("homeworkState");
            fillState(row, now);
            if (filter != null && !filter.equals(row.get("myStatus"))) {
                continue;
            }
            all.add(row);
        }
        long p = Math.max(page, 1);
        long s = Math.min(Math.max(size, 1), 50);
        int from = (int) Math.min((p - 1) * s, all.size());
        int to = (int) Math.min(from + s, all.size());
        return new PageResult<>(new ArrayList<>(all.subList(from, to)), all.size(), p, s);
    }

    public Map<String, Object> homeworkDetail(Long homeworkId) {
        Long studentId = UserContext.requireUserId();
        Homework hw = homeworkMapper.selectById(homeworkId);
        if (hw == null) {
            throw BusinessException.notFound("作业不存在");
        }
        if (hw.getStatus() == null || hw.getStatus() != 1) {
            throw BusinessException.notFound("作业不存在或未发布");
        }
        requireMember(hw.getTeachingClassId(), studentId);

        Map<String, Object> row = homeworkMapper.selectStudentHomeworkDetail(homeworkId, studentId);
        if (row == null) {
            throw BusinessException.notFound("作业不存在或未发布");
        }
        row.remove("homeworkState");
        fillState(row, LocalDateTime.now());

        Submission sub = submissionMapper.selectOne(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getHomeworkId, homeworkId)
                .eq(Submission::getStudentId, studentId));
        row.put("submission", sub == null ? null : buildSubmissionMap(sub));
        return row;
    }

    // ==================== 提交 / 重新提交 ====================

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submit(Long homeworkId, SubmissionSaveRequest req) {
        Long studentId = UserContext.requireUserId();
        Homework hw = homeworkMapper.selectById(homeworkId);
        if (hw == null) {
            throw BusinessException.notFound("作业不存在");
        }
        if (hw.getStatus() == null || hw.getStatus() != 1) {
            throw BusinessException.notFound("作业不存在或未发布");
        }
        requireMember(hw.getTeachingClassId(), studentId);

        LocalDateTime now = LocalDateTime.now();
        Submission existing = submissionMapper.selectOne(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getHomeworkId, homeworkId)
                .eq(Submission::getStudentId, studentId));
        if (existing != null && existing.getStatus() != null && existing.getStatus() == 2) {
            throw BusinessException.conflict("作业已批改，不能重新提交");
        }
        boolean late = hw.getDeadline() != null && now.isAfter(hw.getDeadline());
        boolean allowLate = hw.getAllowLate() != null && hw.getAllowLate() == 1;
        if (late && !allowLate) {
            throw BusinessException.conflict("作业已截止且不允许迟交，无法提交");
        }

        String content = req == null || req.content() == null ? "" : req.content().trim();
        List<SubmissionSaveRequest.FileItem> files = req == null || req.files() == null ? List.of() : req.files();
        if (content.isEmpty() && files.isEmpty()) {
            throw BusinessException.badRequest("请填写文字作答或上传附件");
        }
        if (content.length() > 20000) {
            throw BusinessException.badRequest("作答内容过长（最多 20000 字）");
        }
        if (files.size() > MAX_FILES) {
            throw BusinessException.badRequest("附件数量不能超过 " + MAX_FILES + " 个");
        }
        for (SubmissionSaveRequest.FileItem f : files) {
            validateFileItem(f);
        }

        Long submissionId;
        if (existing == null) {
            Submission sub = new Submission();
            sub.setHomeworkId(homeworkId);
            sub.setStudentId(studentId);
            sub.setContent(content);
            sub.setStatus(1);
            sub.setSubmitTime(now);
            sub.setIsLate(late ? 1 : 0);
            submissionMapper.insert(sub);
            submissionId = sub.getId();
        } else {
            submissionId = existing.getId();
            submissionMapper.update(null, new LambdaUpdateWrapper<Submission>()
                    .eq(Submission::getId, submissionId)
                    .set(Submission::getContent, content)
                    .set(Submission::getSubmitTime, now)
                    .set(Submission::getIsLate, late ? 1 : 0)
                    .set(Submission::getStatus, 1)
                    .set(Submission::getScore, null)
                    .set(Submission::getComment, null)
                    .set(Submission::getGradedBy, null)
                    .set(Submission::getGradedTime, null));
            submissionFileMapper.delete(new LambdaQueryWrapper<SubmissionFile>()
                    .eq(SubmissionFile::getSubmissionId, submissionId));
        }

        for (SubmissionSaveRequest.FileItem f : files) {
            SubmissionFile sf = new SubmissionFile();
            sf.setSubmissionId(submissionId);
            sf.setFileName(f.fileName().trim());
            sf.setFileUrl(f.fileUrl().trim());
            sf.setFileSize(f.fileSize() == null || f.fileSize() < 0 ? 0L : f.fileSize());
            sf.setFileType(StringUtils.hasText(f.fileType()) ? f.fileType().trim() : null);
            submissionFileMapper.insert(sf);
        }
        return buildSubmissionMap(submissionMapper.selectById(submissionId));
    }

    // ==================== 我的成绩 ====================

    public PageResult<Map<String, Object>> scores(Long teachingClassId, long page, long size) {
        Long studentId = UserContext.requireUserId();
        if (teachingClassId != null) {
            requireMember(teachingClassId, studentId);
        }
        IPage<Map<String, Object>> p = submissionMapper.selectStudentScoresPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)), studentId, teachingClassId);
        for (Map<String, Object> row : p.getRecords()) {
            Integer st = toInt(row.get("status"));
            if (st != null && st == 2) {
                row.put("statusCode", "GRADED");
                row.put("statusText", "已批改");
            } else if (st != null && st == 3) {
                row.put("statusCode", "RETURNED");
                row.put("statusText", "已退回");
            }
        }
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    // ==================== 内部工具方法 ====================

    private TeachingClass requireMember(Long classId, Long studentId) {
        TeachingClass tc = teachingClassMapper.selectById(classId);
        if (tc == null) {
            throw BusinessException.notFound("教学班不存在");
        }
        Long cnt = tcsMapper.selectCount(new LambdaQueryWrapper<TeachingClassStudent>()
                .eq(TeachingClassStudent::getTeachingClassId, classId)
                .eq(TeachingClassStudent::getStudentId, studentId));
        if (cnt == null || cnt == 0) {
            throw BusinessException.forbidden("您未选修该课程，无权访问");
        }
        return tc;
    }

    private void fillState(Map<String, Object> row, LocalDateTime now) {
        LocalDateTime deadline = parse(row.get("deadline"));
        int allowLate = row.get("allowLate") == null ? 0 : ((Number) row.get("allowLate")).intValue();
        Integer subStatus = toInt(row.get("submissionStatus"));
        boolean overdue = deadline == null || now.isAfter(deadline);

        String myStatus;
        if (subStatus == null) {
            myStatus = (!overdue || allowLate == 1) ? "TODO" : "OVERDUE";
        } else if (subStatus == 1) {
            myStatus = "SUBMITTED";
        } else if (subStatus == 2) {
            myStatus = "GRADED";
        } else {
            myStatus = "RETURNED";
        }
        boolean canSubmit = (subStatus == null || subStatus == 1 || subStatus == 3) && (!overdue || allowLate == 1);

        row.put("homeworkStatus", overdue ? "OVERDUE" : "PUBLISHED");
        row.put("myStatus", myStatus);
        row.put("canSubmit", canSubmit);
        row.put("remainHours", remainHours(deadline, now));
    }

    private Map<String, Object> buildSubmissionMap(Submission sub) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", sub.getId());
        data.put("homeworkId", sub.getHomeworkId());
        data.put("studentId", sub.getStudentId());
        data.put("content", sub.getContent());
        data.put("status", sub.getStatus());
        data.put("statusCode", TeacherService.submissionStatusCode(sub.getStatus()));
        data.put("submitTime", sub.getSubmitTime() == null ? null : sub.getSubmitTime().format(FMT));
        data.put("isLate", sub.getIsLate());
        data.put("score", sub.getScore());
        data.put("comment", sub.getComment());
        data.put("gradedTime", sub.getGradedTime() == null ? null : sub.getGradedTime().format(FMT));

        List<SubmissionFile> files = submissionFileMapper.selectList(new LambdaQueryWrapper<SubmissionFile>()
                .eq(SubmissionFile::getSubmissionId, sub.getId())
                .orderByAsc(SubmissionFile::getId));
        List<Map<String, Object>> fileList = new ArrayList<>();
        for (SubmissionFile f : files) {
            Map<String, Object> fm = new LinkedHashMap<>();
            fm.put("id", f.getId());
            fm.put("fileName", f.getFileName());
            fm.put("fileUrl", f.getFileUrl());
            fm.put("fileSize", f.getFileSize());
            fm.put("fileType", f.getFileType());
            fileList.add(fm);
        }
        data.put("files", fileList);
        return data;
    }

    private void validateFileItem(SubmissionSaveRequest.FileItem f) {
        if (f == null || !StringUtils.hasText(f.fileName()) || !StringUtils.hasText(f.fileUrl())) {
            throw BusinessException.badRequest("附件信息不完整，请重新上传");
        }
        if (f.fileName().trim().length() > 255 || f.fileUrl().trim().length() > 255) {
            throw BusinessException.badRequest("附件名称或地址过长");
        }
        if (!f.fileUrl().trim().startsWith("/uploads/")) {
            throw BusinessException.badRequest("附件地址不合法，请先通过上传接口获取");
        }
        if (f.fileType() != null && f.fileType().trim().length() > 50) {
            throw BusinessException.badRequest("附件类型过长");
        }
    }

    private static LocalDateTime parse(Object value) {
        if (value == null) {
            return null;
        }
        String s = value.toString().trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(s, FMT);
        } catch (Exception e) {
            return null;
        }
    }

    private static Double remainHours(LocalDateTime deadline, LocalDateTime now) {
        if (deadline == null) {
            return null;
        }
        long minutes = Duration.between(now, deadline).toMinutes();
        return BigDecimal.valueOf(minutes / 60.0).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private static Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private static Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (Exception e) {
            return null;
        }
    }
}