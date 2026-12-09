package com.codearena;

import com.codearena.judge.JudgeEngine;
import com.codearena.judge.JudgeOutcome;
import com.codearena.model.entity.TestCase;
import com.codearena.model.enums.Language;
import com.codearena.model.enums.Verdict;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CodeArenaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JudgeEngine judgeEngine;

    @Test
    void publicEndpointsAndSeededProblemsWork() throws Exception {
        mockMvc.perform(get("/api/problems"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/languages"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/contests"))
                .andExpect(status().isOk());
    }

    @Test
    void rbacEnforcesAdminBoundary() throws Exception {
        String coderToken = loginAndGetToken("coder", "coder123");
        String adminToken = loginAndGetToken("admin", "admin123");

        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + coderToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void judgeEvaluatesJavaPythonAndNodeCorrectly() {
        TestCase tc = new TestCase();
        tc.setInputData("4 9\n2 7 11 15");
        tc.setExpectedOutput("0 1");
        tc.setSample(true);
        tc.setOrderIndex(1);

        String javaOk = """
                import java.util.*;
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("0 1");
                    }
                }
                """;
        JudgeOutcome javaOut = judgeEngine.evaluate(Language.JAVA, javaOk, List.of(tc), 3000, 256, true);
        assertThat(javaOut.verdict()).isEqualTo(Verdict.ACCEPTED);

        JudgeOutcome javaWrong = judgeEngine.evaluate(Language.JAVA, """
                public class Main { public static void main(String[] a) { System.out.println("9 9"); } }
                """, List.of(tc), 3000, 256, true);
        assertThat(javaWrong.verdict()).isEqualTo(Verdict.WRONG_ANSWER);

        JudgeOutcome javaCompileErr = judgeEngine.evaluate(Language.JAVA, "public class Main { broken }", List.of(tc), 3000, 256, true);
        assertThat(javaCompileErr.verdict()).isEqualTo(Verdict.COMPILATION_ERROR);

        JudgeOutcome pyOut = judgeEngine.evaluate(Language.PYTHON, "print('0 1')", List.of(tc), 3000, 256, true);
        assertThat(pyOut.verdict()).isEqualTo(Verdict.ACCEPTED);

        JudgeOutcome nodeOut = judgeEngine.evaluate(Language.NODEJS, "console.log('0 1')", List.of(tc), 3000, 256, true);
        assertThat(nodeOut.verdict()).isEqualTo(Verdict.ACCEPTED);
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(java.util.Map.of("username", username, "password", password));
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
