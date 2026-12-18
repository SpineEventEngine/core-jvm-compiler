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

import io.spine.test.tools.core.jvm.comparable.tests.Student;

import java.util.List;

import static com.google.common.collect.Lists.newArrayList;

/**
 * Provides {@link Student} instances for
 * {@link io.spine.tools.mc.java.comparable.ComparablePluginTest ComparablePluginTest}.
 *
 * <p>Field names reflect the expected position of the corresponding message
 * when they all are sorted. The test case is supposed to sort them, so we don't provide
 * a sorted collection on our own. Otherwise, it would break the test essence, in which
 * we would compare two collections sorted by {@link java.util.Collections#sort(List)}.
 */
public class Students {

    public static final Student firstStudent = student(2022, "Jack");
    public static final Student secondStudent = student(2022, "Danial");
    public static final Student thirdStudent = student(2022, "Alex");
    public static final Student fourthStudent = student(2018, "Richard");
    public static final Student fifthStudent = student(2015, "Jessica");

    /**
     * Prevents instantiation of this utility class.
     */
    private Students() {
    }

    /**
     * Returns an unsorted collection of the five students.
     */
    public static List<Student> unsorted() {
        return newArrayList(fourthStudent, secondStudent, fifthStudent, firstStudent, thirdStudent);
    }

    private static Student student(int year, String name) {
        return Student.newBuilder()
                .setYear(year)
                .setName(name)
                .build();
    }
}
