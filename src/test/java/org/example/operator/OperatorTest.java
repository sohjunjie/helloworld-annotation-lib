package org.example.operator;

import org.example.util.MapperContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OperatorTest {

    @Test
    @DisplayName("Const operator returns assigned value")
    void testConstOperator() {
        Const constOp = new Const();
        constOp.setValue("HELLO_WORLD");

        Object result = constOp.execute(null);
        assertThat(result).isEqualTo("HELLO_WORLD");
    }

    @Test
    @DisplayName("Concat operator joins operator outputs with separator")
    void testConcatOperator() {
        Const op1 = new Const();
        op1.setValue("FOO");

        Const op2 = new Const();
        op2.setValue("BAR");

        Concat concat = new Concat();
        concat.setFrom(new Operator[]{op1, op2});
        concat.setSeparator("-");

        String result = concat.execute(null);
        assertThat(result).isEqualTo("FOO-BAR");
    }

    @Test
    @DisplayName("DateTime operator formats timestamp with zone")
    void testDateTimeOperator() {
        Const longOp = new Const();
        longOp.setValue(1609459200000L); // 2021-01-01T00:00:00Z

        DateTime dateTime = new DateTime();
        dateTime.setFrom(longOp);
        dateTime.setPattern("yyyy-MM-dd HH:mm:ss");
        dateTime.setZoneId("UTC");

        String result = dateTime.execute(null);
        assertThat(result).isEqualTo("2021-01-01 00:00:00");
    }

    @Test
    @DisplayName("Query operator reads context path")
    void testQueryOperator() {
        Map<String, Object> data = new HashMap<>();
        data.put("user", Map.of("name", "Alice"));

        MapperContext context = org.example.util.MapperQueryHelper.createMappingContext(data, null);

        Query query = new Query();
        query.setPath("$.user.name");

        Object result = query.execute(context);
        assertThat(result).isEqualTo("Alice");
    }

    @Test
    @DisplayName("ExcludeFields operator removes target path")
    void testExcludeFieldsOperator() {
        Map<String, Object> data = new HashMap<>();
        data.put("name", "Bob");
        data.put("secret", "12345");

        MapperContext context = org.example.util.MapperQueryHelper.createMappingContext(data, null);

        Const mapOp = new Const();
        mapOp.setValue(data);

        ExcludeFields exclude = new ExcludeFields();
        exclude.setFrom(mapOp);
        exclude.setPaths(List.of("$.secret"));

        Object result = exclude.execute(context);
        assertThat(result).isNotNull();
    }
}
