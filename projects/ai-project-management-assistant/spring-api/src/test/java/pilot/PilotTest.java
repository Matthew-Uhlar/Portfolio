package pilot;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class PilotTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    String login(String account,String password) throws Exception {
        var response = mvc.perform(post("/api/auth/login").contentType("application/json")
            .content(mapper.writeValueAsString(java.util.Map.of("email",account+"@example.com","password",password))))
            .andExpect(status().isOk()).andReturn().getResponse();
        return "Bearer "+mapper.readTree(response.getContentAsString()).get("token").asText();
    }

    @Test void protectBoardAndRecordMoves() throws Exception {
        mvc.perform(get("/api/work-items/project/1")).andExpect(status().isUnauthorized());
        String token=login("member","Member123!");
        mvc.perform(post("/api/work-items").header("Authorization",token)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/work-items/401/status").header("Authorization",token)
            .contentType("application/json").content("{\"status\":\"Invalid\"}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/api/work-items/401/status").header("Authorization",token)
            .contentType("application/json").content("{\"status\":\"Review\"}")).andExpect(jsonPath("$.status").value("Review"));
        mvc.perform(get("/api/events").header("Authorization",token)).andExpect(jsonPath("$[0].actor").value("Eli Park"));
    }

    @Test void planWork() throws Exception {
        var token=login("admin","Admin123!");
        mvc.perform(post("/api/work-items").header("Authorization",token).contentType("application/json")
            .content("""
            {"title":"Inspect tile","description":"","priority":"High","storyPoints":3,"assignee":"Maya Reed"}
            """)).andExpect(jsonPath("$.status").value("Backlog"));
        mvc.perform(post("/api/ai/risk-review").header("Authorization",token)).andExpect(jsonPath("$.overallRisk").value("High"));
    }
}
