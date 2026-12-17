package com.bugflow.common.enums;

import lombok.Getter;

@Getter
public enum Role {

    ADMIN("管理员"),
    PM("项目经理"),
    DEV_MGR("开发经理"),
    DEVELOPER("开发人员"),
    TESTER("测试人员");

    private final String label;

    Role(String label) {
        this.label = label;
    }
}
