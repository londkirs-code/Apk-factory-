package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Series

/** Converts between the stored [Series] and the pure [RepeatRule]. */
fun Series.toRule(): RepeatRule = RepeatRule(
    kind = RepeatKind.entries.firstOrNull { it.name == kind } ?: RepeatKind.DAILY,
    interval = interval,
    daysMask = daysMask,
    dayOfMonth = dayOfMonth,
    month = month,
    hebrewMonth = hebrewMonth,
    hebrewDay = hebrewDay,
    times = times.split(',').mapNotNull { it.trim().toIntOrNull() }.ifEmpty { listOf(8 * 60) },
    startDay = startDay,
    endDay = endDay,
    skipShabbat = skipShabbat,
)

fun Series.withRule(rule: RepeatRule): Series = copy(
    kind = rule.kind.name,
    interval = rule.interval,
    daysMask = rule.daysMask,
    dayOfMonth = rule.dayOfMonth,
    month = rule.month,
    hebrewMonth = rule.hebrewMonth,
    hebrewDay = rule.hebrewDay,
    times = rule.times.sorted().joinToString(","),
    startDay = rule.startDay,
    endDay = rule.endDay,
    skipShabbat = rule.skipShabbat,
)
