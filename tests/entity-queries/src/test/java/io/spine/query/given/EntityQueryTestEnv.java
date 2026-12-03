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

import io.spine.query.Either;
import io.spine.tools.query.ProjectId;
import io.spine.tools.query.ProjectView;

import static io.spine.query.given.Lifecycle.ARCHIVED;
import static io.spine.query.given.Lifecycle.DELETED;
import static io.spine.tools.query.Project.Status.DONE;
import static io.spine.tools.query.ProjectView.Column.daysSinceStarted;
import static io.spine.tools.query.ProjectView.Column.projectName;

/**
 * Test values for {@link io.spine.query.EntityQueryTest}.
 */
public final class EntityQueryTestEnv {

    private EntityQueryTestEnv() {
    }

    /**
     * Produces an entity query that has all its fields set.
     */
    @SuppressWarnings("RedundantExplicitVariableType") // Avoid extra casts for lambda variables.
    public static ProjectView.Query givenQuery() {
        Either<ProjectView.QueryBuilder> startedMoreThanMonthAgo = b -> b.daysSinceStarted()
                                                                         .isGreaterThan(30);
        Either<ProjectView.QueryBuilder> isDone = b -> b.status()
                                                        .is(DONE);
        Either<ProjectView.QueryBuilder> isDeleted = b -> b.where(DELETED.column(), true);
        var query = ProjectView.query()
                           .projectId()
                           .in(ProjectId.generate(), ProjectId.generate())
                           .where(ARCHIVED.column(), false)
                           .either(startedMoreThanMonthAgo, isDone, isDeleted)
                           .sortAscendingBy(projectName())
                           .sortDescendingBy(daysSinceStarted())
                           .limit(10)
                           .build();
        return query;
    }
}
