package com.jxust.homework.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("teaching_class")
public class TeachingClass {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "教学班编号不能为空")
    @Size(max = 30, message = "教学班编号不能超过 30 个字符")
    private String classCode;

    @NotBlank(message = "教学班名称不能为空")
    @Size(max = 100, message = "教学班名称不能超过 100 个字符")
    private String teachingClassName;

    @NotNull(message = "请选择课程")
    private Long courseId;

    @NotNull(message = "请选择授课教师")
    private Long teacherId;

    @NotBlank(message = "学期不能为空")
    @Size(max = 20, message = "学期不能超过 20 个字符")
    private String semester;

    @NotNull(message = "容量不能为空")
    @Min(value = 1, message = "容量不能小于 1")
    @Max(value = 500, message = "容量不能大于 500")
    private Integer capacity;

    /** 0 未开课 1 进行中 2 已结课 */
    private Integer status;

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}