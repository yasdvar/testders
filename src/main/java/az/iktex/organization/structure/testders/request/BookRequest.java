package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record BookRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 150, message = ValidationMessage.Keys.SIZE_MAX)
        String title,
        @NotNull(message = ValidationMessage.Keys.REQUIRED)
        @Positive(message = ValidationMessage.Keys.POSITIVE)
        @Digits(integer=6, fraction=2,message = ValidationMessage.Keys.DIGITS)
        BigDecimal price,
        @NotNull(message = ValidationMessage.Keys.REQUIRED)
        @Positive(message = ValidationMessage.Keys.POSITIVE)
        Integer pageCount) {
}
