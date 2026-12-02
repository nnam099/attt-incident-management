package com.attt.incident.dto;

import com.attt.incident.util.IncidentTime;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

/** Allows older clients to send an incident time in the SOC business zone. */
public class IncidentTimestampDeserializer extends JsonDeserializer<OffsetDateTime> {
    @Override
    public OffsetDateTime deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = parser.getValueAsString();
        if (value == null) {
            return (OffsetDateTime) context.handleUnexpectedToken(OffsetDateTime.class, parser);
        }
        try {
            return OffsetDateTime.parse(value);
        } catch (DateTimeParseException withoutOffset) {
            try {
                return IncidentTime.offset(LocalDateTime.parse(value));
            } catch (DateTimeParseException invalid) {
                return (OffsetDateTime) context.handleWeirdStringValue(OffsetDateTime.class, value,
                        "Thời điểm không đúng định dạng ISO-8601");
            }
        }
    }
}
