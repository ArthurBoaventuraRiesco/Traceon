package traceon.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class ApiSecurityIntegrationTest {
    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void rejectsBinaryTextWithStructuredError() throws Exception {
        var file = new MockMultipartFile("file", "synthetic.log", "text/plain", new byte[]{65, 0, 66});
        mockMvc.perform(multipart("/api/logs/analyze").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_LOG_CONTENT"));
    }

    @Test
    void enforcesServiceByteLimitEvenWithoutMultipartSizeEnforcement() throws Exception {
        var file = new MockMultipartFile("file", "synthetic.log", "text/plain", new byte[1024 * 1024 + 1]);
        mockMvc.perform(multipart("/api/logs/analyze").file(file))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"));
    }

    @Test
    void preventsCachingAndContentSniffing() throws Exception {
        var file = new MockMultipartFile("file", "synthetic.log", "text/plain", new byte[0]);
        mockMvc.perform(multipart("/api/logs/analyze").file(file))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        mockMvc.perform(get("/api/logs/history"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
