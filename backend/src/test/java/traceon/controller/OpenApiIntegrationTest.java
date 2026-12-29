package traceon.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
class OpenApiIntegrationTest {
    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void exposesAllSevenOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Traceon API"))
                .andExpect(jsonPath("$.paths['/api/health'].get").exists())
                .andExpect(jsonPath("$.paths['/api/logs/analyze'].post").exists())
                .andExpect(jsonPath("$.paths['/api/logs/analyze/export/csv'].post").exists())
                .andExpect(jsonPath("$.paths['/api/logs/analyze/error-groups'].post").exists())
                .andExpect(jsonPath("$.paths['/api/logs/analyze/statistics'].post").exists())
                .andExpect(jsonPath("$.paths['/api/logs/history'].get").exists())
                .andExpect(jsonPath("$.paths['/api/logs/history/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/error']").doesNotExist());
    }

    @Test
    void documentsMultipartCsvAndStructuredErrors() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/logs/analyze'].post.requestBody.content['multipart/form-data']").exists())
                .andExpect(jsonPath("$.paths['/api/logs/analyze/export/csv'].post.responses['200'].content['text/csv']").exists())
                .andExpect(jsonPath("$.paths['/api/logs/analyze'].post.responses['413'].content['application/json']").exists())
                .andExpect(jsonPath("$.paths['/api/logs/history/{id}'].get.responses['404'].content['application/json']").exists())
                .andExpect(jsonPath("$.components.schemas.ApiError.properties.code").exists());
    }

    @Test
    void servesSwaggerUiAndConfiguration() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Swagger UI")));
        mockMvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/v3/api-docs"));
    }
}
