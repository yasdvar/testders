package az.iktex.organization.structure.testders.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ValidationMessage {
    REQUIRED(Keys.REQUIRED),
    SIZE_MAX(Keys.SIZE_MAX),
    EMAIL(Keys.EMAIL),
    AZ_PHONE(Keys.AZ_PHONE),
    NOT_NEGATIVE(Keys.NOT_NEGATIVE),
    DIGITS(Keys.DIGITS),
    PAST_OR_PRESENT(Keys.PAST_OR_PRESENT),
    SERIAL_NUMBER_PATTERN(Keys.SERIAL_NUMBER_PATTERN),
    POSITIVE(Keys.POSITIVE),
    MIN(Keys.MIN),
    MAX(Keys.MAX),
    AZ_PHONE_NUMBER(Keys.AZ_PHONE_NUMBER),
    SIZE_RANGE(Keys.SIZE_RANGE),
    USERNAME_PATTERN(Keys.USERNAME_PATTERN),
    PASSWORD_STRONG(Keys.PASSWORD_STRONG);
    // ... MIN, MAX, POSITIVE, NOT_NEGATIVE, DIGITS, PAST_OR_PRESENT, SERIAL_NUMBER_PATTERN


    private final String key;


    public static final class Keys {
        public static final String REQUIRED = "{validation.required}";
        public static final String SIZE_MAX = "{validation.size.max}";
        public static final String EMAIL = "{validation.email}";
        public static final String AZ_PHONE = "{validation.phone.az}";
        public static final String PAST_OR_PRESENT = "{validation.pastOrPresent}";
        public static final String SERIAL_NUMBER_PATTERN = "{validation.serialNumberPattern}";
        public static final String DIGITS = "{validation.digits}";
        public static final String POSITIVE = "{validation.positive}";
        public static final String NOT_NEGATIVE = "{validation.notNegative}";
        public static final String MIN = "{validation.min}";
        public static final String MAX = "{validation.max}";
        public static final String AZ_PHONE_NUMBER = "{validation.azPhoneNumber}";
        public static final String SIZE_RANGE = "{validation.size.range}";
        public static final String USERNAME_PATTERN = "{validation.username.pattern}";
        public static final String PASSWORD_STRONG = "{validation.password.strong}";
    private Keys(){}
    }

}
