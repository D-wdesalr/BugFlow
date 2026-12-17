package com.bugflow.common.enums;

import lombok.Getter;

@Getter
public enum IssueStatus {

    NEW("新建"),
    PROCESSING("处理中"),
    RETEST("复测"),
    CLOSED("已关闭");

    private final String label;

    IssueStatus(String label) {
        this.label = label;
    }
}
