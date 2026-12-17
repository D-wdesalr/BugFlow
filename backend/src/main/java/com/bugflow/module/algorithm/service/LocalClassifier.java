package com.bugflow.module.algorithm.service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 本地分类实现：按需求文档的分类标签做关键词加权。
 * Python 服务不可用时兜底，保证“提交后异步标注分类”这条链路始终有结果。
 */
public final class LocalClassifier {

    private static final List<Rule> RULES = List.of(
            new Rule("UI Bug", "页面|界面|样式|布局|图标|按钮|菜单|折行|错位|闪烁|偏移|裁剪|渲染|显示异常|白屏"),
            new Rule("逻辑错误", "逻辑|金额|精度|计算|重复|幂等|状态|校验|判断|流程|不一致|错误"),
            new Rule("性能问题", "性能|卡顿|超时|并发|加载慢|响应慢|内存|CPU|吞吐|压测|耗时"),
            new Rule("安全漏洞", "安全|越权|未授权|注入|XSS|CSRF|加密|令牌|token|泄露|敏感|权限")
    );

    private LocalClassifier() {
    }

    public static Classification classify(String title, String description) {
        String text = (title == null ? "" : title) + " " + (description == null ? "" : description);
        String bestLabel = "其他";
        int bestScore = 0;
        for (Rule rule : RULES) {
            Matcher matcher = rule.pattern.matcher(text);
            int score = 0;
            while (matcher.find()) {
                score++;
            }
            if (score > bestScore) {
                bestScore = score;
                bestLabel = rule.label;
            }
        }
        double confidence = bestScore == 0 ? 0.35 : Math.min(0.95, 0.5 + 0.12 * bestScore);
        return new Classification(bestLabel, Math.round(confidence * 100) / 100D);
    }

    private record Rule(String label, Pattern pattern) {
        private Rule(String label, String regex) {
            this(label, Pattern.compile(regex, Pattern.CASE_INSENSITIVE));
        }
    }

    public record Classification(String category, double confidence) {
    }

    public static List<String> categories() {
        List<String> list = new ArrayList<>(RULES.stream().map(Rule::label).toList());
        list.add("其他");
        return list;
    }
}
