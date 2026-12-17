package com.bugflow.module.algorithm.service;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 本地查重实现：字符二元组 Dice 系数 + 最长公共子序列比例，取两者最大值。
 * 与 Python 服务的算法保持一致，服务不可用时作为降级方案。
 */
public final class TextSimilarity {

    private static final Pattern NOISE = Pattern.compile("[^\\p{IsHan}a-zA-Z0-9]");
    private static final Pattern SPACE = Pattern.compile("\\s+");

    private TextSimilarity() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return SPACE.matcher(NOISE.matcher(text).replaceAll("")).replaceAll("").toLowerCase();
    }

    public static double similarity(String left, String right) {
        String a = normalize(left);
        String b = normalize(right);
        if (a.isEmpty() || b.isEmpty()) {
            return 0D;
        }
        return Math.max(lcsRatio(a, b), bigramDice(a, b));
    }

    /**
     * 标题权重更高：标题相似度与“标题+描述”综合相似度取较大值。
     */
    public static double issueSimilarity(String titleA, String descA, String titleB, String descB) {
        double titleScore = similarity(titleA, titleB);
        double combined = 0.6 * titleScore + 0.4 * similarity(descA, descB);
        return Math.max(titleScore, combined);
    }

    private static double lcsRatio(String a, String b) {
        int n = a.length();
        int m = b.length();
        int[] dp = new int[m + 1];
        for (int i = 1; i <= n; i++) {
            int previous = 0;
            for (int j = 1; j <= m; j++) {
                int temp = dp[j];
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    dp[j] = previous + 1;
                } else {
                    dp[j] = Math.max(dp[j], dp[j - 1]);
                }
                previous = temp;
            }
        }
        return (double) dp[m] / Math.max(n, m);
    }

    private static double bigramDice(String a, String b) {
        Set<String> gramsA = grams(a);
        Set<String> gramsB = grams(b);
        if (gramsA.isEmpty() || gramsB.isEmpty()) {
            return 0D;
        }
        int intersection = 0;
        for (String gram : gramsA) {
            if (gramsB.contains(gram)) {
                intersection++;
            }
        }
        return 2D * intersection / (gramsA.size() + gramsB.size());
    }

    private static Set<String> grams(String text) {
        Set<String> set = new HashSet<>();
        for (int i = 0; i + 1 < text.length(); i++) {
            set.add(text.substring(i, i + 2));
        }
        return set;
    }
}
