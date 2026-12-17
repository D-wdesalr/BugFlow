package com.bugflow.module.issue.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.bugflow.common.BaseEntity;
import com.bugflow.common.enums.IssueStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("issue_log")
public class IssueLog extends BaseEntity {

    private Long issueId;

    private Long operatorId;

    /**
     * 操作描述，如“接受工单，开始处理”。
     */
    private String action;

    private IssueStatus fromStatus;

    private IssueStatus toStatus;

    private String note;
}
