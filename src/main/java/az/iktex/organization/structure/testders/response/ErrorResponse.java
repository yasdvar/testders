package az.iktex.organization.structure.testders.response;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponse(
        int status,
        String code, // ERR-2000
        String message, // secilmis dilde
        Map<String, String> errors, // yalniz validasiyada dolu
        String traceId, // X-Trace-Id ile eyni
        LocalDateTime timestamp
) {}
