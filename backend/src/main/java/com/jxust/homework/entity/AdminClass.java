package com.jxust.homework.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("admin_class")
public class AdminClass {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotNull(message = "请选择所属专业")
    private Long majorId;

    @NotBlank(message = "班级名称不能为空")
    @Size(max = 50, message = "班级名称不能超过 50 个字符")
    private String className;

    @NotNull(message = "年级不能为空")
    private Integer grade;

    @Size(max = 50, message = "辅导员姓名不能超过 50 个字符")
    private String counselor;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}