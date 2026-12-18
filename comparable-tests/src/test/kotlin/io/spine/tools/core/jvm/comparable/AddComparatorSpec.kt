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

package io.spine.tools.core.jvm.comparable

import com.google.protobuf.Duration
import com.google.protobuf.Message
import com.google.protobuf.Timestamp
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.string.shouldContain
import io.spine.string.lowerCamelCase
import io.spine.tools.core.jvm.comparable.action.AddComparator
import io.spine.tools.core.jvm.comparable.given.Account
import io.spine.tools.core.jvm.comparable.given.Citizen
import io.spine.tools.core.jvm.comparable.given.Debtor
import io.spine.tools.core.jvm.comparable.given.Invalid
import io.spine.tools.core.jvm.comparable.given.InvalidNested
import io.spine.tools.core.jvm.comparable.given.Name
import io.spine.tools.core.jvm.comparable.given.NestedTimestampAndDuration
import io.spine.tools.core.jvm.comparable.given.NestedValues
import io.spine.tools.core.jvm.comparable.given.NoCompareByOption
import io.spine.tools.core.jvm.comparable.given.Traveler
import io.spine.tools.core.jvm.comparable.given.WithTimestampAndDuration
import io.spine.tools.core.jvm.comparable.given.WithValues
import io.spine.tools.psi.java.canonicalCode
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@Suppress("MaxLineLength") // To keep long `.thenComparing()` closures "as is".
@DisplayName("`AddComparator` should")
internal class AddComparatorSpec {

    companion object : ComparablePluginTestSetup(AddComparator::class) {
        val TIMESTAMP_COMPARATOR = fromRegistry<Timestamp>()
        val DURATION_COMPARATOR = fromRegistry<Duration>()

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            muteLogging {
                runPipeline(
                    projectDir,
                    // Exclude files and message types that cause errors.
                    // We'll test negative cases separately.
                    excludedDescriptors = listOf(
                        Invalid.getDescriptor(),
                        InvalidNested.getDescriptor(),
                        Name.getDescriptor()
                    )
                )
            }
        }
    }

    @Nested inner class
    `generate comparator with` {

        @Test
        fun `primitives and enums`() {
            val message = fqnName<Account>()
            val expected = "private static final java.util.Comparator<$message> comparator = " +
                    "java.util.Comparator.comparing($message::getActualData)" +
                    ".thenComparing($message::getStatus)" +
                    ".thenComparing($message::getTaxNumber)" +
                    ".thenComparing($message::getName);"
            assertComparator(message, expected)
        }

        @Test
        fun `comparable messages`() {
            val message = fqnName<Citizen>()
            val expected = "private static final java.util.Comparator<$message> comparator = " +
                    "java.util.Comparator.comparing($message::getPassport);"
            assertComparator(message, expected)
        }

        @Test
        fun `well-known 'Timestamp' and 'Duration'`() {
            val message = fqnName<WithTimestampAndDuration>()
            val expected = "private static final java.util.Comparator<$message> comparator = " +
                    "java.util.Comparator.comparing($message::getTimestamp, $TIMESTAMP_COMPARATOR)" +
                    ".thenComparing($message::getDuration, $DURATION_COMPARATOR);"
            assertComparator(message, expected)
        }

        @Test
        fun `well-known value messages`() {
            val message = fqnName<WithValues>()
            val instance = instanceName(message)
            val expected = "private static final java.util.Comparator<$message> comparator = " +
                    "java.util.Comparator.comparing(($message $instance) -> $instance.getBool().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getDouble().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getFloat().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getInt32().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getInt64().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getUint32().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getUint64().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getString().getValue());"
            assertComparator(message, expected)
        }

        @Test
        fun `reversed comparison`() {
            val message = fqnName<Debtor>()
            val expected = "private static final java.util.Comparator<$message> comparator = " +
                    "java.util.Comparator.comparing($message::getSum)" +
                    ".thenComparing($message::getName)" +
                    ".reversed();"
            assertComparator(message, expected)
        }
    }

    @Nested inner class
    `generate comparator with nested` {

        @Test
        fun `primitives, enums and comparable messages`() {
            val message = fqnName<Traveler>()
            val instance = instanceName(message)
            val expected = "private static final java.util.Comparator<$message> comparator = " +
                    "java.util.Comparator.comparing(($message $instance) -> $instance.getResidence().getRegion())" +
                    ".thenComparing(($message $instance) -> $instance.getResidence().getAddress().getIsActual())" +
                    ".thenComparing(($message $instance) -> $instance.getResidence().getAddress().getCity())" +
                    ".thenComparing(($message $instance) -> $instance.getResidence().getName().getStructure())" +
                    ".thenComparing(($message $instance) -> $instance.getResidence().getName());"
            assertComparator(message, expected)
        }

        @Test
        fun `well-known 'Timestamp' and 'Duration'`() {
            val message = fqnName<NestedTimestampAndDuration>()
            val instance = instanceName(message)
            val expected =
                "private static final java.util.Comparator<$message> comparator = " +
                        "java.util.Comparator.comparing(($message $instance) -> $instance.getNested().getTimestamp(), $TIMESTAMP_COMPARATOR)" +
                        ".thenComparing(($message $instance) -> $instance.getNested().getDuration(), $DURATION_COMPARATOR);"
            assertComparator(message, expected)
        }

        @Test
        fun `well-known value messages`() {
            val message = fqnName<NestedValues>()
            val instance = instanceName(message)
            val expected = "private static final java.util.Comparator<$message> comparator = " +
                    "java.util.Comparator.comparing(($message $instance) -> $instance.getNested().getBool().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getNested().getDouble().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getNested().getFloat().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getNested().getInt32().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getNested().getInt64().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getNested().getUint32().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getNested().getUint64().getValue())" +
                    ".thenComparing(($message $instance) -> $instance.getNested().getString().getValue());"
            assertComparator(message, expected)
        }
    }

    @Nested
    inner class
    `not generate comparator` {

        @Test
        fun `without the 'compare_by' option`() = assertNoComparator<NoCompareByOption>()
    }

    /**
     * Asserts that the given [message] has the [expected] comparator.
     *
     * @param message The fully qualified message class name.
     * @param expected The expected Java field.
     */
    private fun assertComparator(message: String, expected: String) {
        val psiClass = generatedCodeOf(message.substringAfterLast("."))
        val field = psiClass.findComparatorField()
        field.shouldNotBeNull()
        field.canonicalCode() shouldContain expected
    }
}

private inline fun <reified T> fromRegistry() =
    "io.spine.compare.ComparatorRegistry.get(${T::class.java.canonicalName}.class)"

private inline fun <reified T : Message> fqnName() = T::class.qualifiedName!!

private fun instanceName(fqnName: String) = fqnName
    .substringAfterLast(".")
    .lowerCamelCase()
