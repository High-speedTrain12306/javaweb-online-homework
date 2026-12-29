package com.jxust.homework.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jxust.homework.entity.TeachingClass;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface TeachingClassMapper extends BaseMapper<TeachingClass> {

    String BASE_COLUMNS = """
            tc.id, tc.class_code AS classCode, tc.teaching_class_name AS teachingClassName,
            tc.course_id AS courseId, cs.course_name AS courseName, cs.course_code AS courseCode, cs.course_type AS courseType,
            cs.college_id AS collegeId, c.college_name AS collegeName,
            tc.teacher_id AS teacherId, t.real_name AS teacherName, t.username AS teacherNo,
            tc.semester, tc.capacity, tc.status, tc.remark,
            (SELECT COUNT(*) FROM teaching_class_student tcs WHERE tcs.teaching_class_id = tc.id) AS selectedCount,
            (SELECT COUNT(*) FROM homework h WHERE h.teaching_class_id = tc.id) AS homeworkCount,
            DATE_FORMAT(tc.create_time, '%Y-%m-%d %H:%i:%s') AS createTime
            """;

    @Select("""
            <script>
            SELECT
            """ + BASE_COLUMNS + """
            FROM teaching_class tc
            LEFT JOIN course cs ON tc.course_id = cs.id
            LEFT JOIN college c ON cs.college_id = c.id
            LEFT JOIN sys_user t ON tc.teacher_id = t.id
            <where>
              <if test="semester != null and semester != ''">AND tc.semester = #{semester}</if>
              <if test="collegeId != null">AND cs.college_id = #{collegeId}</if>
              <if test="teacherId != null">AND tc.teacher_id = #{teacherId}</if>
              <if test="keyword != null and keyword != ''">
                AND (tc.teaching_class_name LIKE CONCAT('%', #{keyword}, '%')
                     OR tc.class_code LIKE CONCAT('%', #{keyword}, '%')
                     OR cs.course_name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY tc.id
            </script>
            """)
    IPage<Map<String, Object>> selectTeachingClassPage(IPage<?> page,
                                                       @Param("semester") String semester,
                                                       @Param("collegeId") Long collegeId,
                                                       @Param("teacherId") Long teacherId,
                                                       @Param("keyword") String keyword);

    @Select("""
            SELECT
            """ + BASE_COLUMNS + """
            FROM teaching_class tc
            LEFT JOIN course cs ON tc.course_id = cs.id
            LEFT JOIN college c ON cs.college_id = c.id
            LEFT JOIN sys_user t ON tc.teacher_id = t.id
            WHERE tc.id = #{id}
            """)
    Map<String, Object> selectDetailById(@Param("id") Long id);

    /**
     * 教学班学生名单（分页）
     */
    @Select("""
            <script>
            SELECT tcs.id AS enrollmentId, u.id AS studentId, u.username AS studentNo, u.real_name AS realName,
                   u.gender, u.phone, u.email,
                   m.major_name AS majorName, ac.class_name AS className, c.college_name AS collegeName,
                   DATE_FORMAT(tcs.select_time, '%Y-%m-%d %H:%i:%s') AS selectTime
            FROM teaching_class_student tcs
            JOIN sys_user u ON tcs.student_id = u.id
            LEFT JOIN major m ON u.major_id = m.id
            LEFT JOIN admin_class ac ON u.class_id = ac.id
            LEFT JOIN college c ON u.college_id = c.id
            WHERE tcs.teaching_class_id = #{teachingClassId}
            <if test="keyword != null and keyword != ''">
              AND (u.username LIKE CONCAT('%', #{keyword}, '%') OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            ORDER BY u.username
            </script>
            """)
    IPage<Map<String, Object>> selectStudentsPage(IPage<?> page,
                                                  @Param("teachingClassId") Long teachingClassId,
                                                  @Param("keyword") String keyword);

    @Select("SELECT DISTINCT semester FROM teaching_class ORDER BY semester DESC")
    List<String> selectSemesters();

    /**
     * 管理员工作台：各教学班选课人数 / 容量
     */
    @Select("""
            SELECT tc.id, tc.teaching_class_name AS teachingClassName, tc.capacity,
                   (SELECT COUNT(*) FROM teaching_class_student tcs WHERE tcs.teaching_class_id = tc.id) AS selectedCount
            FROM teaching_class tc
            ORDER BY tc.id
            """)
    List<Map<String, Object>> selectDashboardStats();

    /**
     * 教师工作台：名下教学班的去重学生总数
     */
    @Select("""
            SELECT COUNT(DISTINCT tcs.student_id)
            FROM teaching_class_student tcs
            JOIN teaching_class tc ON tcs.teaching_class_id = tc.id
            WHERE tc.teacher_id = #{teacherId}
            """)
    Long countTeacherStudents(@Param("teacherId") Long teacherId);

    /**
     * 某教学班全部学生（不分页，用于批改列表、统计、成绩汇总）
     */
    @Select("""
            SELECT u.id AS studentId, u.username AS studentNo, u.real_name AS realName,
                   u.class_id AS classId, m.major_name AS majorName, ac.class_name AS className,
                   DATE_FORMAT(tcs.select_time, '%Y-%m-%d %H:%i:%s') AS selectTime
            FROM teaching_class_student tcs
            JOIN sys_user u ON tcs.student_id = u.id
            LEFT JOIN major m ON u.major_id = m.id
            LEFT JOIN admin_class ac ON u.class_id = ac.id
            WHERE tcs.teaching_class_id = #{teachingClassId}
            ORDER BY u.username
            """)
    List<Map<String, Object>> selectClassStudents(@Param("teachingClassId") Long teachingClassId);

    /**
     * 学生端：我已选的教学班（带任课教师、已发布作业数与我的已提交数）
     */
    String STUDENT_CLASS_COLUMNS = """
            tc.id, tc.class_code AS classCode, tc.teaching_class_name AS teachingClassName,
            tc.course_id AS courseId, cs.course_name AS courseName, cs.course_code AS courseCode,
            cs.credit, cs.total_hours AS totalHours, cs.course_type AS courseType,
            cs.college_id AS collegeId, c.college_name AS collegeName,
            tc.teacher_id AS teacherId, t.real_name AS teacherName, t.username AS teacherNo, t.title AS teacherTitle,
            tc.semester, tc.capacity, tc.status, tc.remark,
            (SELECT COUNT(*) FROM teaching_class_student x WHERE x.teaching_class_id = tc.id) AS selectedCount,
            (SELECT COUNT(*) FROM homework h WHERE h.teaching_class_id = tc.id AND h.status = 1) AS homeworkCount,
            (SELECT COUNT(*) FROM submission s JOIN homework h ON s.homework_id = h.id
               WHERE h.teaching_class_id = tc.id AND h.status = 1 AND s.student_id = #{studentId}) AS submittedCount,
            DATE_FORMAT(tcs.select_time, '%Y-%m-%d %H:%i:%s') AS selectTime
            """;

    @Select("""
            SELECT
            """ + STUDENT_CLASS_COLUMNS + """
            FROM teaching_class_student tcs
            JOIN teaching_class tc ON tcs.teaching_class_id = tc.id
            LEFT JOIN course cs ON tc.course_id = cs.id
            LEFT JOIN college c ON cs.college_id = c.id
            LEFT JOIN sys_user t ON tc.teacher_id = t.id
            WHERE tcs.student_id = #{studentId}
            ORDER BY tc.id
            """)
    IPage<Map<String, Object>> selectStudentClassPage(IPage<?> page, @Param("studentId") Long studentId);

    @Select("""
            SELECT
            """ + STUDENT_CLASS_COLUMNS + """
            FROM teaching_class_student tcs
            JOIN teaching_class tc ON tcs.teaching_class_id = tc.id
            LEFT JOIN course cs ON tc.course_id = cs.id
            LEFT JOIN college c ON cs.college_id = c.id
            LEFT JOIN sys_user t ON tc.teacher_id = t.id
            WHERE tcs.student_id = #{studentId} AND tc.id = #{classId}
            """)
    Map<String, Object> selectStudentClassDetail(@Param("classId") Long classId, @Param("studentId") Long studentId);
}