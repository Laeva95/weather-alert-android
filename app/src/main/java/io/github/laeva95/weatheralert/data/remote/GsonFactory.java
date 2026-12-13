package io.github.laeva95.weatheralert.data.remote;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

import java.lang.reflect.Type;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.Function;

/** Gson은 java.time을 모르므로, 서버의 ISO 문자열("2026-12-11", "07:00" 등)과 서로 바꾸는 방법을 알려 준다. */
public final class GsonFactory {

    private GsonFactory() {
    }

    public static Gson create() {
        return new GsonBuilder()
                .registerTypeAdapter(LocalDate.class, new IsoText<>(LocalDate::parse))
                .registerTypeAdapter(LocalTime.class, new IsoText<>(LocalTime::parse))
                .registerTypeAdapter(LocalDateTime.class, new IsoText<>(LocalDateTime::parse))
                .create();
    }

    /** java.time 객체의 toString()은 ISO 형식이라 보낼 때는 그대로 쓴다. */
    private static final class IsoText<T> implements JsonSerializer<T>, JsonDeserializer<T> {

        private final Function<String, T> parse;

        IsoText(Function<String, T> parse) {
            this.parse = parse;
        }

        @Override
        public JsonElement serialize(T value, Type type, JsonSerializationContext context) {
            return new JsonPrimitive(value.toString());
        }

        @Override
        public T deserialize(JsonElement json, Type type, JsonDeserializationContext context) {
            try {
                return parse.apply(json.getAsString());
            } catch (DateTimeException e) {
                throw new JsonParseException("날짜/시각을 해석할 수 없습니다.", e);
            }
        }
    }
}
