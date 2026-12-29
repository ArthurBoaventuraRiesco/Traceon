package traceon.service;

import org.junit.jupiter.api.Test;
import traceon.analyzer.LogAnalyzer;
import traceon.exception.InvalidLogContentException;
import traceon.exception.InvalidLogFileException;
import traceon.exception.LogFileTooLargeException;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class LogFileSecurityTest {
    private final LogFileService service = new LogFileService(new LogAnalyzer());

    @Test
    void rejectsOversizedStreamWithoutReadingRemainder() {
        var input = new ByteArrayInputStream(new byte[1024 * 1024 + 20]);
        assertThrows(LogFileTooLargeException.class, () -> service.analyze("test.log", input));
        assertEquals(19, input.available());
    }

    @Test
    void acceptsExactByteLimit() throws Exception {
        assertTrue(service.analyze("test.log", stream("\n".repeat(1024 * 1024))).isEmpty());
    }

    @Test
    void rejectsBinaryControlCharacters() {
        assertThrows(InvalidLogContentException.class, () -> service.analyze("test.log", new ByteArrayInputStream(new byte[]{65, 0, 66})));
    }

    @Test
    void rejectsExcessivelyLongLine() {
        assertThrows(InvalidLogContentException.class, () -> service.analyze("test.log", stream("x".repeat(32769))));
    }

    @Test
    void acceptsLineAtLimitAndNormalWhitespace() throws Exception {
        assertTrue(service.analyze("test.txt", stream("x".repeat(32768) + "\r\n\t\n")).isEmpty());
    }

    @Test
    void rejectsPathLikeFileNames() {
        assertThrows(InvalidLogFileException.class, () -> service.analyze("../test.log", stream("")));
        assertThrows(InvalidLogFileException.class, () -> service.analyze("dir\\test.log", stream("")));
    }

    private ByteArrayInputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
