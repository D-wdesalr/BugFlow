package com.bugflow.module.project.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.bugflow.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("version")
public class Version extends BaseEntity {

    private Long projectId;

    private String name;

    private String description;

    /**
     * 创建版本时导入的全局团队，可为空（空团队）。
     */
    private Long teamId;
}
