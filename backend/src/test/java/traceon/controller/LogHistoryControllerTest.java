package traceon.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import traceon.service.LogAnalysisHistoryService;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class LogHistoryControllerTest {

    private static final String ANALYZE = "/api/logs/analyze";
    private static final String HISTORY = "/api/logs/history";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private LogAnalysisHistoryService history;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void operationHistoryContainsOnlyFullFileStatisticsInNewestFirstOrder() throws Exception {
        int previousSize = history.findAll().size();
        mockMvc.perform(multipart(ANALYZE).file(validFile()).queryParam("level", "ERROR"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(multipart(ANALYZE + "/error-groups").file(validFile()))
                .andExpect(status().isOk());
        mockMvc.perform(multipart(ANALYZE + "/statistics").file(validFile()))
                .andExpect(status().isOk());
        mockMvc.perform(multipart(ANALYZE + "/export/csv").file(validFile()))
                .andExpect(status().isOk());

        var latest = history.findAll().getFirst();
        mockMvc.perform(get(HISTORY))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.length()").value(previousSize + 4))
                .andExpect(jsonPath("$[0].id").value(latest.id().toString()))
                .andExpect(jsonPath("$[0].analyzedAt").exists())
                .andExpect(jsonPath("$[0].operation").value("CSV_EXPORT"))
                .andExpect(jsonPath("$[1].operation").value("STATISTICS"))
                .andExpect(jsonPath("$[2].operation").value("ERROR_GROUPS"))
                .andExpect(jsonPath("$[3].operation").value("RECORDS"))
                .andExpect(jsonPath("$[3].statistics.totalLogs").value(2))
                .andExpect(jsonPath("$[3].statistics.infoCount").value(1))
                .andExpect(jsonPath("$[3].statistics.errorCount").value(1))
                .andExpect(jsonPath("$[3].statistics.errorPercentage").value(50.0))
                .andExpect(jsonPath("$[0].fileName").doesNotExist())
                .andExpect(jsonPath("$[0].message").doesNotExist());

        mockMvc.perform(get(HISTORY + "/" + latest.id()))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.id").value(latest.id().toString()))
                .andExpect(jsonPath("$.statistics.totalLogs").value(2));
        assertEquals(previousSize + 4, history.findAll().size());
    }

    @Test
    void failedRequestsDoNotCreateHistory() throws Exception {
        var before = history.findAll();
        var invalid = new MockMultipartFile("file", "invalid.csv", "text/plain", new byte[0]);
        var malformed = new MockMultipartFile("file", "invalid.log", "text/plain", new byte[]{(byte) 0xff});
        mockMvc.perform(multipart(ANALYZE).file(invalid)).andExpect(status().isBadRequest());
        mockMvc.perform(multipart(ANALYZE + "/statistics").file(malformed)).andExpect(status().isBadRequest());
        mockMvc.perform(multipart(ANALYZE + "/export/csv")).andExpect(status().isBadRequest());
        mockMvc.perform(multipart(ANALYZE).file(validFile()).queryParam("level", "INVALID"))
                .andExpect(status().isBadRequest());
        assertEquals(before, history.findAll());
    }

    @Test
    void validUploadWithoutRecognizedRecordsCreatesZeroSummary() throws Exception {
        int previousSize = history.findAll().size();
        var file = new MockMultipartFile("file", "invalid-lines.txt", "text/plain",
                "not a log entry".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart(ANALYZE + "/statistics").file(file)).andExpect(status().isOk());
        mockMvc.perform(get(HISTORY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(previousSize + 1))
                .andExpect(jsonPath("$[0].statistics.totalLogs").value(0))
                .andExpect(jsonPath("$[0].statistics.errorPercentage").value(0.0));
    }

    @Test
    void unknownIdReturnsNotFound() throws Exception {
        mockMvc.perform(get(HISTORY + "/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void malformedIdReturnsBadRequest() throws Exception {
        mockMvc.perform(get(HISTORY + "/invalid-id"))
                .andExpect(status().isBadRequest());
    }

    private MockMultipartFile validFile() {
        return new MockMultipartFile("file", "synthetic.log", "text/plain", """
                2026-12-01 08:00:00 INFO Started
                2026-12-01 08:01:00 ERROR Synthetic failure
                """.getBytes(StandardCharsets.UTF_8));
    }
}
