package traceon.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import traceon.exception.GlobalExceptionHandler;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class ApiErrorIntegrationTest {

    private static final String ANALYZE = "/api/logs/analyze";
    private static final String HISTORY = "/api/logs/history";

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void rejectsUnsupportedFileWithStructuredError() throws Exception {
        mockMvc.perform(multipart(ANALYZE).file(file("synthetic.csv")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_FILE_TYPE"))
                .andExpect(jsonPath("$.message").value("Expected a .log or .txt file."))
                .andExpect(jsonPath("$.path").value(ANALYZE));
    }

    @Test
    void returnsJsonErrorEvenWhenCsvIsRequested() throws Exception {
        mockMvc.perform(multipart(ANALYZE + "/export/csv").file(file("synthetic.csv"))
                        .accept("text/csv"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_FILE_TYPE"));
    }

    @Test
    void rejectsInvalidUtf8() throws Exception {
        var file = new MockMultipartFile("file", "synthetic.log", "text/plain", new byte[]{(byte) 0xff});
        mockMvc.perform(multipart(ANALYZE + "/statistics").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ENCODING"));
    }

    @Test
    void rejectsMissingFile() throws Exception {
        mockMvc.perform(multipart(ANALYZE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_FILE"));
    }

    @Test
    void rejectsInvalidSeverityWithoutEchoingInput() throws Exception {
        mockMvc.perform(multipart(ANALYZE).file(file("synthetic.log")).queryParam("level", "synthetic-secret"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("The level must be DEBUG, INFO, WARN or ERROR."))
                .andExpect(content().string(not(containsString("synthetic-secret"))));
    }

    @Test
    void rejectsMalformedHistoryId() throws Exception {
        mockMvc.perform(get(HISTORY + "/invalid-id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").value("Expected a valid UUID."));
    }

    @Test
    void returnsNotFoundForUnknownHistoryId() throws Exception {
        mockMvc.perform(get(HISTORY + "/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("ANALYSIS_NOT_FOUND"));
    }

    @Test
    void preservesMethodNotAllowedStatusAndHeaders() throws Exception {
        mockMvc.perform(get(ANALYZE))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void rejectsUnsupportedMediaType() throws Exception {
        mockMvc.perform(post(ANALYZE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void returnsStructuredErrorForUnknownRoute() throws Exception {
        mockMvc.perform(get("/api/unknown-route"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void unexpectedErrorsDoNotExposeInternalDetails() throws Exception {
        var failingMvc = MockMvcBuilders.standaloneSetup(new FailingController())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        failingMvc.perform(get("/test/failure"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred."))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(content().string(not(containsString("synthetic-internal-secret"))));
    }

    private MockMultipartFile file(String name) {
        return new MockMultipartFile("file", name, "text/plain",
                "2026-12-01 08:00:00 INFO Started".getBytes(StandardCharsets.UTF_8));
    }

    @RestController
    class FailingController {
        @GetMapping("/test/failure")
        public String fail() {
            throw new IllegalStateException("synthetic-internal-secret");
        }
    }
}
