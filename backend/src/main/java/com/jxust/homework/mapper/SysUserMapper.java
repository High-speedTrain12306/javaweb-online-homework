package com.jxust.homework.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jxust.homework.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("""
            <script>
            SELECT u.id, u.username, u.real_name AS realName, u.role, u.gender, u.phone, u.email, u.avatar,
                   u.college_id AS collegeId, c.college_name AS collegeName,
                   u.major_id AS majorId, m.major_name AS majorName,
                   u.class_id AS classId, ac.class_name AS className,
                   u.title, u.status,
                   DATE_FORMAT(u.last_login_time, '%Y-%m-%d %H:%i:%s') AS lastLoginTime,
                   DATE_FORMAT(u.create_time, '%Y-%m-%d %H:%i:%s') AS createTime
            FROM sys_user u
            LEFT JOIN college c ON u.college_id = c.id
            LEFT JOIN major m ON u.major_id = m.id
            LEFT JOIN admin_class ac ON u.class_id = ac.id
            <where>
              <if test="role != null and role != ''">AND u.role = #{role}</if>
              <if test="collegeId != null">AND u.college_id = #{collegeId}</if>
              <if test="majorId != null">AND u.major_id = #{majorId}</if>
              <if test="classId != null">AND u.class_id = #{classId}</if>
              <if test="status != null">AND u.status = #{status}</if>
              <if test="keyword != null and keyword != ''">
                AND (u.username LIKE CONCAT('%', #{keyword}, '%') OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY FIELD(u.role, 'ADMIN', 'TEACHER', 'STUDENT'), u.id
            </script>
            """)
    IPage<Map<String, Object>> selectUserPage(IPage<?> page,
                                              @Param("role") String role,
                                              @Param("collegeId") Long collegeId,
                                              @Param("majorId") Long majorId,
                                              @Param("classId") Long classId,
                                              @Param("status") Integer status,
                                              @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT u.id, u.username, u.real_name AS realName, u.title, u.college_id AS collegeId
            FROM sys_user u
            WHERE u.status = 1 AND u.role = #{role}
            <if test="collegeId != null">AND u.college_id = #{collegeId}</if>
            ORDER BY u.username
            </script>
            """)
    List<Map<String, Object>> selectUserOptions(@Param("role") String role, @Param("collegeId") Long collegeId);

    /**
     * 教学班可添加的学生候选（尚未加入该教学班）
     */
    @Select("""
            <script>
            SELECT u.id AS studentId, u.username AS studentNo, u.real_name AS realName, u.gender, u.phone, u.email,
                   m.major_name AS majorName, ac.class_name AS className, c.college_name AS collegeName
            FROM sys_user u
            LEFT JOIN major m ON u.major_id = m.id
            LEFT JOIN admin_class ac ON u.class_id = ac.id
            LEFT JOIN college c ON u.college_id = c.id
            WHERE u.role = 'STUDENT' AND u.status = 1
              AND NOT EXISTS (
                SELECT 1 FROM teaching_class_student t
                WHERE t.teaching_class_id = #{teachingClassId} AND t.student_id = u.id
              )
              <if test="classId != null">AND u.class_id = #{classId}</if>
              <if test="keyword != null and keyword != ''">
                AND (u.username LIKE CONCAT('%', #{keyword}, '%') OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            ORDER BY u.username
            </script>
            """)
    IPage<Map<String, Object>> selectStudentCandidates(IPage<?> page,
                                                       @Param("teachingClassId") Long teachingClassId,
                                                       @Param("classId") Long classId,
                                                       @Param("keyword") String keyword);
}