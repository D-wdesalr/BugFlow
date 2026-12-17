package com.bugflow.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.bugflow.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`user`")
public class User extends BaseEntity {

    private String username;

    private String name;

    private String email;

    private String phone;

    /**
     * BCrypt 加密后的密码，任何接口都不返回该字段。
     */
    private String password;

    /**
     * 用户本身没有固定角色；角色只存在于 team_member.member_role。
     */
    private Boolean active;
}
