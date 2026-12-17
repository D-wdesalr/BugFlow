package com.bugflow.module.issue.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.bugflow.common.BaseEntity;
import com.bugflow.common.enums.IssueStatus;
import com.bugflow.common.enums.Priority;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("issue")
public class Issue extends BaseEntity {

    /**
     * 业务编号：BUG-P{项目ID}-{版本号}-{4 位序号}
     */
    private String issueNo;

    private Long projectId;

    private Long versionId;

    private Integer seqNo;

    private String title;

    private String description;

    private IssueStatus status;

    private Priority priority;

    /**
     * 算法分类结果，创建时为“算法标注中”，异步回调后更新。
     */
    private String category;

    private Long creatorId;

    private Long assigneeId;
}
