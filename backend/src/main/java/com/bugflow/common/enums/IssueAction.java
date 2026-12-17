package com.bugflow.common.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 工单状态机动作。修复完成后直接进入复测，不再经过审核环节。
 */
@Getter
public enum IssueAction {

    ACCEPT("接受工单", IssueStatus.NEW, IssueStatus.PROCESSING, Role.DEVELOPER),
    FIXED("修复完成", IssueStatus.PROCESSING, IssueStatus.RETEST, Role.DEVELOPER),
    NOT_BUG("标记为非 Bug", IssueStatus.PROCESSING, IssueStatus.CLOSED, Role.DEVELOPER),
    RETEST_PASS("复测通过", IssueStatus.RETEST, IssueStatus.CLOSED, Role.TESTER),
    RETEST_FAIL("复测不通过", IssueStatus.RETEST, IssueStatus.PROCESSING, Role.TESTER),
    REOPEN("重新开启", IssueStatus.CLOSED, IssueStatus.PROCESSING, Role.PM, Role.ADMIN);

    private final String label;
    private final IssueStatus from;
    private final IssueStatus to;
    private final Role[] allowedRoles;

    IssueAction(String label, IssueStatus from, IssueStatus to, Role... allowedRoles) {
        this.label = label;
        this.from = from;
        this.to = to;
        this.allowedRoles = allowedRoles;
    }

    public static IssueAction fromName(String name) {
        return Arrays.stream(values())
                .filter(action -> action.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知的工单操作：" + name));
    }
}
