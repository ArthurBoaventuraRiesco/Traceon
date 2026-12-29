package traceon.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LogAnalysisControllerTest {

    private static final String ROUTE = "/api/logs/analyze";

    @Autowired
    private WebApplicationContext applicationContext;

    @LocalServerPort
    private int port;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();
    }

    @Test
    void downloadsFilteredCsvWithUtf8AndAttachmentHeaders() throws Exception {
        var file = new MockMultipartFile("file", "application.log", "text/plain", """
                2026-12-01 08:00:00 INFO Connection started
                2026-12-01 08:01:00 ERROR Falha de conexão, "timeout"
                invalid line
                2026-12-01 08:02:00 ERROR Other failure
                """.getBytes(StandardCharsets.UTF_8));
        var expected = "timestamp,level,message\r\n"
                + "2026-12-01T08:01:00,ERROR,\"Falha de conexão, \"\"timeout\"\"\"\r\n";

        mockMvc.perform(multipart(ROUTE + "/export/csv").file(file)
                        .queryParam("level", "ERROR").queryParam("keyword", "CONEXÃO"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=traceon-report.csv"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().bytes(expected.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void exportsAllValidRecordsWithoutFilters() throws Exception {
        var file = new MockMultipartFile("file", "application.txt", "text/plain", """
                2026-12-01 08:00:00 INFO Started
                invalid line
                2026-12-01 08:01:00 ERROR =1+1
                """.getBytes(StandardCharsets.UTF_8));
        var expected = "timestamp,level,message\r\n"
                + "2026-12-01T08:00:00,INFO,\"Started\"\r\n"
                + "2026-12-01T08:01:00,ERROR,\"'=1+1\"\r\n";

        mockMvc.perform(multipart(ROUTE + "/export/csv").file(file))
                .andExpect(status().isOk())
                .andExpect(content().bytes(expected.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void returnsHeaderOnlyWhenNoRecordsMatch() throws Exception {
        var file = new MockMultipartFile("file", "application.log", "text/plain",
                "2026-12-01 08:00:00 INFO Started".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart(ROUTE + "/export/csv").file(file).queryParam("level", "ERROR"))
                .andExpect(status().isOk())
                .andExpect(content().bytes("timestamp,level,message\r\n".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void rejectsInvalidExtensionForCsvExport() throws Exception {
        var file = new MockMultipartFile("file", "application.csv", "text/plain", new byte[0]);
        mockMvc.perform(multipart(ROUTE + "/export/csv").file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidUtf8ForCsvExport() throws Exception {
        var file = new MockMultipartFile("file", "application.log", "text/plain", new byte[]{(byte) 0xFF});
        mockMvc.perform(multipart(ROUTE + "/export/csv").file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresFileForCsvExport() throws Exception {
        mockMvc.perform(multipart(ROUTE + "/export/csv"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidLevelForCsvExport() throws Exception {
        var file = new MockMultipartFile("file", "application.log", "text/plain", new byte[0]);
        mockMvc.perform(multipart(ROUTE + "/export/csv").file(file).queryParam("level", "INVALID"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsStatisticsForValidEntriesOnly() throws Exception {
        var file = new MockMultipartFile("file", "application.log", "text/plain", """
                2026-12-01 08:00:00 INFO Started
                invalid line
                2026-12-01 08:01:00 WARN Slow request
                2026-12-01 08:02:00 ERROR Request failed
                2026-12-01 08:03:00 DEBUG Processing
                """.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(ROUTE + "/statistics").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLogs").value(4))
                .andExpect(jsonPath("$.infoCount").value(1))
                .andExpect(jsonPath("$.warnCount").value(1))
                .andExpect(jsonPath("$.errorCount").value(1))
                .andExpect(jsonPath("$.debugCount").value(1))
                .andExpect(jsonPath("$.errorPercentage").value(25.0));
    }

    @Test
    void returnsZeroStatisticsWhenNoEntriesCanBeParsed() throws Exception {
        var file = new MockMultipartFile("file", "application.txt", "text/plain",
                "invalid line".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(ROUTE + "/statistics").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLogs").value(0))
                .andExpect(jsonPath("$.infoCount").value(0))
                .andExpect(jsonPath("$.warnCount").value(0))
                .andExpect(jsonPath("$.errorCount").value(0))
                .andExpect(jsonPath("$.debugCount").value(0))
                .andExpect(jsonPath("$.errorPercentage").value(0.0));
    }

    @Test
    void rejectsUnsupportedFileForStatistics() throws Exception {
        var file = new MockMultipartFile("file", "application.csv", "text/plain", new byte[0]);
        mockMvc.perform(multipart(ROUTE + "/statistics").file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresFileForStatistics() throws Exception {
        mockMvc.perform(multipart(ROUTE + "/statistics"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsValidEntriesInOrder() throws Exception {
        var file = new MockMultipartFile("file", "application.log", "text/plain", """
                2026-12-01 08:00:00 INFO Aplicação iniciada
                linha fora do formato
                2026-12-01 08:01:00 ERROR Falha ao carregar o catálogo
                """.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(ROUTE).file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].timestamp").value("2026-12-01T08:00:00"))
                .andExpect(jsonPath("$[0].level").value("INFO"))
                .andExpect(jsonPath("$[0].message").value("Aplicação iniciada"))
                .andExpect(jsonPath("$[1].level").value("ERROR"))
                .andExpect(jsonPath("$[1].message").value("Falha ao carregar o catálogo"));
    }

    @Test
    void groupsErrorsIgnoringCaseAndWhitespaceAndOrdersByCount() throws Exception {
        var file = new MockMultipartFile("file", "application.log", "text/plain", """
                2026-12-01 08:00:00 ERROR Falha 500
                2026-12-01 08:01:00 ERROR Falha 404
                2026-12-01 08:02:00 INFO Falha 500
                2026-12-01 08:03:00 ERROR FALHA   404
                2026-12-01 08:04:00 ERROR Falha 503
                linha fora do formato
                """.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(ROUTE + "/error-groups").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].message").value("Falha 404"))
                .andExpect(jsonPath("$[0].count").value(2))
                .andExpect(jsonPath("$[1].message").value("Falha 500"))
                .andExpect(jsonPath("$[1].count").value(1))
                .andExpect(jsonPath("$[2].message").value("Falha 503"));
    }

    @Test
    void returnsNoGroupsWhenTheLogHasNoErrors() throws Exception {
        var file = new MockMultipartFile("file", "application.txt", "text/plain",
                "2026-12-01 08:00:00 INFO Aplicação iniciada".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(ROUTE + "/error-groups").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void filtersByLevelAndPreservesOrder() throws Exception {
        var file = new MockMultipartFile("file", "application.log", "text/plain", """
                2026-12-01 08:00:00 ERROR Primeira falha
                2026-12-01 08:01:00 INFO Aplicação iniciada
                2026-12-01 08:02:00 ERROR Segunda falha
                """.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(ROUTE).file(file).queryParam("level", "ERROR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].message").value("Primeira falha"))
                .andExpect(jsonPath("$[1].message").value("Segunda falha"));
    }

    @Test
    void returnsAnEmptyListWhenNoEntryMatchesTheLevel() throws Exception {
        var file = new MockMultipartFile("file", "application.txt", "text/plain",
                "2026-12-01 08:00:00 INFO Aplicação iniciada".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(ROUTE).file(file).queryParam("level", "WARN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rejectsAnUnknownLevel() throws Exception {
        var file = new MockMultipartFile("file", "application.log", "text/plain", new byte[0]);

        mockMvc.perform(multipart(ROUTE).file(file).queryParam("level", "FATAL"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchesMessageFragmentsIgnoringCaseAndOuterSpaces() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(searchableLog()).queryParam("keyword", "  CATÁLOGO  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].level").value("INFO"))
                .andExpect(jsonPath("$[1].level").value("ERROR"));
    }

    @Test
    void requiresBothFiltersToMatch() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(searchableLog())
                        .queryParam("keyword", "catálogo").queryParam("level", "ERROR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].message").value("Falha ao carregar o catálogo"));
    }

    @Test
    void treatsBlankKeywordsAsAbsent() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(searchableLog())
                        .queryParam("keyword", "  ").queryParam("level", "ERROR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void searchesOnlyTheMessageAndReturnsAnEmptyListWithoutMatches() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(searchableLog()).queryParam("keyword", "ERROR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private MockMultipartFile searchableLog() {
        return new MockMultipartFile("file", "application.log", "text/plain", """
                2026-12-01 08:00:00 INFO Catálogo inicializado
                2026-12-01 08:01:00 ERROR Falha ao carregar o catálogo
                2026-12-01 08:02:00 ERROR Falha de conexão
                """.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void returnsAnEmptyListForAnEmptyFile() throws Exception {
        var file = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);

        mockMvc.perform(multipart(ROUTE).file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rejectsRequestsWithoutAFile() throws Exception {
        mockMvc.perform(multipart(ROUTE))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsUnsupportedFileExtensions() throws Exception {
        var file = new MockMultipartFile("file", "application.csv", "text/csv", new byte[0]);

        mockMvc.perform(multipart(ROUTE).file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidUtf8() throws Exception {
        var file = new MockMultipartFile("file", "invalid.log", "text/plain", new byte[] {(byte) 0xFF});

        mockMvc.perform(multipart(ROUTE).file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsFilesLargerThanOneMegabyte() throws Exception {
        var boundary = "traceon-test-boundary";
        var header = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"oversized.log\"\r\n"
                + "Content-Type: text/plain\r\n\r\n";
        var footer = "\r\n--" + boundary + "--\r\n";
        var body = HttpRequest.BodyPublishers.ofByteArrays(List.of(
                header.getBytes(StandardCharsets.US_ASCII),
                new byte[1024 * 1024 + 1],
                footer.getBytes(StandardCharsets.US_ASCII)
        ));
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + ROUTE))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(body)
                .build();

        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(413, response.statusCode());
            assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
            assertTrue(response.body().contains("FILE_TOO_LARGE"));
        }
    }
}
