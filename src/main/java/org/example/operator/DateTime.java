package org.example.operator;

import lombok.Setter;
import org.example.util.MapperContext;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Setter
public class DateTime implements Operator<String> {

    private Operator<Long> from;
    private String pattern;
    private String zoneId;


    @Override
    public String execute(MapperContext context) {
        Long timeMs = from.execute(context);
        return Instant.ofEpochMilli(timeMs)
                .atZone(ZoneId.of(zoneId))
                .format(DateTimeFormatter.ofPattern(pattern));
    }

}
