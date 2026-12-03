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

@file:JvmName("JavaFileOptions")

package io.spine.tools.core.jvm

/**
 * The name of the `java_multiple_files` Protobuf file option.
 *
 * Plugins of the CoreJvm Compiler use the name to find the option in a file header
 * and to name it in error messages when a file does not set the option as required.
 */
public const val JAVA_MULTIPLE_FILES: String = "java_multiple_files"
