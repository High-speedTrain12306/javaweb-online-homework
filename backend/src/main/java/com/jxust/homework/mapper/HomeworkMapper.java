package com.jxust.homework.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jxust.homework.entity.Homework;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface HomeworkMapper extends BaseMapper<Homework> {

    /**
     * 教师端作业列表 / 详情的公共字段（带班级、课程、提交统计）
     */
    String TEACHER_COLUMNS = """
            h.id, h.teaching_class_id AS teachingClassId, tc.class_code AS classCode,
            tc.teaching_class_name AS teachingClassName, tc.semester, tc.teacher_id AS teacherId,
            cs.course_name AS courseName, cs.course_code AS courseCode,
            h.title, h.total_score AS totalScore,
            DATE_FORMAT(h.publish_time, '%Y-%m-%d %H:%i:%s') AS publishTime,
            DATE_FORMAT(h.deadline, '%Y-%m-%d %H:%i:%s') AS deadline,
            h.allow_late AS allowLate, h.status,
            h.attachment_name AS attachmentName, h.attachment_url AS attachmentUrl,
            DATE_FORMAT(h.create_time, '%Y-%m-%d %H:%i:%s') AS createTime,
            (SELECT COUNT(*) FROM teaching_class_student tcs WHERE tcs.teaching_class_id = h.teaching_class_id) AS totalCount,
            (SELECT COUNT(*) FROM submission s WHERE s.homework_id = h.id) AS submittedCount,
            (SELECT COUNT(*) FROM submission s WHERE s.homework_id = h.id AND s.status = 1) AS pendingCount,
            (SELECT COUNT(*) FROM submission s WHERE s.homework_id = h.id AND s.status = 2) AS gradedCount,
            (SELECT COUNT(*) FROM submission s WHERE s.homework_id = h.id AND s.status = 3) AS returnedCount
            """;

    @Select("""
            <script>
            SELECT
            """ + TEACHER_COLUMNS + """
            FROM homework h
            JOIN teaching_class tc ON h.teaching_class_id = tc.id
            LEFT JOIN course cs ON tc.course_id = cs.id
            WHERE tc.teacher_id = #{teacherId}
              <if test="teachingClassId != null">AND h.teaching_class_id = #{teachingClassId}</if>
              <if test="status != null">AND h.status = #{status}</if>
              <if test="keyword != null and keyword != ''">
                AND (h.title LIKE CONCAT('%', #{keyword}, '%')
                     OR tc.teaching_class_name LIKE CONCAT('%', #{keyword}, '%')
                     OR cs.course_name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            ORDER BY h.id DESC
            </script>
            """)
    IPage<Map<String, Object>> selectTeacherHomeworkPage(IPage<?> page,
                                                         @Param("teacherId") Long teacherId,
                                                         @Param("teachingClassId") Long teachingClassId,
                                                         @Param("status") Integer status,
                                                         @Param("keyword") String keyword);

    @Select("""
            SELECT
            """
            + TEACHER_COLUMNS + """
            , h.content
            FROM homework h
            JOIN teaching_class tc ON h.teaching_class_id = tc.id
            LEFT JOIN course cs ON tc.course_id = cs.id
            WHERE h.id = #{id}
            """)
    Map<String, Object> selectTeacherHomeworkDetail(@Param("id") Long id);

    /**
     * 教师工作台：临近截止的已发布作业（按截止时间升序）
     */
    @Select("""
            SELECT h.id, h.title, h.teaching_class_id AS teachingClassId,
                   tc.teaching_class_name AS teachingClassName, cs.course_name AS courseName,
                   DATE_FORMAT(h.deadline, '%Y-%m-%d %H:%i:%s') AS deadline,
                   (SELECT COUNT(*) FROM submission s WHERE s.homework_id = h.id) AS submittedCount,
                   (SELECT COUNT(*) FROM teaching_class_student tcs WHERE tcs.teaching_class_id = h.teaching_class_id) AS totalCount
            FROM homework h
            JOIN teaching_class tc ON h.teaching_class_id = tc.id
            LEFT JOIN course cs ON tc.course_id = cs.id
            WHERE tc.teacher_id = #{teacherId} AND h.status = 1 AND h.deadline >= #{now}
            ORDER BY h.deadline ASC, h.id ASC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> selectUpcomingByTeacher(@Param("teacherId") Long teacherId,
                                                      @Param("now") LocalDateTime now,
                                                      @Param("limit") int limit);

    /**
     * 学生端：我已选课程下的全部已发布作业 + 我的提交记录
     */
    String STUDENT_COLUMNS = """
            h.id, h.id AS homeworkId, h.teaching_class_id AS teachingClassId,
            tc.class_code AS classCode, tc.teaching_class_name AS teachingClassName,
            tc.semester, cs.course_name AS courseName, cs.course_code AS courseCode,
            t.real_name AS teacherName,
            h.title, h.total_score AS totalScore,
            DATE_FORMAT(h.publish_time, '%Y-%m-%d %H:%i:%s') AS publishTime,
            DATE_FORMAT(h.deadline, '%Y-%m-%d %H:%i:%s') AS deadline,
            h.allow_late AS allowLate, h.status AS homeworkState,
            h.attachment_name AS attachmentName, h.attachment_url AS attachmentUrl,
            s.id AS submissionId, s.status AS submissionStatus, s.score, s.comment,
            DATE_FORMAT(s.submit_time, '%Y-%m-%d %H:%i:%s') AS submitTime,
            DATE_FORMAT(s.graded_time, '%Y-%m-%d %H:%i:%s') AS gradedTime,
            s.is_late AS isLate
            """;

    @Select("""
            SELECT
            """ + STUDENT_COLUMNS + """
            FROM homework h
            JOIN teaching_class tc ON h.teaching_class_id = tc.id
            JOIN teaching_class_student tcs ON tcs.teaching_class_id = tc.id AND tcs.student_id = #{studentId}
            LEFT JOIN course cs ON tc.course_id = cs.id
            LEFT JOIN sys_user t ON tc.teacher_id = t.id
            LEFT JOIN submission s ON s.homework_id = h.id AND s.student_id = #{studentId}
            WHERE h.status = 1
            ORDER BY h.deadline ASC, h.id DESC
            """)
    List<Map<String, Object>> selectStudentHomeworkList(@Param("studentId") Long studentId);

    @Select("""
            SELECT
            """
            + STUDENT_COLUMNS + """
            , h.content
            FROM homework h
            JOIN teaching_class tc ON h.teaching_class_id = tc.id
            LEFT JOIN course cs ON tc.course_id = cs.id
            LEFT JOIN sys_user t ON tc.teacher_id = t.id
            LEFT JOIN submission s ON s.homework_id = h.id AND s.student_id = #{studentId}
            WHERE h.id = #{homeworkId} AND h.status = 1
            """)
    Map<String, Object> selectStudentHomeworkDetail(@Param("homeworkId") Long homeworkId,
                                                    @Param("studentId") Long studentId);
}