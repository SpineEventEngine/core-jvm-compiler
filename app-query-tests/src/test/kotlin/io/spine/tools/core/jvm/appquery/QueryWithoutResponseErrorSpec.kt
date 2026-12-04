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

package io.spine.tools.core.jvm.appquery

import io.spine.testing.compiler.acceptingOnly
import io.spine.testing.compiler.assertCompilationError
import io.spine.tools.core.jvm.appquery.given.QueryWithoutResponse
import java.nio.file.Path
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Tests that a message which nests `Query` but not `Response` fails compilation.
 *
 * @see ResponseWithoutQueryErrorSpec
 */
@DisplayName("`AppQueryDiscovery` should")
internal class QueryWithoutResponseErrorSpec {

    companion object : AppQueryPluginTestSetup()

    @Test
    fun `reject a 'Query' without a 'Response'`(@TempDir projectDir: Path) {
        val type = QueryWithoutResponse.getDescriptor()
        val (error, _) = assertCompilationError {
            runPipeline(projectDir, acceptingOnly(type))
        }
        error.shouldReportHalfPair(type, present = "Query", missing = "Response")
    }
}
