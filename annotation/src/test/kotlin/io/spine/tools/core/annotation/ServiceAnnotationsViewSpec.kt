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

package io.spine.tools.core.annotation

import io.kotest.matchers.shouldBe
import io.spine.tools.compiler.ast.event.serviceOptionDiscovered
import io.spine.tools.compiler.ast.service
import io.spine.tools.core.annotation.given.apiOption
import io.spine.tools.core.annotation.given.fileOptionMatchedWithService
import io.spine.tools.core.annotation.given.serviceTestName
import io.spine.tools.core.annotation.given.testFile
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ServiceAnnotationsView` should route")
internal class ServiceAnnotationsViewSpec {

    @Test
    fun `'FileOptionMatched' to the target service`() {
        val event = fileOptionMatchedWithService()
        ServiceAnnotationsView.route(event) shouldBe setOf(serviceTestName)
    }

    @Test
    fun `'ServiceOptionDiscovered' to the subject service`() {
        val event = serviceOptionDiscovered {
            file = testFile
            subject = service {
                name = serviceTestName
                file = testFile
            }
            option = apiOption("SPI_service")
        }
        ServiceAnnotationsView.route(event) shouldBe serviceTestName
    }
}
