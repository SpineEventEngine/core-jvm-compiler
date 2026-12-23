/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.tools.core.jvm.comparable.tests.env;

import io.spine.test.tools.core.jvm.comparable.tests.LocalDate;
import io.spine.test.tools.core.jvm.comparable.tests.LocalDateTime;
import io.spine.test.tools.core.jvm.comparable.tests.LocalTime;
import io.spine.test.tools.core.jvm.comparable.tests.Zone;

import java.util.List;

import static com.google.common.collect.Lists.newArrayList;

/**
 * Provides {@link LocalDateTime} instances for
 * {@link io.spine.tools.mc.java.comparable.ComparablePluginTest ComparablePluginTest}.
 *
 * <p>Please note, the used {@link LocalDateTime} is not a message from Spine Time library.
 * It is a locally-declared Protobuf message. See {@code local_date_time.proto}
 * file in the Protobyf sources of this module.
 *
 * <p>Field names reflect the expected position of the corresponding message
 * when they all are sorted. The test case is supposed to sort them, so we don't provide
 * a sorted collection on our own. Otherwise, it would break the test essence, in which
 * we would compare two collections sorted by {@link java.util.Collections#sort(List)}.
 */
public class LocalDateTimes {

    public static final LocalDateTime firstStamp = dateTime(
            date(2015, 9, 1),
            time(12, 12, 12),
            Zone.ZONE_LONDON
    );
    public static final LocalDateTime secondStamp = firstStamp.toBuilder()
            .setDate(date(2016, 10, 15))
            .setZone(Zone.ZONE_LISBON)
            .build();
    public static final LocalDateTime thirdStamp = secondStamp.toBuilder()
            .setZone(Zone.ZONE_WARSAW)
            .build();
    public static final LocalDateTime fourthStamp = thirdStamp.toBuilder()
            .setZone(Zone.ZONE_KYIV)
            .build();
    public static final LocalDateTime fifthStamp = fourthStamp.toBuilder()
            .setTime(time(18, 30, 0))
            .setZone(Zone.ZONE_KYIV)
            .build();

    /**
     * Prevents instantiation of this utility class.
     */
    private LocalDateTimes() {
    }

    /**
     * Returns an unsorted collection of the five timestamps.
     */
    public static List<LocalDateTime> unsorted() {
        return newArrayList(fourthStamp, thirdStamp, fifthStamp, firstStamp, secondStamp);
    }

    private static LocalDate date(int year, int month, int day) {
        return LocalDate.newBuilder()
                .setYear(year)
                .setMonth(month)
                .setDay(day)
                .build();
    }

    private static LocalTime time(int hours, int minutes, int seconds) {
        return LocalTime.newBuilder()
                .setHours(hours)
                .setMinutes(minutes)
                .setSeconds(seconds)
                .build();
    }

    private static LocalDateTime dateTime(LocalDate date, LocalTime time, Zone zone) {
        return LocalDateTime.newBuilder()
                .setDate(date)
                .setTime(time)
                .setZone(zone)
                .build();
    }
}
