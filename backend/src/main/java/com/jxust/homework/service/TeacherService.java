package com.jxust.homework.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.PageResult;
import com.jxust.homework.entity.Homework;
import com.jxust.homework.entity.Submission;
import com.jxust.homework.entity.TeachingClass;
import com.jxust.homework.mapper.HomeworkMapper;
import com.jxust.homework.mapper.SubmissionMapper;
import com.jxust.homework.mapper.TeachingClassMapper;
import com.jxust.homework.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 教师端：工作台、我的教学班、学生名单、成绩汇总
 */
@Service
@RequiredArgsConstructor
public class TeacherService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TeachingClassMapper teachingClassMapper;
    private final HomeworkMapper homeworkMapper;
    private final SubmissionMapper submissionMapper;
    private final TeachingClassService teachingClassService;

    /**
     * 教师工作台
     */
    public Map<String, Object> dashboard() {
        Long teacherId = UserContext.requireUserId();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("classCount", teachingClassMapper.selectCount(
                new LambdaQueryWrapper<TeachingClass>().eq(TeachingClass::getTeacherId, teacherId)));
        Long studentCount = teachingClassMapper.countTeacherStudents(teacherId);
        data.put("studentCount", studentCount == null ? 0L : studentCount);
        Long pending = submissionMapper.countPendingByTeacher(teacherId);
        data.put("pendingGradeCount", pending == null ? 0L : pending);
        data.put("upcomingHomeworks", homeworkMapper.selectUpcomingByTeacher(teacherId, LocalDateTime.now(), 5));
        return data;
    }

    /**
     * 我的教学班（分页）
     */
    public PageResult<Map<String, Object>> classes(String semester, String keyword, long page, long size) {
        Long teacherId = UserContext.requireUserId();
        return teachingClassService.page(semester, null, teacherId, keyword, page, size);
    }

    public Map<String, Object> classDetail(Long classId) {
        requireOwnedClass(classId, UserContext.requireUserId());
        return teachingClassMapper.selectDetailById(classId);
    }

    public PageResult<Map<String, Object>> classStudents(Long classId, String keyword, long page, long size) {
        requireOwnedClass(classId, UserContext.requireUserId());
        return teachingClassService.studentsPage(classId, keyword, page, size);
    }

    /**
     * 教学班成绩汇总：每个学生各次已发布作业的得分与均分
     */
    public PageResult<Map<String, Object>> classGrades(Long classId, long page, long size) {
        requireOwnedClass(classId, UserContext.requireUserId());

        List<Map<String, Object>> students = teachingClassMapper.selectClassStudents(classId);
        List<Homework> homeworks = homeworkMapper.selectList(new LambdaQueryWrapper<Homework>()
                .eq(Homework::getTeachingClassId, classId)
                .eq(Homework::getStatus, 1)
                .orderByAsc(Homework::getId));

        Map<String, Submission> subMap = new HashMap<>();
        if (!homeworks.isEmpty()) {
            List<Long> hwIds = homeworks.stream().map(Homework::getId).toList();
            List<Submission> subs = submissionMapper.selectList(new LambdaQueryWrapper<Submission>()
                    .in(Submission::getHomeworkId, hwIds));
            for (Submission s : subs) {
                subMap.put(s.getHomeworkId() + "_" + s.getStudentId(), s);
            }
        }

        long p = Math.max(page, 1);
        long s = Math.min(Math.max(size, 1), 50);
        int from = (int) Math.min((p - 1) * s, students.size());
        int to = (int) Math.min(from + s, students.size());
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> stu : students.subList(from, to)) {
            Long studentId = ((Number) stu.get("studentId")).longValue();
            List<Map<String, Object>> scores = new ArrayList<>();
            BigDecimal sum = BigDecimal.ZERO;
            int gradedCount = 0;
            for (Homework hw : homeworks) {
                Submission sub = subMap.get(hw.getId() + "_" + studentId);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("homeworkId", hw.getId());
                item.put("title", hw.getTitle());
                item.put("totalScore", hw.getTotalScore());
                item.put("status", sub == null ? null : sub.getStatus());
                item.put("statusCode", submissionStatusCode(sub == null ? null : sub.getStatus()));
                item.put("score", sub == null ? null : sub.getScore());
                item.put("isLate", sub == null ? null : sub.getIsLate());
                item.put("submitTime", sub == null || sub.getSubmitTime() == null ? null : sub.getSubmitTime().format(FMT));
                scores.add(item);
                if (sub != null && sub.getStatus() != null && sub.getStatus() == 2 && sub.getScore() != null) {
                    sum = sum.add(sub.getScore());
                    gradedCount++;
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentId", studentId);
            row.put("studentNo", stu.get("studentNo"));
            row.put("realName", stu.get("realName"));
            row.put("majorName", stu.get("majorName"));
            row.put("className", stu.get("className"));
            row.put("totalHomeworks", homeworks.size());
            row.put("gradedCount", gradedCount);
            row.put("avgScore", gradedCount == 0 ? null
                    : sum.divide(BigDecimal.valueOf(gradedCount), 1, RoundingMode.HALF_UP));
            row.put("scores", scores);
            list.add(row);
        }
        return new PageResult<>(list, students.size(), p, s);
    }

    static String submissionStatusCode(Integer status) {
        if (status == null) {
            return "UNSUBMITTED";
        }
        return switch (status) {
            case 1 -> "PENDING";
            case 2 -> "GRADED";
            case 3 -> "RETURNED";
            default -> "UNKNOWN";
        };
    }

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
}