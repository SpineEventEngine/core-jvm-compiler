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

package io.spine.tools.core.jvm.field;

import static io.spine.tools.core.jvm.field.Accessor.prefix;
import static io.spine.tools.core.jvm.field.Accessor.prefixAndPostfix;

/**
 * Commonly used {@link Accessor} instances.
 *
 * @apiNote This class mimics an enum. The current approach selected in order to keep
 * the keep {@link Accessor} open enough for extensions (and being a class rather than
 * an interface), while having the quasi-enumeration provided by this class.
 */
final class StandardAccessor {

    private static final String GET_PREFIX = "get";

    private static final Accessor GET = prefix(GET_PREFIX);
    private static final Accessor GET_LIST = prefixAndPostfix(GET_PREFIX, "List");
    private static final Accessor GET_MAP = prefixAndPostfix(GET_PREFIX, "Map");
    private static final Accessor GET_COUNT = prefixAndPostfix(GET_PREFIX, "Count");

    private static final Accessor SET = prefix("set");
    private static final Accessor ADD = prefix("add");
    private static final Accessor PUT = prefix("put");
    private static final Accessor REMOVE = prefix("remove");
    private static final Accessor ADD_ALL = prefix("addAll");
    private static final Accessor PUT_ALL = prefix("putAll");
    private static final Accessor CLEAR = prefix("clear");

    /**
     * Prevents the utility class instantiation.
     */
    private StandardAccessor() {
    }

    /** Obtains {@code get...} template. */
    static Accessor get() {
        return GET;
    }

    /** Obtains {@code get...List} template. */
    static Accessor getList() {
        return GET_LIST;
    }

    /** Obtains {@code get...Map} template. */
    static Accessor getMap() {
        return GET_MAP;
    }

    /** Obtains {@code get...Count} template. */
    static Accessor getCount() {
        return GET_COUNT;
    }

    /** Obtains {@code set...} template. */
    static Accessor set() {
        return SET;
    }

    /** Obtains {@code add...} template. */
    static Accessor add() {
        return ADD;
    }

    /** Obtains {@code addAll...} template. */
    static Accessor addAll() {
        return ADD_ALL;
    }

    /** Obtains {@code put...} template. */
    static Accessor put() {
        return PUT;
    }

    /** Obtains {@code putAll...} template. */
    static Accessor putAll() {
        return PUT_ALL;
    }

    /** Obtains {@code remove...} template. */
    static Accessor remove() {
        return REMOVE;
    }

    /** Obtains {@code clear...} template. */
    static Accessor clear() {
        return CLEAR;
    }
}
