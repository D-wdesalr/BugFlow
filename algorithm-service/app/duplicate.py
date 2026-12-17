"""查重算法：字符二元组 Dice 系数 + 最长公共子序列比例。

与 Java 本地降级实现保持一致，只依赖标准库，便于独立部署。
"""
from __future__ import annotations

import re
from dataclasses import dataclass


_NOISE = re.compile(r"[^\u4e00-\u9fffA-Za-z0-9]")


def normalize(text: str | None) -> str:
    if not text:
        return ""
    return _NOISE.sub("", text).lower()


def lcs_ratio(a: str, b: str) -> float:
    if not a or not b:
        return 0.0
    n, m = len(a), len(b)
    dp = [0] * (m + 1)
    for i in range(1, n + 1):
        previous = 0
        for j in range(1, m + 1):
            temp = dp[j]
            if a[i - 1] == b[j - 1]:
                dp[j] = previous + 1
            else:
                dp[j] = max(dp[j], dp[j - 1])
            previous = temp
    return dp[m] / max(n, m)


def bigram_dice(a: str, b: str) -> float:
    if len(a) < 2 or len(b) < 2:
        return 0.0
    grams_a = {a[i:i + 2] for i in range(len(a) - 1)}
    grams_b = {b[i:i + 2] for i in range(len(b) - 1)}
    if not grams_a or not grams_b:
        return 0.0
    intersection = len(grams_a & grams_b)
    return 2.0 * intersection / (len(grams_a) + len(grams_b))


def similarity(left: str | None, right: str | None) -> float:
    a, b = normalize(left), normalize(right)
    if not a or not b:
        return 0.0
    return max(lcs_ratio(a, b), bigram_dice(a, b))


def issue_similarity(title_a: str, desc_a: str | None, title_b: str, desc_b: str | None) -> float:
    title_score = similarity(title_a, title_b)
    combined = 0.6 * title_score + 0.4 * similarity(desc_a, desc_b)
    return max(title_score, combined)


@dataclass
class Candidate:
    id: int
    title: str
    description: str | None


def detect(title: str, description: str | None, candidates: list[Candidate],
           threshold: float = 0.8, limit: int = 10) -> list[tuple[int, float]]:
    hits: list[tuple[int, float]] = []
    for candidate in candidates:
        score = issue_similarity(title, description, candidate.title, candidate.description)
        if score >= threshold:
            hits.append((candidate.id, round(score, 4)))
    hits.sort(key=lambda item: item[1], reverse=True)
    return hits[:limit]
