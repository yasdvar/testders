package az.iktex.organization.structure.testders.logging;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    private static final List<String> SENSITIVE = List.of(
            "password", "oldpassword", "newpassword",
            "refreshtoken", "accesstoken",
            "secret", "token", "pin", "authorization", "jwt"
    );

    @Pointcut("within(az.iktex.organization.structure.testders.controller..*)")
    public void controllerLayer() {}

    @Pointcut("within(az.iktex.organization.structure.testders.service..*)")
    public void serviceLayer() {}

    @Around("controllerLayer() || serviceLayer()")
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        boolean controller = signature.getDeclaringTypeName().contains(".controller.");
        String method = signature.getDeclaringType().getSimpleName() + "." + signature.getName();

        write(controller, "--> {} args={}", method, maskedArgs(signature, pjp.getArgs()));
        long start = System.currentTimeMillis();
        try {
            Object result = pjp.proceed();
            write(controller, "<-- {} ({} ms)", method, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable ex) {
            write(controller, "<x- {} ({} ms)\n{}: {}", method,
                    System.currentTimeMillis() - start,
                    ex.getClass().getSimpleName(), ex.getMessage());
            throw ex;
        }
    }

    private void write(boolean controller, String format, Object... args) {
        if (controller) {
            log.info(format, args);
        } else {
            log.debug(format, args);
        }
    }

    private String maskedArgs(MethodSignature signature, Object[] args) {
        String[] names = signature.getParameterNames();
        Object[] safe = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            boolean sensitive = (names != null && isSensitive(names[i])) || looksLikeToken(args[i]);
            safe[i] = sensitive ? "***" : args[i];
        }
        return Arrays.toString(safe);
    }

    private boolean isSensitive(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return SENSITIVE.stream().anyMatch(lower::contains);
    }

    private boolean looksLikeToken(Object value) {
        if (value instanceof String str) {
            return str.startsWith("eyJ") || str.startsWith("Bearer ");
        }
        return false;
    }
}