package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.enums.Gender;
import az.iktex.organization.structure.testders.enums.ValidationMessage;
import az.iktex.organization.structure.testders.response.PassportResponse;
import jakarta.validation.constraints.*;

public record StudentRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 50, message = ValidationMessage.Keys.SIZE_MAX)
        String name,
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 50, message = ValidationMessage.Keys.SIZE_MAX)
        String surname,
        @NotNull(message = ValidationMessage.Keys.REQUIRED)
        @Max(value = 120, message = ValidationMessage.Keys.MAX)
        @Min(value = 1, message = ValidationMessage.Keys.MIN)
        Integer age) {
}
