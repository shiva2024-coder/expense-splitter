package com.expensesplitter.logging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Logs method inputs and outputs for application-layer components using Log4j2.
 * <p>
 * Intercepts controllers, services, repositories, and transformers to record
 * arguments before invocation and return values after successful completion.
 */
@Aspect
@Component
public class MethodInvocationLoggingAspect {

    private static final Logger LOGGER = LogManager.getLogger(MethodInvocationLoggingAspect.class);

    private final ObjectMapper objectMapper;
    private final boolean enabled;

    public MethodInvocationLoggingAspect(ObjectMapper objectMapper,
                                         @Value("${app.logging.method-invocation.enabled:true}") boolean enabled) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
    }

    @Pointcut("within(com.expensesplitter.controller..*)"
            + " || within(com.expensesplitter.service..*)"
            + " || within(com.expensesplitter.repository..*)"
            + " || within(com.expensesplitter.transformer..*)")
    void applicationLayer() {
        // Pointcut declaration for application-layer method interception.
    }

    @Around("applicationLayer()")
    public Object logMethodInvocation(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!enabled) {
            return joinPoint.proceed();
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String className = signature.getDeclaringType().getSimpleName();
        String methodName = signature.getName();
        String invocation = className + "." + methodName;

        LOGGER.info("INPUT -> {} args={}", invocation, formatArguments(joinPoint.getArgs()));

        try {
            Object result = joinPoint.proceed();
            LOGGER.info("OUTPUT -> {} result={}", invocation, formatValue(result));
            return result;
        } catch (Throwable throwable) {
            LOGGER.error("EXCEPTION -> {} message={}", invocation, throwable.getMessage(), throwable);
            throw throwable;
        }
    }

    private String formatArguments(Object[] arguments) {
        if (arguments == null || arguments.length == 0) {
            return "[]";
        }
        return Arrays.stream(arguments)
                .map(this::formatValue)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private String formatValue(Object value) {
        if (value == null) {
            return "null";
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            return String.valueOf(value);
        }
    }
}
