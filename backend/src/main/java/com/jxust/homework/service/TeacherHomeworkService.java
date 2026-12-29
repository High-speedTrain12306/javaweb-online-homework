package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.PageResult;
import com.jxust.homework.dto.GradeRequest;
import com.jxust.homework.dto.HomeworkSaveRequest;
import com.jxust.homework.entity.AdminClass;
import com.jxust.homework.entity.College;
import com.jxust.homework.entity.Course;
import com.jxust.homework.entity.Homework;
import com.jxust.homework.entity.Major;
import com.jxust.homework.entity.Submission;
import com.jxust.homework.entity.SubmissionFile;
import com.jxust.homework.entity.SysUser;
import com.jxust.homework.entity.TeachingClass;
import com.jxust.homework.mapper.AdminClassMapper;
import com.jxust.homework.mapper.CollegeMapper;
import com.jxust.homework.mapper.CourseMapper;
import com.jxust.homework.mapper.HomeworkMapper;
import com.jxust.homework.mapper.MajorMapper;
import com.jxust.homework.mapper.SubmissionFileMapper;
import com.jxust.homework.mapper.SubmissionMapper;
import com.jxust.homework.mapper.SysUserMapper;
import com.jxust.homework.mapper.TeachingClassMapper;
import com.jxust.homework.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 教师端：作业管理、批改中心、作业统计
 */
@Service
@RequiredArgsConstructor
public class TeacherHomeworkService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Set<String> SUB_STATUS_FILTERS = Set.of("UNSUBMITTED", "PENDING", "GRADED", "RETURNED");

    private final HomeworkMapper homeworkMapper;
    private final TeachingClassMapper teachingClassMapper;
    private final SubmissionMapper submissionMapper;
    private final SubmissionFileMapper submissionFileMapper;
    private final SysUserMapper userMapper;
    private final MajorMapper majorMapper;
    private final AdminClassMapper adminClassMapper;
    private final CollegeMapper collegeMapper;
    private final CourseMapper courseMapper;

    // ==================== 作业管理 ====================

    public PageResult<Map<String, Object>> page(Long teachingClassId, Integer status, String keyword,
                                                long page, long size) {
        Long teacherId = UserContext.requireUserId();
        if (teachingClassId != null) {
            requireOwnedClass(teachingClassId, teacherId);
        }
        if (status != null && status != 0 && status != 1) {
            throw BusinessException.badRequest("作业状态不合法（0 草稿 / 1 已发布）");
        }
        IPage<Map<String, Object>> p = homeworkMapper.selectTeacherHomeworkPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50)),
                teacherId, teachingClassId, status, keyword);
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    public Map<String, Object> detail(Long id) {
        requireOwnedHomework(id, UserContext.requireUserId());
        Map<String, Object> data = homeworkMapper.selectTeacherHomeworkDetail(id);
        if (data != null) {
            long total = data.get("totalCount") == null ? 0L : ((Number) data.get("totalCount")).longValue();
            long submitted = data.get("submittedCount") == null ? 0L : ((Number) data.get("submittedCount")).longValue();
            data.put("unsubmittedCount", Math.max(total - submitted, 0));
        }
        return data;
    }

    @Transactional(rollbackFor = Exception.class)
    public Homework create(HomeworkSaveRequest req) {
        Long teacherId = UserContext.requireUserId();
        if (req.teachingClassId() == null) {
            throw BusinessException.badRequest("请选择教学班");
        }
        requireOwnedClass(req.teachingClassId(), teacherId);
        String title = requireText(req.title(), "作业标题不能为空", 100, "作业标题不能超过 100 个字符");
        String content = requireText(req.content(), "作业要求不能为空", 20000, "作业要求内容过长");
        BigDecimal totalScore = validateTotalScore(req.totalScore());
        validateDeadline(req.deadline(), null);
        int allowLate = validateAllowLate(req.allowLate(), 0);
        validateAttachment(req.attachmentName(), req.attachmentUrl());

        Homework hw = new Homework();
        hw.setTeachingClassId(req.teachingClassId());
        hw.setTitle(title);
        hw.setContent(content);
        hw.setTotalScore(totalScore);
        hw.setDeadline(req.deadline());
        hw.setAllowLate(allowLate);
        hw.setStatus(0);
        hw.setAttachmentName(clean(req.attachmentName()));
        hw.setAttachmentUrl(clean(req.attachmentUrl()));
        hw.setCreateBy(teacherId);
        homeworkMapper.insert(hw);
        return hw;
    }

    @Transactional(rollbackFor = Exception.class)
    public Homework update(Long id, HomeworkSaveRequest req) {
        Long teacherId = UserContext.requireUserId();
        Homework existing = requireOwnedHomework(id, teacherId);

        if (existing.getStatus() == null || existing.getStatus() == 0) {
            // 草稿：可修改全部字段
            Long classId = req.teachingClassId() == null ? existing.getTeachingClassId() : req.teachingClassId();
            requireOwnedClass(classId, teacherId);
            String title = requireText(req.title(), "作业标题不能为空", 100, "作业标题不能超过 100 个字符");
            String content = requireText(req.content(), "作业要求不能为空", 20000, "作业要求内容过长");
            BigDecimal totalScore = validateTotalScore(req.totalScore());
            validateDeadline(req.deadline(), null);
            int allowLate = validateAllowLate(req.allowLate(), 0);
            validateAttachment(req.attachmentName(), req.attachmentUrl());

            homeworkMapper.update(null, new LambdaUpdateWrapper<Homework>()
                    .eq(Homework::getId, id)
                    .set(Homework::getTeachingClassId, classId)
                    .set(Homework::getTitle, title)
                    .set(Homework::getContent, content)
                    .set(Homework::getTotalScore, totalScore)
                    .set(Homework::getDeadline, req.deadline())
                    .set(Homework::getAllowLate, allowLate)
                    .set(Homework::getAttachmentName, clean(req.attachmentName()))
                    .set(Homework::getAttachmentUrl, clean(req.attachmentUrl())));
        } else {
            // 已发布：只允许改 说明 / 截止时间 / 允许迟交 / 附件
            if (req.teachingClassId() != null && !req.teachingClassId().equals(existing.getTeachingClassId())) {
                throw BusinessException.badRequest("已发布作业不能更换教学班");
            }
            if (req.title() != null && !req.title().trim().equals(existing.getTitle())) {
                throw BusinessException.badRequest("已发布作业不能修改标题");
            }
            if (req.totalScore() != null && existing.getTotalScore() != null
                    && req.totalScore().compareTo(existing.getTotalScore()) != 0) {
                throw BusinessException.badRequest("已发布作业不能修改总分");
            }
            String content = req.content() == null ? existing.getContent()
                    : requireText(req.content(), "作业要求不能为空", 20000, "作业要求内容过长");
            LocalDateTime deadline = req.deadline() == null ? existing.getDeadline() : req.deadline();
            validateDeadline(deadline, existing.getPublishTime());
            int allowLate = req.allowLate() == null ? existing.getAllowLate() : validateAllowLate(req.allowLate(), 0);
            String attachmentName = clean(req.attachmentName());
            String attachmentUrl = clean(req.attachmentUrl());
            validateAttachment(attachmentName, attachmentUrl);

            homeworkMapper.update(null, new LambdaUpdateWrapper<Homework>()
                    .eq(Homework::getId, id)
                    .set(Homework::getContent, content)
                    .set(Homework::getDeadline, deadline)
                    .set(Homework::getAllowLate, allowLate)
                    .set(Homework::getAttachmentName, attachmentName)
                    .set(Homework::getAttachmentUrl, attachmentUrl));
        }
        return homeworkMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> publish(Long id) {
        Homework hw = requireOwnedHomework(id, UserContext.requireUserId());
        if (hw.getStatus() != null && hw.getStatus() == 1) {
            throw BusinessException.conflict("作业已发布，请勿重复发布");
        }
        LocalDateTime now = LocalDateTime.now();
        if (hw.getDeadline() == null || !hw.getDeadline().isAfter(now)) {
            throw BusinessException.badRequest("截止时间已过，请先修改截止时间后再发布");
        }
        homeworkMapper.update(null, new LambdaUpdateWrapper<Homework>()
                .eq(Homework::getId, id)
                .set(Homework::getStatus, 1)
                .set(Homework::getPublishTime, now));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("status", 1);
        data.put("publishTime", now.format(FMT));
        return data;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Homework hw = requireOwnedHomework(id, UserContext.requireUserId());
        if (hw.getStatus() != null && hw.getStatus() == 1) {
            throw BusinessException.conflict("已发布作业不能删除");
        }
        if (submissionMapper.selectCount(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getHomeworkId, id)) > 0) {
            throw BusinessException.conflict("该作业已有学生提交，无法删除");
        }
        homeworkMapper.deleteById(id);
    }

    // ==================== 批改中心 ====================

    /**
     * 某次作业的提交列表（含未交学生），支持按状态 / 迟交 / 关键词筛选
     */
    public PageResult<Map<String, Object>> submissions(Long homeworkId, String status, Integer late,
                                                       String keyword, long page, long size) {
        Homework hw = requireOwnedHomework(homeworkId, UserContext.requireUserId());

        String statusFilter = null;
        if (StringUtils.hasText(status)) {
            statusFilter = status.trim().toUpperCase(Locale.ROOT);
            if (!SUB_STATUS_FILTERS.contains(statusFilter)) {
                throw BusinessException.badRequest("状态筛选参数不合法（UNSUBMITTED/PENDING/GRADED/RETURNED）");
            }
        }
        if (late != null && late != 0 && late != 1) {
            throw BusinessException.badRequest("迟交筛选参数不合法（0 正常 / 1 迟交）");
        }
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        List<Map<String, Object>> students = teachingClassMapper.selectClassStudents(hw.getTeachingClassId());
        Map<Long, Map<String, Object>> subByStudent = new HashMap<>();
        for (Map<String, Object> sub : submissionMapper.selectByHomework(homeworkId)) {
            subByStudent.put(((Number) sub.get("studentId")).longValue(), sub);
        }

        List<Map<String, Object>> all = new ArrayList<>();
        for (Map<String, Object> stu : students) {
            Long studentId = ((Number) stu.get("studentId")).longValue();
            Map<String, Object> sub = subByStudent.get(studentId);
            Integer subStatus = sub == null || sub.get("status") == null ? null : ((Number) sub.get("status")).intValue();
            Integer isLate = sub == null || sub.get("isLate") == null ? null : ((Number) sub.get("isLate")).intValue();
            String code = TeacherService.submissionStatusCode(subStatus);

            if (statusFilter != null && !statusFilter.equals(code)) {
                continue;
            }
            if (late != null) {
                if (sub == null || isLate == null || !late.equals(isLate)) {
                    continue;
                }
            }
            if (kw != null) {
                String no = String.valueOf(stu.getOrDefault("studentNo", "")).toLowerCase(Locale.ROOT);
                String name = String.valueOf(stu.getOrDefault("realName", "")).toLowerCase(Locale.ROOT);
                if (!no.contains(kw) && !name.contains(kw)) {
                    continue;
                }
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("submissionId", sub == null ? null : sub.get("submissionId"));
            row.put("homeworkId", homeworkId);
            row.put("studentId", studentId);
            row.put("studentNo", stu.get("studentNo"));
            row.put("realName", stu.get("realName"));
            row.put("majorName", stu.get("majorName"));
            row.put("className", stu.get("className"));
            row.put("status", subStatus);
            row.put("statusCode", code);
            row.put("submitTime", sub == null ? null : sub.get("submitTime"));
            row.put("isLate", isLate);
            row.put("score", sub == null ? null : sub.get("score"));
            row.put("comment", sub == null ? null : sub.get("comment"));
            row.put("gradedTime", sub == null ? null : sub.get("gradedTime"));
            all.add(row);
        }

        long p = Math.max(page, 1);
        long s = Math.min(Math.max(size, 1), 50);
        int from = (int) Math.min((p - 1) * s, all.size());
        int to = (int) Math.min(from + s, all.size());
        return new PageResult<>(new ArrayList<>(all.subList(from, to)), all.size(), p, s);
    }

    /**
     * 提交详情（作答、附件、作业与学生信息）
     */
    public Map<String, Object> submissionDetail(Long submissionId) {
        Long teacherId = UserContext.requireUserId();
        Submission sub = submissionMapper.selectById(submissionId);
        if (sub == null) {
            throw BusinessException.notFound("提交记录不存在");
        }
        Homework hw = homeworkMapper.selectById(sub.getHomeworkId());
        if (hw == null) {
            throw BusinessException.notFound("关联作业不存在");
        }
        TeachingClass tc = teachingClassMapper.selectById(hw.getTeachingClassId());
        if (tc == null || !teacherId.equals(tc.getTeacherId())) {
            throw BusinessException.forbidden("无权查看该提交");
        }

        SysUser stu = userMapper.selectById(sub.getStudentId());
        Map<String, Object> student = new LinkedHashMap<>();
        if (stu != null) {
            student.put("id", stu.getId());
            student.put("studentNo", stu.getUsername());
            student.put("realName", stu.getRealName());
            student.put("gender", stu.getGender());
            student.put("className", nameOfClass(stu.getClassId()));
            student.put("majorName", nameOfMajor(stu.getMajorId()));
            student.put("collegeName", nameOfCollege(stu.getCollegeId()));
        }

        Course course = courseMapper.selectById(tc.getCourseId());
        Map<String, Object> homework = new LinkedHashMap<>();
        homework.put("id", hw.getId());
        homework.put("title", hw.getTitle());
        homework.put("content", hw.getContent());
        homework.put("totalScore", hw.getTotalScore());
        homework.put("deadline", hw.getDeadline() == null ? null : hw.getDeadline().format(FMT));
        homework.put("allowLate", hw.getAllowLate());
        homework.put("teachingClassId", tc.getId());
        homework.put("teachingClassName", tc.getTeachingClassName());
        homework.put("semester", tc.getSemester());
        homework.put("courseName", course == null ? null : course.getCourseName());

        List<SubmissionFile> files = submissionFileMapper.selectList(new LambdaQueryWrapper<SubmissionFile>()
                .eq(SubmissionFile::getSubmissionId, submissionId)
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

        String code = TeacherService.submissionStatusCode(sub.getStatus());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", sub.getId());
        data.put("homeworkId", sub.getHomeworkId());
        data.put("content", sub.getContent());
        data.put("status", sub.getStatus());
        data.put("statusCode", code);
        data.put("submitTime", sub.getSubmitTime() == null ? null : sub.getSubmitTime().format(FMT));
        data.put("isLate", sub.getIsLate());
        data.put("score", sub.getScore());
        data.put("comment", sub.getComment());
        data.put("gradedTime", sub.getGradedTime() == null ? null : sub.getGradedTime().format(FMT));
        data.put("student", student);
        data.put("homework", homework);
        data.put("files", fileList);
        return data;
    }

    /**
     * 批改（GRADE）或退回（RETURN）
     */
    @Transactional(rollbackFor = Exception.class)
    public Submission grade(Long submissionId, GradeRequest req) {
        Long teacherId = UserContext.requireUserId();
        Submission sub = submissionMapper.selectById(submissionId);
        if (sub == null) {
            throw BusinessException.notFound("提交记录不存在");
        }
        Homework hw = homeworkMapper.selectById(sub.getHomeworkId());
        if (hw == null) {
            throw BusinessException.notFound("关联作业不存在");
        }
        TeachingClass tc = teachingClassMapper.selectById(hw.getTeachingClassId());
        if (tc == null || !teacherId.equals(tc.getTeacherId())) {
            throw BusinessException.forbidden("无权批改该提交");
        }

        String action = req == null || req.action() == null ? "" : req.action().trim().toUpperCase(Locale.ROOT);
        String comment = req == null || req.comment() == null ? null : req.comment().trim();
        if (comment != null && comment.length() > 500) {
            throw BusinessException.badRequest("评语不能超过 500 个字符");
        }
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<Submission> uw = new LambdaUpdateWrapper<Submission>()
                .eq(Submission::getId, submissionId)
                .set(Submission::getGradedBy, teacherId)
                .set(Submission::getGradedTime, now);

        switch (action) {
            case "GRADE" -> {
                BigDecimal score = req.score();
                if (score == null) {
                    throw BusinessException.badRequest("请填写得分");
                }
                if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(hw.getTotalScore()) > 0) {
                    throw BusinessException.badRequest("得分必须在 0 ~ " + hw.getTotalScore() + " 之间");
                }
                if (score.stripTrailingZeros().scale() > 1) {
                    throw BusinessException.badRequest("得分最多保留一位小数");
                }
                uw.set(Submission::getStatus, 2)
                        .set(Submission::getScore, score)
                        .set(Submission::getComment, StringUtils.hasText(comment) ? comment : null);
            }
            case "RETURN" -> {
                if (!StringUtils.hasText(comment)) {
                    throw BusinessException.badRequest("退回时必须填写退回原因");
                }
                uw.set(Submission::getStatus, 3)
                        .set(Submission::getScore, null)
                        .set(Submission::getComment, comment);
            }
            default -> throw BusinessException.badRequest("批改动作不合法，只支持 GRADE 或 RETURN");
        }
        submissionMapper.update(null, uw);
        return submissionMapper.selectById(submissionId);
    }

    // ==================== 作业统计 ====================

    public Map<String, Object> statistics(Long homeworkId) {
        Homework hw = requireOwnedHomework(homeworkId, UserContext.requireUserId());
        TeachingClass tc = teachingClassMapper.selectById(hw.getTeachingClassId());
        Course course = tc == null ? null : courseMapper.selectById(tc.getCourseId());

        List<Map<String, Object>> students = teachingClassMapper.selectClassStudents(hw.getTeachingClassId());
        List<Map<String, Object>> subs = submissionMapper.selectByHomework(homeworkId);

        int totalCount = students.size();
        int submittedCount = subs.size();
        int lateCount = 0, gradedCount = 0, pendingCount = 0, returnedCount = 0;
        List<BigDecimal> gradedScores = new ArrayList<>();
        Set<Long> submittedStudentIds = new HashSet<>();
        List<Map<String, Object>> lateStudents = new ArrayList<>();

        for (Map<String, Object> sub : subs) {
            Long studentId = ((Number) sub.get("studentId")).longValue();
            submittedStudentIds.add(studentId);
            int st = sub.get("status") == null ? 0 : ((Number) sub.get("status")).intValue();
            switch (st) {
                case 1 -> pendingCount++;
                case 2 -> gradedCount++;
                case 3 -> returnedCount++;
                default -> { }
            }
            int isLate = sub.get("isLate") == null ? 0 : ((Number) sub.get("isLate")).intValue();
            if (isLate == 1) {
                lateCount++;
                Map<String, Object> lateRow = new LinkedHashMap<>();
                lateRow.put("submissionId", sub.get("submissionId"));
                lateRow.put("studentId", studentId);
                lateRow.put("studentNo", sub.get("studentNo"));
                lateRow.put("realName", sub.get("realName"));
                lateRow.put("className", sub.get("className"));
                lateRow.put("submitTime", sub.get("submitTime"));
                lateRow.put("status", st);
                lateRow.put("statusCode", TeacherService.submissionStatusCode(st));
                lateStudents.add(lateRow);
            }
            if (st == 2 && sub.get("score") != null) {
                gradedScores.add(new BigDecimal(sub.get("score").toString()));
            }
        }

        // 分数段按得分率折算：90~100 / 80~89 / 70~79 / 60~69 / 60 以下
        long[] rangeCounts = new long[5];
        double full = hw.getTotalScore() == null ? 100.0 : hw.getTotalScore().doubleValue();
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal max = null, min = null;
        for (BigDecimal sc : gradedScores) {
            sum = sum.add(sc);
            max = max == null || sc.compareTo(max) > 0 ? sc : max;
            min = min == null || sc.compareTo(min) < 0 ? sc : min;
            double pct = full <= 0 ? 0 : sc.doubleValue() * 100.0 / full;
            int idx;
            if (pct >= 90) {
                idx = 0;
            } else if (pct >= 80) {
                idx = 1;
            } else if (pct >= 70) {
                idx = 2;
            } else if (pct >= 60) {
                idx = 3;
            } else {
                idx = 4;
            }
            rangeCounts[idx]++;
        }
        String[] labels = {"90-100", "80-89", "70-79", "60-69", "60以下"};
        List<Map<String, Object>> scoreRanges = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("label", labels[i]);
            rm.put("count", rangeCounts[i]);
            scoreRanges.add(rm);
        }

        List<Map<String, Object>> unsubmittedStudents = new ArrayList<>();
        for (Map<String, Object> stu : students) {
            Long studentId = ((Number) stu.get("studentId")).longValue();
            if (!submittedStudentIds.contains(studentId)) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("studentId", studentId);
                row.put("studentNo", stu.get("studentNo"));
                row.put("realName", stu.get("realName"));
                row.put("className", stu.get("className"));
                unsubmittedStudents.add(row);
            }
        }
        lateStudents.sort(Comparator.comparing(m -> String.valueOf(m.get("submitTime"))));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("homeworkId", hw.getId());
        data.put("title", hw.getTitle());
        data.put("courseName", course == null ? null : course.getCourseName());
        data.put("teachingClassName", tc == null ? null : tc.getTeachingClassName());
        data.put("totalScore", hw.getTotalScore());
        data.put("deadline", hw.getDeadline() == null ? null : hw.getDeadline().format(FMT));
        data.put("totalCount", totalCount);
        data.put("submittedCount", submittedCount);
        data.put("unsubmittedCount", Math.max(totalCount - submittedCount, 0));
        data.put("lateCount", lateCount);
        data.put("gradedCount", gradedCount);
        data.put("pendingCount", pendingCount);
        data.put("returnedCount", returnedCount);
        double submitRate = totalCount == 0 ? 0.0 : Math.round(submittedCount * 1000.0 / totalCount) / 10.0;
        data.put("submitRate", submitRate);
        int gradedSize = gradedScores.size();
        data.put("avgScore", gradedSize == 0 ? null : sum.divide(BigDecimal.valueOf(gradedSize), 1, RoundingMode.HALF_UP));
        data.put("maxScore", max);
        data.put("minScore", min);
        data.put("scoreRanges", scoreRanges);
        data.put("unsubmittedStudents", unsubmittedStudents);
        data.put("lateStudents", lateStudents);
        return data;
    }

    // ==================== 内部工具方法 ====================

    private TeachingClass requireOwnedClass(Long classId, Long teacherId) {
        TeachingClass tc = teachingClassMapper.selectById(classId);
        if (tc == null) {
            throw BusinessException.notFound("教学班不存在");
        }
        if (!teacherId.equals(tc.getTeacherId())) {
            throw BusinessException.forbidden("无权访问该教学班");
        }
        return tc;
    }

    private Homework requireOwnedHomework(Long homeworkId, Long teacherId) {
        Homework hw = homeworkMapper.selectById(homeworkId);
        if (hw == null) {
            throw BusinessException.notFound("作业不存在");
        }
        TeachingClass tc = teachingClassMapper.selectById(hw.getTeachingClassId());
        if (tc == null || !teacherId.equals(tc.getTeacherId())) {
            throw BusinessException.forbidden("无权操作该作业");
        }
        return hw;
    }

    private String requireText(String value, String emptyMsg, int maxLen, String tooLongMsg) {
        if (!StringUtils.hasText(value)) {
            throw BusinessException.badRequest(emptyMsg);
        }
        String v = value.trim();
        if (v.length() > maxLen) {
            throw BusinessException.badRequest(tooLongMsg);
        }
        return v;
    }

    private BigDecimal validateTotalScore(BigDecimal totalScore) {
        if (totalScore == null) {
            throw BusinessException.badRequest("总分不能为空");
        }
        if (totalScore.compareTo(BigDecimal.ZERO) <= 0 || totalScore.compareTo(new BigDecimal("200")) > 0) {
            throw BusinessException.badRequest("作业总分必须大于 0 且不超过 200");
        }
        if (totalScore.stripTrailingZeros().scale() > 1) {
            throw BusinessException.badRequest("总分最多保留一位小数");
        }
        return totalScore;
    }

    private void validateDeadline(LocalDateTime deadline, LocalDateTime publishTime) {
        if (deadline == null) {
            throw BusinessException.badRequest("截止时间不能为空");
        }
        if (!deadline.isAfter(LocalDateTime.now())) {
            throw BusinessException.badRequest("截止时间必须晚于当前时间");
        }
        if (publishTime != null && !deadline.isAfter(publishTime)) {
            throw BusinessException.badRequest("截止时间必须晚于发布时间");
        }
    }

    private int validateAllowLate(Integer allowLate, int defaultValue) {
        if (allowLate == null) {
            return defaultValue;
        }
        if (allowLate != 0 && allowLate != 1) {
            throw BusinessException.badRequest("是否允许迟交只能为 0（不允许）或 1（允许）");
        }
        return allowLate;
    }

    private void validateAttachment(String name, String url) {
        if (name != null && name.length() > 255) {
            throw BusinessException.badRequest("附件名称不能超过 255 个字符");
        }
        if (url != null && url.length() > 255) {
            throw BusinessException.badRequest("附件地址不能超过 255 个字符");
        }
        if (StringUtils.hasText(url) && !url.startsWith("/uploads/")) {
            throw BusinessException.badRequest("附件地址不合法，请先通过上传接口获取");
        }
    }

    private String clean(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String nameOfClass(Long id) {
        if (id == null) {
            return null;
        }
        AdminClass ac = adminClassMapper.selectById(id);
        return ac == null ? null : ac.getClassName();
    }

    private String nameOfMajor(Long id) {
        if (id == null) {
            return null;
        }
        Major m = majorMapper.selectById(id);
        return m == null ? null : m.getMajorName();
    }

    private String nameOfCollege(Long id) {
        if (id == null) {
            return null;
        }
        College c = collegeMapper.selectById(id);
        return c == null ? null : c.getCollegeName();
    }
}