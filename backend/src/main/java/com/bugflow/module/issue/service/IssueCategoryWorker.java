package com.bugflow.module.issue.service;

import com.bugflow.module.algorithm.dto.AlgorithmDtos.ClassifyResponse;
import com.bugflow.module.algorithm.service.AlgorithmService;
import com.bugflow.module.issue.entity.Issue;
import com.bugflow.module.issue.mapper.IssueMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 工单创建成功后异步执行分类标注，只覆盖“算法标注中”的工单，尊重人工修改。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IssueCategoryWorker {

    private final AlgorithmService algorithmService;
    private final IssueMapper issueMapper;

    @Async
    public void classifyAsync(Long issueId, String title, String description) {
        try {
            ClassifyResponse response = algorithmService.classify(title, description);
            Issue issue = issueMapper.selectById(issueId);
            if (issue == null || !"算法标注中".equals(issue.getCategory())) {
                return;
            }
            issue.setCategory(response.category());
            issueMapper.updateById(issue);
            log.info("工单 {} 自动分类完成：{}（{}）", issueId, response.category(), response.source());
        } catch (Exception ex) {
            log.warn("工单 {} 自动分类失败：{}", issueId, ex.getMessage());
        }
    }
}
