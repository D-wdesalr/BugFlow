package com.bugflow.common.enums;

import lombok.Getter;

@Getter
public enum Priority {

    URGENT("紧急"),
    HIGH("高"),
    MEDIUM("中"),
    LOW("低");

    private final String label;

    Priority(String label) {
        this.label = label;
    }
}
