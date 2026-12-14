package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.constraints.NotNull;

public record TransferRequest(
        @NotNull(message = ValidationMessage.Keys.REQUIRED)
        Long departmentId,
        @NotNull(message = ValidationMessage.Keys.REQUIRED)
        Integer raisePercent) {}
