package com.ibeonennada.nada.number;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Arrays;
import java.util.stream.Collectors;

/** DB에는 "1,7,11,22,30,45"처럼 저장한다. */
@Converter(autoApply = true)
public class LottoGameConverter implements AttributeConverter<LottoGame, String> {
    @Override
    public String convertToDatabaseColumn(LottoGame game) {
        return game == null ? null
                : game.numbers().stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    @Override
    public LottoGame convertToEntityAttribute(String value) {
        return value == null ? null : new LottoGame(Arrays.stream(value.split(",")).map(Integer::valueOf).toList());
    }
}
