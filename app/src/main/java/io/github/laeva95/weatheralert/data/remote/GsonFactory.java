package io.github.laeva95.weatheralert.data.remote;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonParseException;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.Function;

/** Gson은 java.time을 모르므로, 서버의 ISO 문자열("2026-12-11" 등)을 바꾸는 방법을 알려 준다. */
public final class GsonFactory {

    private GsonFactory() {
    }

    public static Gson create() {
        return new GsonBuilder()
                .registerTypeAdapter(LocalDate.class, parser(LocalDate::parse))
                .registerTypeAdapter(LocalTime.class, parser(LocalTime::parse))
                .registerTypeAdapter(LocalDateTime.class, parser(LocalDateTime::parse))
                .create();
    }

    private static <T> JsonDeserializer<T> parser(Function<String, T> parse) {
        return (json, type, context) -> {
            try {
                return parse.apply(json.getAsString());
            } catch (DateTimeException e) {
                throw new JsonParseException("날짜/시각을 해석할 수 없습니다.", e);
            }
        };
    }
}
