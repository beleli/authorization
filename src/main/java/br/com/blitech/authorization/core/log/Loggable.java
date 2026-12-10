package br.com.blitech.authorization.core.log;

import br.com.blitech.authorization.api.utlis.ObjectMapperProvider;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.time.temporal.Temporal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public interface Loggable {
    int MASK_MAX_LENGTH = 5;

    default String toLog() {
        return formatLog(this, getProperties(this, item -> toLog(item, Loggable::toLog)));
    }

    default String toJsonLog() {
        try {
            return ObjectMapperProvider.INSTANCE.writeValueAsString(getJsonProperties(this));
        } catch (Exception e) {
            throw new RuntimeException("Error serializing object to JSON log", e);
        }
    }

    private String toLog(Object obj, Function<Loggable, String> fn) {
        return obj instanceof Loggable loggable ? fn.apply(loggable) : Objects.toString(obj, "null");
    }

    @NotNull
    private Map<String, Object> getProperties(@NotNull Object obj, Function<Object, Object> logFunction) {
        Map<String, Object> propertiesMap = new HashMap<>();
        for (Field field : obj.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            try {
                Object value = field.get(obj);
                if (value instanceof Collection<?>) {
                    propertiesMap.put(field.getName(), ((Collection<?>) value).stream()
                        .map(logFunction)
                        .collect(Collectors.toList()));
                } else if (field.isAnnotationPresent(MaskProperty.class)) {
                    MaskProperty maskProperty = field.getAnnotation(MaskProperty.class);
                    propertiesMap.put(field.getName(), applyMask(Objects.toString(value, ""), maskProperty.format()));
                } else if (value instanceof Loggable) {
                    propertiesMap.put(field.getName(), logFunction.apply(value));
                } else {
                    propertiesMap.put(field.getName(), (value instanceof Temporal) ? value.toString() : value);
                }
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Unable to access field " + field.getName(), e);
            }
        }
        return propertiesMap;
    }

    private Map<String, Object> getJsonProperties(Object obj) {
        return getProperties(obj, item -> item instanceof Loggable loggable
            ? getJsonProperties(loggable)
            : Objects.toString(item, "null"));
    }

    @NotNull
    private String formatLog(@NotNull Object obj, @NotNull Map<String, Object> properties) {
        return obj.getClass().getSimpleName() + properties.entrySet().stream()
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .collect(Collectors.joining(", ", "(", ")"));
    }

    private String applyMask(String value, LogMaskFormat format) {
        if (value == null) return null;
        return switch (format) {
            case CPF -> maskCPF(value);
            case ADDRESS -> maskAfter(value, 5);
            case EMAIL -> maskEmail(value);
            case NAME -> maskName(value);
            default -> maskAll(value);
        };
    }

    @NotNull
    private String maskAll(@NotNull String value) {
        return "*".repeat(Math.min(value.length(), MASK_MAX_LENGTH));
    }

    @NotNull
    private String maskCPF(@NotNull String value) {
        if (value.length() < 5) {
            return maskAll(value);
        }
        return value.substring(0, 3) + "*".repeat(MASK_MAX_LENGTH) + value.substring(value.length() - 2);
    }

    @NotNull
    @Contract(pure = true)
    private String maskEmail(@NotNull String value) {
        return value.replaceAll("(?<=.)[^@](?=[^@]*?@)|(?:(?<=@.)|(?!^)\\G(?=[^@]*$)).(?=.*\\.)", "*");
    }

    @NotNull
    private String maskAfter(@NotNull String value, int lastDigit) {
        if (value.length() <= lastDigit) {
            return "*".repeat(value.length());
        }
        int endIndex = Math.min(value.length(), lastDigit + MASK_MAX_LENGTH);
        return value.substring(0, lastDigit) + "*".repeat(endIndex - lastDigit);
    }

    private String maskName(@NotNull String value) {
        return Arrays.stream(value.split(" "))
            .map(part -> maskAfter(part, 2))
            .collect(Collectors.joining(" "));
    }

    enum LogMaskFormat {
        DEFAULT, CPF, ADDRESS, EMAIL, NAME
    }

    @Target({ElementType.FIELD, ElementType.METHOD})
    @Retention(RetentionPolicy.RUNTIME)
    @interface MaskProperty {
        LogMaskFormat format() default LogMaskFormat.DEFAULT;
    }
}