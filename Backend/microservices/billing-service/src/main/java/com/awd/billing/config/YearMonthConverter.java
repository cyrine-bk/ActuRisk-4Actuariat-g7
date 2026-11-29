package com.awd.billing.config;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.YearMonth;

/** Stocke YearMonth sous forme de texte "2026-11" en base. */
@Converter(autoApply = true)
public class YearMonthConverter implements AttributeConverter<YearMonth, String> {
    @Override public String convertToDatabaseColumn(YearMonth v) { return v == null ? null : v.toString(); }
    @Override public YearMonth convertToEntityAttribute(String s) { return s == null ? null : YearMonth.parse(s); }
}
