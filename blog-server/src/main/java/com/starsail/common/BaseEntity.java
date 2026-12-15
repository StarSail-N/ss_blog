package com.starsail.common;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 实体基类：主键 + 审计字段 + 逻辑删除。
 * 表结构里每张业务表都带 create_time / update_time / deleted 三个字段。
 */
@Data
public abstract class BaseEntity {

    @TableId(type = IdType.AUTO)     // 数据库自增
    private Long id;

    @TableField(fill = FieldFill.INSERT)              // 插入时自动填充
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)       // 插入和更新时都填充
    private LocalDateTime updateTime;

    @TableLogic                                       // 逻辑删除：查询自动加 deleted=0
    private Integer deleted;
}
