package com.bugflow.module.issue.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.bugflow.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("favorite")
public class Favorite extends BaseEntity {

    private Long userId;

    private Long issueId;
}
