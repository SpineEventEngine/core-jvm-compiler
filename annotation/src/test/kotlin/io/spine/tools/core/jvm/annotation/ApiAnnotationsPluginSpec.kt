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

package io.spine.tools.core.jvm.annotation

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.tools.core.annotation.ApiAnnotationsPlugin
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ApiAnnotationsPlugin` should")
internal class ApiAnnotationsPluginSpec {

    @Test
    fun `provide views and renderers`() {
        val plugin = ApiAnnotationsPlugin()
        plugin shouldNotBe null
        plugin.views.size shouldNotBe 0
        plugin.renderers.size shouldNotBe 0
    }

    @Test
    fun `expose the settings ID`() {
        ApiAnnotationsPlugin.SETTINGS_ID shouldBe
                "io.spine.tools.core.annotation.ApiAnnotationsPlugin"
    }
}
