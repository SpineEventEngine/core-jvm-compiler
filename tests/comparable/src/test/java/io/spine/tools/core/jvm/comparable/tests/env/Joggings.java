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

import com.google.protobuf.Duration;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import io.spine.test.tools.core.jvm.comparable.tests.Jogging;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

import static com.google.common.collect.Lists.newArrayList;

/**
 * Provides {@link Jogging} instances for
 * {@link io.spine.tools.mc.java.comparable.ComparablePluginTest ComparablePluginTest}.
 *
 * <p>Field names reflect the expected position of the corresponding message
 * when they all are sorted. The test case is supposed to sort them, so we don't provide
 * a sorted collection on our own. Otherwise, it would break the test essence, in which
 * we would compare two collections sorted by {@link java.util.Collections#sort(List)}.
 */
public class Joggings {

    public static final Jogging firstJogging = jogging(start(12, 15), duration(30));
    public static final Jogging secondJogging = jogging(start(12, 15), duration(40));
    public static final Jogging thirdJogging = jogging(start(13, 15), duration(20));
    public static final Jogging fourthJogging = jogging(start(17, 30), duration(20));
    public static final Jogging fifthJogging = jogging(start(18, 0), duration(20));

    /**
     * Prevents instantiation of this utility class.
     */
    private Joggings() {
    }

    /**
     * Returns an unsorted collection of the five joggings.
     */
    public static List<Jogging> unsorted() {
        return newArrayList(fourthJogging, secondJogging, fifthJogging, firstJogging, thirdJogging);
    }

    private static Jogging jogging(Timestamp start, Duration duration) {
        return Jogging.newBuilder()
                .setStart(start)
                .setDuration(duration)
                .build();
    }

    private static Timestamp start(long hours, long minutes) {
        var instant = Instant.EPOCH
                .plus(hours, ChronoUnit.HOURS)
                .plus(minutes, ChronoUnit.MINUTES);
        var date = Date.from(instant);
        return Timestamps.fromDate(date);
    }

    private static Duration duration(long minutes) {
        return Duration.newBuilder()
                .setSeconds(minutes * 60)
                .build();
    }
}
