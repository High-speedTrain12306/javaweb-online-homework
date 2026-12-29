package com.jxust.homework.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jxust.homework.entity.Major;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface MajorMapper extends BaseMapper<Major> {

    @Select("""
            <script>
            SELECT m.id, m.college_id AS collegeId, m.major_code AS majorCode, m.major_name AS majorName,
                   m.degree, m.duration, c.college_name AS collegeName,
                   DATE_FORMAT(m.create_time, '%Y-%m-%d %H:%i:%s') AS createTime
            FROM major m
            LEFT JOIN college c ON m.college_id = c.id
            <where>
              <if test="collegeId != null">AND m.college_id = #{collegeId}</if>
              <if test="keyword != null and keyword != ''">
                AND (m.major_name LIKE CONCAT('%', #{keyword}, '%') OR m.major_code LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY m.college_id, m.id
            </script>
            """)
    IPage<Map<String, Object>> selectMajorPage(IPage<?> page,
                                               @Param("collegeId") Long collegeId,
                                               @Param("keyword") String keyword);

    /**
     * 各专业学生人数统计（管理员工作台）
     */
    @Select("""
            SELECT m.major_name AS majorName, COUNT(u.id) AS studentCount
            FROM major m
            LEFT JOIN sys_user u ON u.major_id = m.id AND u.role = 'STUDENT'
            GROUP BY m.id, m.major_name
            ORDER BY m.id
            """)
    List<Map<String, Object>> selectMajorStudentStats();
}