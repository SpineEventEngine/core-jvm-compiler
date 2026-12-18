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

package io.spine.tools.core.jvm.gradle.settings

import io.spine.annotation.VisibleForTesting
import com.google.protobuf.Message
import com.google.protobuf.stringValue
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.superInterface
import io.spine.tools.compiler.render.Actions
import io.spine.tools.compiler.render.actions
import io.spine.tools.core.jvm.settings.ActionMap
import io.spine.tools.core.jvm.settings.BinaryClassName
import io.spine.tools.core.jvm.settings.noParameter
import io.spine.tools.core.jvm.settings.pack
import org.gradle.api.Project
import org.gradle.api.provider.MapProperty

/**
 * Code generation settings that cover applying code generation
 * actions specified as fully qualified binary names of classes that
 * extend [io.spine.tools.compiler.jvm.render.MessageAction].
 *
 * @param S Protobuf type reflecting a snapshot of these settings.
 *
 * @param project The project for which settings are created.
 * @param defaultActions Code generation actions applied by default.
 *
 * @constructor Creates an instance of settings for the specified project,
 *   configuring the convention using the passed default values.
 */
public abstract class SettingsWithActions<S : Message>(
    project: Project,
    defaultActions: ActionMap
) : Settings<S>(project) {

    private val actions: MapProperty<String, Message> =
        project.objects.mapProperty(String::class.java, Message::class.java)

    init {
        actions.putAll(defaultActions)
    }

    /**
     * Configures the associated messages to implement a Java interface with the given name.
     *
     * The declaration of the interface in Java must exist. It will not be generated.
     * Providing a non-existing interface will result in a compile time error.
     *
     * @param interfaceName The name of interface. It could be a simple name if the generated
     *   types are in the same package. Otherwise, please use a fully qualified canonical name.
     */
    public fun markAs(interfaceName: String) {
        useAction(
            ImplementInterface::class.java.name,
            superInterface { name = interfaceName }
        )
    }

    /**
     * Configures the associated messages to implement a Java interface with the given name.
     *
     * The declaration of the interface in Java must exist. It will not be generated.
     * Providing a non-existing interface will result in a compile time error.
     *
     * @param interfaceName The name of interface. It could be a simple name if the generated
     *   types are in the same package. Otherwise, please use a fully qualified canonical name.
     * @param genericArgs The arguments for generic parameters, if [interfaceName] accepts them.
     *   Similarly to [interfaceName] they could be simple names or qualified names depending
     *   on the package.
     */
    public fun markAs(interfaceName: String, genericArgs: Iterable<String>) {
        useAction(
            ImplementInterface::class.java.name,
            superInterface {
                name = interfaceName
                this@superInterface.genericArgument.addAll(genericArgs)
            }
        )
    }

    /**
     * Instructs the CoreJvm Compiler to use
     * the [code generation action][io.spine.tools.compiler.render.RenderAction]
     * specified by the binary name of the class.
     *
     * @param className The binary name of the action class.
     */
    public fun useAction(className: BinaryClassName) {
        actions.put(className, noParameter)
    }

    /**
     * Instructs the CoreJvm Compiler to use
     * the [code generation action][io.spine.tools.compiler.render.RenderAction]
     * specified by the binary name of the class.
     *
     * @param className The binary name of the action class.
     * @param parameter The parameter to be passed to the constructor of the action.
     */
    public fun useAction(className: BinaryClassName, parameter: Message) {
        actions.put(className, parameter)
    }

    /**
     * Instructs the CoreJvm Compiler to use
     * the [code generation action][io.spine.tools.compiler.render.RenderAction]
     * specified by the binary name of the class.
     *
     * This is a convenience method for creating an action with
     * a [StringValue][com.google.protobuf.StringValue] parameter.
     *
     * @param className The binary name of the action class.
     * @param parameter The string that would be wrapped into
     *   [StringValue][com.google.protobuf.StringValue] and passed
     *   as a parameter to the constructor of the action.
     */
    public fun useAction(className: BinaryClassName, parameter: String) {
        val stringValue = stringValue { value = parameter }
        actions.put(className, stringValue)
    }

    /**
     * Instructs the CoreJvm Compiler to apply
     * [code generation actions][io.spine.tools.compiler.render.RenderAction]
     * to the code generated for messages of this group.
     *
     * @param classNames The binary names of the action class
     */
    public fun useActions(classNames: Iterable<BinaryClassName>) {
        actions.putAll(classNames.associateWith { noParameter })
    }

    /**
     * Instructs the CoreJvm Compiler to apply
     * [code generation actions][io.spine.tools.compiler.render.RenderAction]
     * to the code generated for messages of this group.
     *
     * @param classNames The binary names of the action classes
     */
    public fun useActions(vararg classNames: BinaryClassName) {
        useActions(classNames.toList())
    }

    /**
     * Obtains currently assigned codegen actions.
     */
    @VisibleForTesting
    public fun actions(): Actions {
        val collected: ActionMap = actions.get()
        check(collected.isNotEmpty()) {
            "Code generation settings instance (`$this`) does not declare any actions." +
                    " Please call `useAction()` methods."
        }
        return actions {
            action.putAll(collected.pack())
        }
    }
}

