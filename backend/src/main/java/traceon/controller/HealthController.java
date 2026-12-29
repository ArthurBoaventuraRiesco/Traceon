package traceon.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Health")
@RestController
public class HealthController {

    @Operation(summary = "Check API health", description = "Returns the API availability message.")
    @ApiResponse(responseCode = "200", description = "API is running",
            content = @Content(mediaType = "text/plain", schema = @Schema(type = "string")))
    @GetMapping("/api/health")
    public String health() {
        return "Traceon API is running!";
    }
}