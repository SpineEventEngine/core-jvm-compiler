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

package io.spine.query.given;

import com.google.common.collect.ImmutableSet;
import io.spine.query.Column;
import io.spine.query.ComparisonOperator;
import io.spine.query.QueryPredicate;
import io.spine.query.Subject;
import io.spine.tools.query.ProjectId;
import io.spine.tools.query.ProjectView;

import java.util.stream.IntStream;

import static com.google.common.collect.ImmutableSet.toImmutableSet;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.TestValues.nullRef;

/**
 * Test environment and utilities for {@link io.spine.query.EntityQueryBuilderTest}.
 */
public final class EntityQueryBuilderTestEnv {

    private EntityQueryBuilderTestEnv() {
    }

    /**
     * Generates a new {@code ProjectId} with the random value.
     */
    public static ProjectId projectId() {
        return ProjectId.generate();
    }

    /**
     * Generates the given number of {@code ProjectId} instances.
     */
    public static ImmutableSet<ProjectId> generateIds(int howMany) {
        return IntStream.range(0, howMany)
                        .mapToObj((i) -> projectId())
                        .collect(toImmutableSet());
    }

    /**
     * Checks that the query is not {@code null} as well as has no predicates and returns it.
     */
    public static Subject<ProjectId, ProjectView>
    subjectWithNoParameters(ProjectView.Query query) {
        assertThat(query).isNotNull();
        var subject = query.subject();
        assertThat(subject.predicate()
                          .children()).isEmpty();
        return subject;
    }

    /**
     * Asserts that the given query has neither sorting nor limit parameters set.
     */
    public static void assertNoSortingOrLimit(ProjectView.Query query) {
        assertThat(query.sorting()).isEmpty();
        assertThat(query.limit()).isEqualTo(nullRef());
    }

    /**
     * Asserts the list of the predicate parameters has the value with the given properties.
     *
     * <p>In case there are several parameters for the same column, this method checks them all.
     *
     * @param predicate
     *         the predicate which list of parameters to inspect
     * @param column
     *         the column for which the parameter value is asserted
     * @param operator
     *         the operator of the asserted parameter
     * @param value
     *         value of the parameter
     */
    public static void assertHasParamValue(QueryPredicate<ProjectView> predicate,
                                           Column<?, ?> column,
                                           ComparisonOperator operator,
                                           Object value) {
        var parameterFound = false;
        for (var parameter : predicate.allParams()) {
            if (parameter.column()
                         .equals(column)) {
                var actualOperator = parameter.operator();
                var actualValue = parameter.value();
                if (actualOperator == operator && value.equals(actualValue)) {
                    parameterFound = true;
                }
            }
        }
        assertThat(parameterFound).isTrue();
    }
}
