package com.kernel.common;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.NumberDeserializers;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import java.io.IOException;
import java.math.BigDecimal;
import org.springframework.boot.jackson.JsonComponent;

/**
 * Refuses numbers such as 1e1000000 in any JSON request. They are a few characters to send, but adding or rounding
 * one makes the server work with a million digits. Spring Boot uses this for every BigDecimal, so no endpoint has to
 * remember to check.
 */
@JsonComponent
public class SafeBigDecimalDeserializer extends StdScalarDeserializer<BigDecimal> {

    /** Most digits allowed after the point, and most zeros allowed on the end. Real amounts need far fewer. */
    static final int MAX_SCALE = 40;

    public SafeBigDecimalDeserializer() {
        super(BigDecimal.class);
    }

    @Override
    public BigDecimal deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        BigDecimal value = NumberDeserializers.BigDecimalDeserializer.instance.deserialize(parser, context);
        if (value != null && (value.scale() > MAX_SCALE || value.scale() < -MAX_SCALE)) {
            return (BigDecimal) context.handleWeirdNumberValue(BigDecimal.class, value.scale(), "number is out of range");
        }
        return value;
    }
}
