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

package io.spine.tools.core.jvm.comparable.tests;

import io.spine.tools.core.jvm.comparable.tests.env.Joggings;
import io.spine.tools.core.jvm.comparable.tests.env.LocalDateTimes;
import io.spine.tools.core.jvm.comparable.tests.env.Students;
import io.spine.tools.core.jvm.comparable.tests.env.Travelers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.collect.Lists.newArrayList;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.tools.core.jvm.comparable.tests.env.Joggings.fifthJogging;
import static io.spine.tools.core.jvm.comparable.tests.env.Joggings.firstJogging;
import static io.spine.tools.core.jvm.comparable.tests.env.Joggings.fourthJogging;
import static io.spine.tools.core.jvm.comparable.tests.env.Joggings.secondJogging;
import static io.spine.tools.core.jvm.comparable.tests.env.Joggings.thirdJogging;
import static io.spine.tools.core.jvm.comparable.tests.env.LocalDateTimes.fifthStamp;
import static io.spine.tools.core.jvm.comparable.tests.env.LocalDateTimes.firstStamp;
import static io.spine.tools.core.jvm.comparable.tests.env.LocalDateTimes.fourthStamp;
import static io.spine.tools.core.jvm.comparable.tests.env.LocalDateTimes.secondStamp;
import static io.spine.tools.core.jvm.comparable.tests.env.LocalDateTimes.thirdStamp;
import static io.spine.tools.core.jvm.comparable.tests.env.Students.fifthStudent;
import static io.spine.tools.core.jvm.comparable.tests.env.Students.firstStudent;
import static io.spine.tools.core.jvm.comparable.tests.env.Students.fourthStudent;
import static io.spine.tools.core.jvm.comparable.tests.env.Students.secondStudent;
import static io.spine.tools.core.jvm.comparable.tests.env.Students.thirdStudent;
import static io.spine.tools.core.jvm.comparable.tests.env.Travelers.fifthTraveler;
import static io.spine.tools.core.jvm.comparable.tests.env.Travelers.firstTraveler;
import static io.spine.tools.core.jvm.comparable.tests.env.Travelers.fourthTraveler;
import static io.spine.tools.core.jvm.comparable.tests.env.Travelers.secondTraveler;
import static io.spine.tools.core.jvm.comparable.tests.env.Travelers.thirdTraveler;
import static java.util.Collections.sort;

@DisplayName("`ComparablePlugin` should")
class ComparablePluginTest {

    @Test
    @DisplayName("make messages comparable")
    void makeMessagesComparable() {
        var localDateTimes = LocalDateTimes.unsorted();
        var expected = newArrayList(firstStamp, secondStamp, thirdStamp,
                                    fourthStamp, fifthStamp);
        assertThat(localDateTimes).isNotEqualTo(expected);
        sort(localDateTimes);
        assertThat(localDateTimes).isEqualTo(expected);
    }

    @Test
    @DisplayName("make messages reversed-comparable")
    void makeMessagesReversedComparable() {
        var students = Students.unsorted();
        var expected = newArrayList(firstStudent, secondStudent, thirdStudent,
                                    fourthStudent, fifthStudent);
        assertThat(students).isNotEqualTo(expected);
        sort(students);
        assertThat(students).isEqualTo(expected);
    }

    @Test
    @DisplayName("support comparison by nested fields")
    void supportComparisonByNestedFields() {
        var travelers = Travelers.unsorted();
        var expected = newArrayList(firstTraveler, secondTraveler, thirdTraveler,
                                    fourthTraveler, fifthTraveler);
        assertThat(travelers).isNotEqualTo(expected);
        sort(travelers);
        assertThat(travelers).isEqualTo(expected);
    }

    @Test
    @DisplayName("support comparators from the 'ComparatorRegistry'")
    void supportComparatorsFromTheComparatorRegistry() {
        var joggings = Joggings.unsorted();
        var expected = newArrayList(firstJogging, secondJogging, thirdJogging,
                                    fourthJogging, fifthJogging);
        assertThat(joggings).isNotEqualTo(expected);
        sort(joggings);
        assertThat(joggings).isEqualTo(expected);
    }
}
