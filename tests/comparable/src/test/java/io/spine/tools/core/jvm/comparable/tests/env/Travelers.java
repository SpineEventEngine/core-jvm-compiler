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

import io.spine.test.tools.core.jvm.comparable.tests.Address;
import io.spine.test.tools.core.jvm.comparable.tests.Destination;
import io.spine.test.tools.core.jvm.comparable.tests.Traveler;

import java.util.List;

import static com.google.common.collect.Lists.newArrayList;

/**
 * Provides {@link Traveler} instances for
 * {@link io.spine.tools.mc.java.comparable.ComparablePluginTest ComparablePluginTest}.
 *
 * <p>Field names reflect the expected position of the corresponding message
 * when they all are sorted. The test case is supposed to sort them, so we don't provide
 * a sorted collection on our own. Otherwise, it would break the test essence, in which
 * we would compare two collections sorted by {@link java.util.Collections#sort(List)}.
 */
public class Travelers {

    public static final Traveler firstTraveler = traveler("America", "Washington", "Pennsylvania Avenue 5", true);
    public static final Traveler secondTraveler = traveler("America", "Washington", "U Street", false);
    public static final Traveler thirdTraveler = traveler("Germany", "Berlin", "Potsdamer Platz", false);
    public static final Traveler fourthTraveler = traveler("Germany", "Munich", "Sendlinger Strasse", false);
    public static final Traveler fifthTraveler = traveler("Germany", "Munich", "Sendlinger Strasse", true);

    /**
     * Prevents instantiation of this utility class.
     */
    private Travelers() {
    }

    /**
     * Returns an unsorted collection of the five travelers.
     */
    public static List<Traveler> unsorted() {
        return newArrayList(fourthTraveler, secondTraveler, fifthTraveler, firstTraveler,
                            thirdTraveler);
    }

    private static Traveler traveler(String country, String city, String street, boolean fool) {
        var address = Address.newBuilder()
                .setStreet(street)
                .setFull(fool)
                .build();
        var destination = Destination.newBuilder()
                .setCountry(country)
                .setCity(city)
                .setAddress(address)
                .build();
        return Traveler.newBuilder()
                .setDestination(destination)
                .build();
    }
}
