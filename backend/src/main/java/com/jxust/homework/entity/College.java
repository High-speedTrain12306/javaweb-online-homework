package com.jxust.homework.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("college")
public class College {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "学院代码不能为空")
    @Size(max = 20, message = "学院代码不能超过 20 个字符")
    private String collegeCode;

    @NotBlank(message = "学院名称不能为空")
    @Size(max = 50, message = "学院名称不能超过 50 个字符")
    private String collegeName;

    @Size(max = 50, message = "院长姓名不能超过 50 个字符")
    private String dean;

    private Integer sortOrder;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}