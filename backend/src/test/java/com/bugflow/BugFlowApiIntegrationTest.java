package com.bugflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 端到端冒烟测试：登录 -> 列表 -> 查重 -> 新建 -> 接受 -> 修复 -> 复测关闭 -> 重新开启，
 * 同时校验接口鉴权。使用 H2 内存库，不触碰本地 MySQL。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BugFlowApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loginWithWrongPasswordShouldFail() throws Exception {
        mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"linjh","password":"wrong-password"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void fullIssueLifecycleFlow() throws Exception {
        String testerToken = login("linjh");
        String developerToken = login("chenyr");
        String managerToken = login("shenshn");

        // 1. 工单列表
        mockMvc.perform(get("/api/issues")
                        .param("projectId", "1")
                        .param("versionId", "1")
                        .header("Authorization", "Bearer " + testerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(5))
                .andExpect(jsonPath("$.data.records[0].statusLabel").exists());

        // 2. 提交前查重命中，未确认时返回 409
        mockMvc.perform(post("/api/issues")
                        .header("Authorization", "Bearer " + testerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"projectId":1,"versionId":1,"title":"订单列表导出偶发失败",
                                 "description":"数据量超过 5000 条返回 502，重复操作复现。","confirmDuplicate":false}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40901))
                .andExpect(jsonPath("$.data.created").value(false))
                .andExpect(jsonPath("$.data.duplicateCheck.candidates.length()").value(1));

        // 3. 确认忽略后创建成功，编号按版本内序号生成
        String createBody = mockMvc.perform(post("/api/issues")
                        .header("Authorization", "Bearer " + testerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"projectId":1,"versionId":1,"title":"订单列表导出偶发失败",
                                 "description":"数据量超过 5000 条返回 502，重复操作复现。","confirmDuplicate":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(true))
                .andExpect(jsonPath("$.data.issue.issueNo").value("BUG-P1-V1.0-0006"))
                .andExpect(jsonPath("$.data.issue.status").value("NEW"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        long issueId = objectMapper.readTree(createBody).path("data").path("issue").path("id").asLong();

        // 4. 开发人员接受工单
        mockMvc.perform(put("/api/issues/{id}/transition", issueId)
                        .header("Authorization", "Bearer " + developerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"ACCEPT","note":"开始处理"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSING"))
                .andExpect(jsonPath("$.data.assigneeId").value(2));

        // 5. 开发人员修复完成 -> 复测
        mockMvc.perform(put("/api/issues/{id}/transition", issueId)
                        .header("Authorization", "Bearer " + developerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"FIXED","note":"已补充幂等校验"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RETEST"));

        // 6. 测试人员复测通过 -> 已关闭
        mockMvc.perform(put("/api/issues/{id}/transition", issueId)
                        .header("Authorization", "Bearer " + testerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"RETEST_PASS","note":"回归通过"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.logs.length()").value(4));

        // 7. 项目经理重新开启
        mockMvc.perform(put("/api/issues/{id}/transition", issueId)
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"REOPEN","note":"线上仍有反馈"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSING"));

        // 8. 收藏与取消收藏
        mockMvc.perform(put("/api/issues/{id}/favorite", issueId)
                        .header("Authorization", "Bearer " + testerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"favorite":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
        mockMvc.perform(get("/api/issues")
                        .param("projectId", "1")
                        .param("versionId", "1")
                        .param("quick", "fav")
                        .header("Authorization", "Bearer " + testerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));

        // 9. 看板
        mockMvc.perform(get("/api/dashboard/summary")
                        .param("projectId", "1")
                        .param("versionId", "1")
                        .header("Authorization", "Bearer " + testerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(6));
        mockMvc.perform(get("/api/dashboard/charts")
                        .param("projectId", "1")
                        .param("versionId", "1")
                        .header("Authorization", "Bearer " + testerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusDistribution.length()").value(4))
                .andExpect(jsonPath("$.data.trend7d.length()").value(7));

        // 10. 分类接口（算法服务关闭时走本地降级）
        mockMvc.perform(post("/api/algorithm/classify")
                        .header("Authorization", "Bearer " + testerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"页面样式错位","description":"按钮与文字错位，布局异常"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category").value("UI Bug"));

        // 11. 权限矩阵：测试人员不能访问用户管理
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + testerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300));

        // 12. 未登录访问被拦截
        mockMvc.perform(get("/api/issues").param("projectId", "1").param("versionId", "1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100));
    }

    @Test
    void pmCanReadProjectsAndDeveloperCannot() throws Exception {
        String pmToken = login("shenshn");
        mockMvc.perform(get("/api/projects").header("Authorization", "Bearer " + pmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].pmName").value("沈书宁"));

        String developerToken = login("chenyr");
        mockMvc.perform(get("/api/projects").header("Authorization", "Bearer " + developerToken))
                .andExpect(status().isForbidden());
    }

    /**
     * 角色只来自团队：管理员来自团队 ADMIN，开发人员不能提工单，也不能因为“开发经理”身份跨团队提工单。
     */
    @Test
    void roleIsResolvedFromTeamMembership() throws Exception {
        String adminToken = login("gaowei");
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(6))
                .andExpect(jsonPath("$.data.records[5].roles[0].role").value("ADMIN"))
                .andExpect(jsonPath("$.data.records[5].roles[0].teamName").value("订单核心组"));

        String developerToken = login("chenyr");
        mockMvc.perform(post("/api/issues")
                        .header("Authorization", "Bearer " + developerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"projectId":1,"versionId":1,"title":"开发人员越权提交",
                                 "description":"开发人员不属于测试角色，应被拒绝。","confirmDuplicate":true}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300));

        String devMgrToken = login("zhaoqm");
        mockMvc.perform(post("/api/issues")
                        .header("Authorization", "Bearer " + devMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"projectId":1,"versionId":1,"title":"开发经理越权提交",
                                 "description":"开发经理不属于测试角色，应被拒绝。","confirmDuplicate":true}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300));
    }

    private String login(String username) throws Exception {
        String body = mockMvc.perform(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"bugflow2026"}
                                """.formatted(username)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode root = objectMapper.readTree(body);
        String token = root.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }
}
