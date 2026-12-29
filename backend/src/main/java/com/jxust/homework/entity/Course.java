package com.jxust.homework.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("course")
public class Course {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "课程代码不能为空")
    @Size(max = 20, message = "课程代码不能超过 20 个字符")
    private String courseCode;

    @NotBlank(message = "课程名称不能为空")
    @Size(max = 80, message = "课程名称不能超过 80 个字符")
    private String courseName;

    @NotNull(message = "学分不能为空")
    @DecimalMin(value = "0.5", message = "学分不能小于 0.5")
    @DecimalMax(value = "20.0", message = "学分不能大于 20")
    private BigDecimal credit;

    @NotNull(message = "总学时不能为空")
    @Min(value = 1, message = "总学时不能小于 1")
    @Max(value = 500, message = "总学时不能大于 500")
    private Integer totalHours;

    /** 1 必修 2 选修 */
    @NotNull(message = "请选择课程类型")
    private Integer courseType;

    @NotNull(message = "请选择开课学院")
    private Long collegeId;

    @Size(max = 500, message = "课程简介不能超过 500 个字符")
    private String description;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}