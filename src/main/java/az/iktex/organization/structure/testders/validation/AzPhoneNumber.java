package az.iktex.organization.structure.testders.validation;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = AzPhoneNumberValidator.class)
@Target({ElementType.METHOD, ElementType.FIELD, ElementType.ANNOTATION_TYPE,
        ElementType.CONSTRUCTOR, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(value = RetentionPolicy.RUNTIME)
public @interface AzPhoneNumber {
    String message() default ValidationMessage.Keys.AZ_PHONE;
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
