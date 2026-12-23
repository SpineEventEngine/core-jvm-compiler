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

package io.spine.tools.core.jvm.signal

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper
import io.spine.base.EntityState
import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.jvm.render.RenderActions
import io.spine.tools.compiler.jvm.render.TypeListRenderer
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.compiler.render.TypeListActions
import io.spine.tools.code.Java
import io.spine.tools.core.jvm.settings.SignalSettings
import io.spine.tools.core.jvm.settings.Signals
import io.spine.tools.psi.java.execute

/**
 * An abstract base for renderers of signal messages.
 *
 * @param V the type of the view state that gathers signals of the type served by this renderer.
 */
internal abstract class SignalRenderer<V> :
    TypeListRenderer<V, SignalSettings>(),
    SignalPluginComponent
        where V : EntityState<File>, V : TypeListActions {

    /**
     * Resolve the ambiguity of the property value in the multiple inheritance
     * from [TypeListRenderer] and [SignalPluginComponent].
     */
    override val consumerId: String
        get() = SignalPlugin.SETTINGS_ID

    /**
     * The settings for the kind of signals served by this renderer, obtained from [settings].
     */
    protected abstract val typeSettings: Signals

    override fun isEnabled(settings: SignalSettings): Boolean {
        return typeSettings.actions.actionMap.isNotEmpty()
    }

    @OverridingMethodsMustInvokeSuper
    override fun doRender(type: MessageType, file: SourceFile<Java>) {
        execute {
            RenderActions(type, file, typeSettings.actions, context).apply()
        }
    }
}

/**
 * Extends the code of [command messages][io.spine.base.CommandMessage] according to
 * code generation settings specified in
 * [SignalSettings][SignalSettings.getCommands].
 *
 * @see [io.spine.base.CommandMessage]
 */
internal class CommandRenderer : SignalRenderer<CommandActions>() {

    override val typeSettings: Signals
        get() = settings.commands
}

/**
 * Extends the code of [event messages][io.spine.base.EventMessage] according to
 * code generation settings specified in
 * [SignalSettings][SignalSettings.getEvents].
 *
 * @see [io.spine.base.CommandMessage]
 */
internal class EventRenderer : SignalRenderer<EventActions>() {

    override val typeSettings: Signals
        get() = settings.events
}

/**
 * Extends the code of [rejection messages][io.spine.base.RejectionMessage] according to
 * code generation settings specified in
 * [SignalSettings][SignalSettings.getRejections].
 *
 * @see [io.spine.base.RejectionMessage]
 */
internal class RejectionRenderer : SignalRenderer<RejectionActions>() {

    override val typeSettings: Signals
        get() = settings.rejections
}
