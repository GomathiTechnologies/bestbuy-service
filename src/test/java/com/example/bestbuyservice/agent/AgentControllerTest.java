package com.example.bestbuyservice.agent;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AgentControllerTest {
    @Test void validatesGoalAndReturnsAgentResponse() throws Exception {
        AgentService agent = mock(AgentService.class);
        when(agent.run("Ontario")).thenReturn(new AgentService.AgentResponse("Found a plan", "COMPLETE", 2, List.of()));
        var mvc = MockMvcBuilders.standaloneSetup(new AgentController(agent)).build();
        mvc.perform(post("/agent/chat").contentType(MediaType.APPLICATION_JSON).content("{\"goal\":\"Ontario\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.answer").value("Found a plan"))
                .andExpect(jsonPath("$.status").value("COMPLETE")).andExpect(jsonPath("$.iterationCount").value(2));
        mvc.perform(post("/agent/chat").contentType(MediaType.APPLICATION_JSON).content("{\"goal\":\"  \"}"))
                .andExpect(status().isBadRequest());
        verify(agent, times(1)).run(anyString());
    }
}
