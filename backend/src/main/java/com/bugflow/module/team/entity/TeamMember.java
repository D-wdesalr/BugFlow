package com.bugflow.module.team.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.bugflow.common.BaseEntity;
import com.bugflow.common.enums.Role;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("team_member")
public class TeamMember extends BaseEntity {

    private Long teamId;

    private Long userId;

    /**
     * 团队内角色，一个用户在同一团队中只有一条记录。
     */
    @TableField("member_role")
    private Role role;
}
