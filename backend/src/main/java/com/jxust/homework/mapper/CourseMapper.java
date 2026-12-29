package com.jxust.homework.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jxust.homework.entity.Course;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

@Mapper
public interface CourseMapper extends BaseMapper<Course> {

    @Select("""
            <script>
            SELECT cs.id, cs.course_code AS courseCode, cs.course_name AS courseName, cs.credit,
                   cs.total_hours AS totalHours, cs.course_type AS courseType,
                   cs.college_id AS collegeId, c.college_name AS collegeName,
                   cs.description,
                   (SELECT COUNT(*) FROM teaching_class tc WHERE tc.course_id = cs.id) AS classCount,
                   DATE_FORMAT(cs.create_time, '%Y-%m-%d %H:%i:%s') AS createTime
            FROM course cs
            LEFT JOIN college c ON cs.college_id = c.id
            <where>
              <if test="collegeId != null">AND cs.college_id = #{collegeId}</if>
              <if test="courseType != null">AND cs.course_type = #{courseType}</if>
              <if test="keyword != null and keyword != ''">
                AND (cs.course_name LIKE CONCAT('%', #{keyword}, '%') OR cs.course_code LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY cs.id
            </script>
            """)
    IPage<Map<String, Object>> selectCoursePage(IPage<?> page,
                                                @Param("collegeId") Long collegeId,
                                                @Param("courseType") Integer courseType,
                                                @Param("keyword") String keyword);
}