package com.nelumbo.webflux.infrastructure.adapter.in.web.mapper;

import com.nelumbo.webflux.infrastructure.adapter.in.web.RequestValidationException;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request.MallCenterRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebMapperTest {

    @ParameterizedTest
    @CsvSource({"100,100", "100L,100", "100l,100", "1,1"})
    void parseCapacity_acceptsPlainAndLongLiteralNumbers(String input, long expected) {
        assertThat(WebMapper.parseCapacity(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "1.5", "L", "99999999999999999999", "1L2", "-5", "+5", "LL5", ""})
    void parseCapacity_rejectsNonIntegers(String input) {
        assertThatThrownBy(() -> WebMapper.parseCapacity(input))
                .isInstanceOf(RequestValidationException.class)
                .hasMessage("capacityLocals: La capacityLocals debe ser un número entero");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0L", "000"})
    void parseCapacity_rejectsZero(String input) {
        assertThatThrownBy(() -> WebMapper.parseCapacity(input))
                .isInstanceOf(RequestValidationException.class)
                .hasMessage("capacityLocals: La capacityLocals debe ser mayor a 0");
    }

    @Test
    void toCommand_mapsAllMallCenterFields() {
        var command = WebMapper.toCommand(new MallCenterRequest("Mall", "Calle 1", "7", "u1"));

        assertThat(command.name()).isEqualTo("Mall");
        assertThat(command.address()).isEqualTo("Calle 1");
        assertThat(command.capacityLocals()).isEqualTo(7L);
        assertThat(command.userId()).isEqualTo("u1");
    }
}
