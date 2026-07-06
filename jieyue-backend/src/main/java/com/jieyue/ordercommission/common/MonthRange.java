package com.jieyue.ordercommission.common;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public record MonthRange(YearMonth from, YearMonth to) {

    public LocalDate periodStart() {
        return from.atDay(1);
    }

    public LocalDate periodEndExclusive() {
        return to.plusMonths(1).atDay(1);
    }

    public boolean isSingleMonth() {
        return from.equals(to);
    }

    public String label() {
        return isSingleMonth() ? from.toString() : from + "~" + to;
    }

    public static MonthRange resolve(String month, String monthFrom, String monthTo) {
        YearMonth from;
        YearMonth to;
        if (month != null && !month.isBlank()) {
            from = parseMonth(month);
            to = from;
        } else {
            from = monthFrom == null || monthFrom.isBlank() ? YearMonth.now() : parseMonth(monthFrom);
            to = monthTo == null || monthTo.isBlank() ? from : parseMonth(monthTo);
        }
        if (from.isAfter(to)) {
            YearMonth swapped = from;
            from = to;
            to = swapped;
        }
        return new MonthRange(from, to);
    }

    private static YearMonth parseMonth(String value) {
        try {
            return YearMonth.parse(value, DateTimeFormatter.ofPattern("yyyy-MM"));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("月份格式无效，应为 YYYY-MM");
        }
    }
}
