package com.jxust.homework.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jxust.homework.entity.AdminClass;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

@Mapper
public interface AdminClassMapper extends BaseMapper<AdminClass> {

    @Select("""
            <script>
            SELECT ac.id, ac.major_id AS majorId, ac.class_name AS className, ac.grade, ac.counselor,
                   m.major_name AS majorName, m.college_id AS collegeId, c.college_name AS collegeName,
                   (SELECT COUNT(*) FROM sys_user u WHERE u.class_id = ac.id AND u.role = 'STUDENT') AS studentCount,
                   DATE_FORMAT(ac.create_time, '%Y-%m-%d %H:%i:%s') AS createTime
            FROM admin_class ac
            LEFT JOIN major m ON ac.major_id = m.id
            LEFT JOIN college c ON m.college_id = c.id
            <where>
              <if test="majorId != null">AND ac.major_id = #{majorId}</if>
              <if test="grade != null">AND ac.grade = #{grade}</if>
              <if test="keyword != null and keyword != ''">AND ac.class_name LIKE CONCAT('%', #{keyword}, '%')</if>
            </where>
            ORDER BY ac.grade DESC, ac.id
            </script>
            """)
    IPage<Map<String, Object>> selectClassPage(IPage<?> page,
                                               @Param("majorId") Long majorId,
                                               @Param("grade") Integer grade,
                                               @Param("keyword") String keyword);
}