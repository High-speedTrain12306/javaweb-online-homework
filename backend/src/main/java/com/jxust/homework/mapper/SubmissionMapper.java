package com.jxust.homework.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jxust.homework.entity.Submission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SubmissionMapper extends BaseMapper<Submission> {

    /**
     * 教师工作台：待批改数量
     */
    @Select("""
            SELECT COUNT(*)
            FROM submission s
            JOIN homework h ON s.homework_id = h.id
            JOIN teaching_class tc ON h.teaching_class_id = tc.id
            WHERE tc.teacher_id = #{teacherId} AND s.status = 1
            """)
    Long countPendingByTeacher(@Param("teacherId") Long teacherId);

    /**
     * 某次作业的全部提交（带学生信息），按学号排序
     */
    @Select("""
            SELECT s.id AS submissionId, s.homework_id AS homeworkId, s.student_id AS studentId,
                   u.username AS studentNo, u.real_name AS realName,
                   m.major_name AS majorName, ac.class_name AS className,
                   s.status, DATE_FORMAT(s.submit_time, '%Y-%m-%d %H:%i:%s') AS submitTime,
                   s.is_late AS isLate, s.score, s.comment,
                   DATE_FORMAT(s.graded_time, '%Y-%m-%d %H:%i:%s') AS gradedTime
            FROM submission s
            JOIN sys_user u ON s.student_id = u.id
            LEFT JOIN major m ON u.major_id = m.id
            LEFT JOIN admin_class ac ON u.class_id = ac.id
            WHERE s.homework_id = #{homeworkId}
            ORDER BY u.username
            """)
    List<Map<String, Object>> selectByHomework(@Param("homeworkId") Long homeworkId);

    /**
     * 学生端：我的成绩列表（已批改 / 已退回）
     */
    @Select("""
            <script>
            SELECT s.id AS submissionId, s.homework_id AS homeworkId, h.title,
                   h.teaching_class_id AS teachingClassId, tc.teaching_class_name AS teachingClassName,
                   cs.course_name AS courseName, h.total_score AS totalScore, s.score, s.status, s.comment,
                   DATE_FORMAT(s.submit_time, '%Y-%m-%d %H:%i:%s') AS submitTime,
                   DATE_FORMAT(s.graded_time, '%Y-%m-%d %H:%i:%s') AS gradedTime,
                   s.is_late AS isLate
            FROM submission s
            JOIN homework h ON s.homework_id = h.id
            JOIN teaching_class tc ON h.teaching_class_id = tc.id
            LEFT JOIN course cs ON tc.course_id = cs.id
            WHERE s.student_id = #{studentId} AND s.status IN (2, 3)
              <if test="teachingClassId != null">AND h.teaching_class_id = #{teachingClassId}</if>
            ORDER BY s.graded_time DESC, s.id DESC
            </script>
            """)
    IPage<Map<String, Object>> selectStudentScoresPage(IPage<?> page,
                                                       @Param("studentId") Long studentId,
                                                       @Param("teachingClassId") Long teachingClassId);

    /**
     * 学生工作台：最近批改结果
     */
    @Select("""
            SELECT h.id AS homeworkId, h.title, cs.course_name AS courseName,
                   s.score, h.total_score AS totalScore,
                   DATE_FORMAT(s.graded_time, '%Y-%m-%d %H:%i:%s') AS gradedTime
            FROM submission s
            JOIN homework h ON s.homework_id = h.id
            JOIN teaching_class tc ON h.teaching_class_id = tc.id
            LEFT JOIN course cs ON tc.course_id = cs.id
            WHERE s.student_id = #{studentId} AND s.status = 2
            ORDER BY s.graded_time DESC, s.id DESC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> selectRecentGrades(@Param("studentId") Long studentId, @Param("limit") int limit);
}