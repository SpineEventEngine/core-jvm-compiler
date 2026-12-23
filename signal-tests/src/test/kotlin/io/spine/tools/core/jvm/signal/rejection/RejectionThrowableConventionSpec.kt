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

package io.spine.tools.core.jvm.signal.rejection

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.tools.compiler.jvm.MessageOrEnumConvention
import io.spine.tools.core.jvm.signal.rejection.TypesTestEnv.messageTypeName
import io.spine.tools.core.jvm.signal.rejection.TypesTestEnv.rejectionTypeName
import io.spine.tools.core.jvm.signal.rejection.TypesTestEnv.typeSystem
import kotlin.io.path.Path
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`RejectionThrowableConvention` should")
internal class RejectionThrowableConventionSpec {

    @Test
    fun `convert a rejection type name into a rejection throwable class`() {
        val rejections = RejectionThrowableConvention(typeSystem)
        val messages = MessageOrEnumConvention(typeSystem)

        val message = messages.declarationFor(rejectionTypeName)
        message shouldNotBe null
        val throwable = rejections.declarationFor(rejectionTypeName)
        throwable shouldNotBe null

        val (messageClass, messagePath) = message
        messageClass.binary shouldBe
                "dev.acme.example.CartoonRejections\$CannotDrawCartoon"
        messagePath shouldBe Path("dev/acme/example/CartoonRejections.java")

        val (throwableClass, throwablePath) = throwable!!
        throwableClass.binary shouldBe "dev.acme.example.CannotDrawCartoon"
        throwablePath shouldBe Path("dev/acme/example/CannotDrawCartoon.java")
    }

    @Test
    fun `not convert a regular message name to a rejection throwable class`() {
        val convention = RejectionThrowableConvention(typeSystem)
        val declaration = convention.declarationFor(messageTypeName)
        declaration shouldBe null
    }
}
