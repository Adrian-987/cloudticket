package com.cloudticket.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 开售提醒预约（remind）
 *
 * <p>用户对未开售演出预约提醒；RemindTask 每分钟扫描到点的预约，
 * 写入站内信后将 status 置为已发送。预约粒度为演出级（session_id 可空）。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("remind")
public class Remind implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 预约用户 id */
    private Long userId;

    /** 演出 id */
    private Long showId;

    /** 场次 id（演出级预约为空） */
    private Long sessionId;

    /** 提醒时间（开售时间前 5 分钟） */
    private LocalDateTime remindTime;

    /** 状态：0 待发送 / 1 已发送（取消预约为物理删除） */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT)
    private Long createUser;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateUser;
}
