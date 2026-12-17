"""工单分类：按需求文档的五个标签做关键词加权。

保留可解释的规则基线，后续可在同一接口内替换为训练好的模型。
"""
from __future__ import annotations

import re
from dataclasses import dataclass


@dataclass(frozen=True)
class Rule:
    label: str
    pattern: re.Pattern[str]


RULES = [
    Rule("UI Bug", re.compile(r"页面|界面|样式|布局|图标|按钮|菜单|折行|错位|闪烁|偏移|裁剪|渲染|显示异常|白屏")),
    Rule("逻辑错误", re.compile(r"逻辑|金额|精度|计算|重复|幂等|状态|校验|判断|流程|不一致|错误")),
    Rule("性能问题", re.compile(r"性能|卡顿|超时|并发|加载慢|响应慢|内存|CPU|吞吐|压测|耗时", re.IGNORECASE)),
    Rule("安全漏洞", re.compile(r"安全|越权|未授权|注入|XSS|CSRF|加密|令牌|token|泄露|敏感|权限", re.IGNORECASE)),
]


def classify(title: str, description: str | None) -> tuple[str, float]:
    text = f"{title or ''} {description or ''}"
    best_label, best_score = "其他", 0
    for rule in RULES:
        score = len(rule.pattern.findall(text))
        if score > best_score:
            best_label, best_score = rule.label, score
    confidence = 0.35 if best_score == 0 else min(0.95, 0.5 + 0.12 * best_score)
    return best_label, round(confidence, 2)
