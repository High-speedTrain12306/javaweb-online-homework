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
@TableName("major")
public class Major {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotNull(message = "请选择所属学院")
    private Long collegeId;

    @NotBlank(message = "专业代码不能为空")
    @Size(max = 20, message = "专业代码不能超过 20 个字符")
    private String majorCode;

    @NotBlank(message = "专业名称不能为空")
    @Size(max = 50, message = "专业名称不能超过 50 个字符")
    private String majorName;

    @Size(max = 20, message = "学位名称不能超过 20 个字符")
    private String degree;

    @NotNull(message = "学制不能为空")
    @Min(value = 2, message = "学制不能小于 2 年")
    @Max(value = 10, message = "学制不能大于 10 年")
    private Integer duration;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}