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

package io.spine.tools.core.jvm.tests;

import com.google.common.collect.ImmutableList;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Message;
import io.spine.base.CommandMessage;
import io.spine.base.EventMessage;
import io.spine.base.Identifier;
import io.spine.base.RejectionMessage;
import io.spine.base.SubscribableField;
import io.spine.base.UuidValue;
import io.spine.query.EntityColumn;
import io.spine.test.tools.core.jvm.stubs.CreateUser;
import io.spine.test.tools.core.jvm.stubs.CustomerName;
import io.spine.test.tools.core.jvm.stubs.CustomerNameOrBuilder;
import io.spine.test.tools.core.jvm.stubs.EducationalInstitution;
import io.spine.test.tools.core.jvm.stubs.Kindergarten;
import io.spine.test.tools.core.jvm.stubs.MFGTMessage;
import io.spine.test.tools.core.jvm.stubs.MessageEnhancedWithPrefixGenerations;
import io.spine.test.tools.core.jvm.stubs.MessageEnhancedWithRegexGenerations;
import io.spine.test.tools.core.jvm.stubs.MessageEnhancedWithSuffixGenerations;
import io.spine.test.tools.core.jvm.stubs.Movie;
import io.spine.test.tools.core.jvm.stubs.MovieTitleChanged;
import io.spine.test.tools.core.jvm.stubs.NotifyUser;
import io.spine.test.tools.core.jvm.stubs.Outer;
import io.spine.test.tools.core.jvm.stubs.UserRejection;
import io.spine.test.tools.core.jvm.stubs.DocumentMessage;
import io.spine.test.tools.core.jvm.stubs.PrefixedMessage;
import io.spine.test.tools.core.jvm.stubs.SuffixedMessage;
import io.spine.test.tools.core.jvm.stubs.RegexedMessage;
import io.spine.test.tools.core.jvm.stubs.PICreateCustomer;
import io.spine.test.tools.core.jvm.stubs.PICreateUser;
import io.spine.test.tools.core.jvm.stubs.PICustomerCommand;
import io.spine.test.tools.core.jvm.stubs.PICustomerCreated;
import io.spine.test.tools.core.jvm.stubs.PICustomerEmailReceived;
import io.spine.test.tools.core.jvm.stubs.PICustomerEvent;
import io.spine.test.tools.core.jvm.stubs.PICustomerNotified;
import io.spine.test.tools.core.jvm.stubs.PIUserCreated;
import io.spine.test.tools.core.jvm.stubs.PIUserEvent;
import io.spine.test.tools.core.jvm.stubs.PIUserNameUpdated;
import io.spine.test.tools.core.jvm.stubs.Rejections;
import io.spine.test.tools.core.jvm.stubs.School;
import io.spine.test.tools.core.jvm.stubs.TypicalIdentifier;
import io.spine.test.tools.core.jvm.stubs.University;
import io.spine.test.tools.core.jvm.stubs.UserCreated;
import io.spine.test.tools.core.jvm.stubs.UserInfo;
import io.spine.test.tools.core.jvm.stubs.UserName;
import io.spine.test.tools.core.jvm.stubs.WithUserId;
import io.spine.test.tools.core.jvm.stubs.UserNotified;
import io.spine.test.tools.core.jvm.stubs.WeatherForecast;
import io.spine.test.tools.core.jvm.stubs.Wrapped;
import io.spine.type.MessageType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@SuppressWarnings("InnerClassMayBeStatic")
@DisplayName("Core JVM Compiler should")
final class CoreJvmCompilerITest {

    private static final String PCKG = "io.spine.test.tools.core.jvm.stubs";
    private static final String EVENT_INTERFACE_FQN = PCKG + ".PICustomerEvent";
    private static final String COMMAND_INTERFACE_FQN = PCKG + ".PICustomerCommand";
    private static final String USER_COMMAND_FQN = PCKG + ".PIUserCommand";

    @Test
    @DisplayName("generate marker interfaces")
    void generateMarkerInterfaces() throws ClassNotFoundException {
        checkMarkerInterface(EVENT_INTERFACE_FQN);
    }

    @Test
    @DisplayName("implement marker interface in the generated messages")
    void implementMarkerInterfacesInGeneratedMessages() {
        assertThat(PICustomerNotified.getDefaultInstance())
             .isInstanceOf(PICustomerEvent.class);
        assertThat(PICustomerEmailReceived.getDefaultInstance())
             .isInstanceOf(PICustomerEvent.class);
    }

    @Test
    @DisplayName("implement interface in the generated messages with `IS` option")
    void implementInterfaceInGeneratedMessagesWithIsOption() {
        var event = PICustomerCreated.getDefaultInstance();
        assertThat(event).isInstanceOf(PICustomerEvent.class);

        var cmd = PICreateCustomer.getDefaultInstance();
        assertThat(cmd).isInstanceOf(PICustomerCommand.class);
    }

    @Test
    @DisplayName("use `IS` and `EVERY IS` together")
    void isAndEveryIsTogether() {
        var event1 = PIUserCreated.getDefaultInstance();
        assertThat(event1).isInstanceOf(PIUserEvent.class);
        assertThat(event1).isInstanceOf(WithUserId.class);

        var event2 = PIUserNameUpdated.getDefaultInstance();
        assertThat(event2)
                .isInstanceOf(PIUserEvent.class);
        assertThat(event2)
                .isInstanceOf(WithUserId.class);
    }

    @Test
    @DisplayName("resolve packages from src proto if the packages are not specified")
    void resolvingPackages() throws ClassNotFoundException {
        var cls = checkMarkerInterface(USER_COMMAND_FQN);
        assertThat(PICreateUser.class)
                .isAssignableTo(cls);
    }

    @Test
    @DisplayName("skip non specified message types")
    void skipNonSpecifiedMessageTypes() {
        Class<?> cls = CustomerName.class;
        List<Class<?>> interfaces = ImmutableList.copyOf(cls.getInterfaces());
        assertThat(interfaces)
                .contains(CustomerNameOrBuilder.class);
    }

    @Nested
    @DisplayName("mark")
    class MarkingWithInterfaces {

        @Test
        @DisplayName("command messages")
        void markCommandMessages() {
            assertThat(CreateUser.getDefaultInstance())
                 .isInstanceOf(CommandMessage.class);
            assertThat(NotifyUser.getDefaultInstance())
                 .isInstanceOf(CommandMessage.class);
        }

        @Test
        @DisplayName("event messages")
        void markMessages() {
            assertThat(UserCreated.getDefaultInstance())
                 .isInstanceOf(EventMessage.class);
            assertThat(UserNotified.getDefaultInstance())
                 .isInstanceOf(EventMessage.class);
        }

        @Test
        @DisplayName("rejection messages")
        void markRejectionMessages() {
            assertThat(Rejections.UserAlreadyExists.getDefaultInstance())
                 .isInstanceOf(RejectionMessage.class);
            assertThat(Rejections.UserAlreadyExists.getDefaultInstance())
                    .isInstanceOf(UserRejection.class);
        }

        @Test
        @DisplayName("mark UUID-based identifiers")
        void markUuids() {
            assertThat(TypicalIdentifier.getDefaultInstance())
                 .isInstanceOf(UuidValue.class);
        }

        @Test
        @DisplayName("messages with already existing interface types")
        @SuppressWarnings("UnnecessaryLocalVariable")
            // Compile-time verification.
        void implementHandcraftedInterfaces() {
            assertThat(Rejections.UserAlreadyExists.getDefaultInstance())
                    .isInstanceOf(UserRejection.class);
            assertFalse(Message.class.isAssignableFrom(UserRejection.class));

            var id = Identifier.newUuid();
            var message = Rejections.UserAlreadyExists.newBuilder()
                    .setId(id)
                    .build();
            UserRejection rejection = message;
            assertEquals(id, rejection.getId());
        }

        @Nested
        @DisplayName("nested message declarations by")
        class NestedMessages {

            @Test
            @DisplayName("`(is)` option")
            void markNestedTypes() {
                assertThat(Outer.Inner.class).isAssignableTo(Wrapped.class);
            }

            @Test
            @DisplayName("`(every_is)` option")
            void markEveryNested() {
                assertThat(Kindergarten.class).isAssignableTo(EducationalInstitution.class);
                assertThat(School.class).isAssignableTo(EducationalInstitution.class);
                assertThat(School.Elementary.class).isAssignableTo(EducationalInstitution.class);
                assertThat(School.HighSchool.class).isAssignableTo(EducationalInstitution.class);
                assertThat(University.class).isAssignableTo(EducationalInstitution.class);
                assertThat(University.College.class).isAssignableTo(EducationalInstitution.class);
            }
        }

        @Test
        @DisplayName("top-level message declarations as specified in `modelCompiler` settings")
        void markMessagesByFilePattern() {
            assertThat(WeatherForecast.class).isAssignableTo(DocumentMessage.class);

            // Only top-level message types should be marked.
            assertThat(WeatherForecast.Temperature.getDefaultInstance())
                    .isNotInstanceOf(DocumentMessage.class);
        }

        @Nested
        @DisplayName("a message with the interface using")
        final class MarkMessages {

            @Test
            @DisplayName("regex pattern")
            void regex() {
                assertThat(MessageEnhancedWithRegexGenerations.getDefaultInstance())
                     .isInstanceOf(RegexedMessage.class);
            }

            @Test
            @DisplayName("prefix pattern")
            void prefix() {
                assertThat(MessageEnhancedWithPrefixGenerations.getDefaultInstance())
                     .isInstanceOf(PrefixedMessage.class);
            }

            @Test
            @DisplayName("suffix pattern")
            void postfix() {
                assertThat(MessageEnhancedWithSuffixGenerations.getDefaultInstance())
                     .isInstanceOf(SuffixedMessage.class);
            }
        }
    }

    @Test
    @DisplayName("generate a custom method for a `.suffix()` pattern")
    void generateCustomPatternBasedMethod() {
        var expectedType = new MessageType(MessageEnhancedWithSuffixGenerations.getDescriptor());
        assertEquals(expectedType, MessageEnhancedWithSuffixGenerations.ownType());
    }

    @Test
    @DisplayName("generate a random UUID message")
    void generateRandomUuidMethod() {
        assertNotEquals(TypicalIdentifier.generate(), TypicalIdentifier.generate());
    }

    @Test
    @DisplayName("create instance of UUID identifier")
    void createInstanceOfUuidIdentifier() {
        var uuid = Identifier.newUuid();
        assertEquals(TypicalIdentifier.of(uuid), TypicalIdentifier.of(uuid));
    }


    @Nested
    @DisplayName("generate a custom method for a message using")
    final class GenerateMethods {

        @Test
        @DisplayName("prefix pattern")
        void prefixBasedMethod() {
            var expected = new MessageType(MessageEnhancedWithPrefixGenerations.getDescriptor());
            assertThat(MessageEnhancedWithPrefixGenerations.ownType())
                    .isEqualTo(expected);
        }

        @Test
        @DisplayName("regex pattern")
        void regexBasedMethod() {
            var expectedType = new MessageType(MessageEnhancedWithRegexGenerations.getDescriptor());
            assertThat(MessageEnhancedWithRegexGenerations.ownType())
                    .isEqualTo(expectedType);
        }

        @Test
        @DisplayName("suffix pattern")
        void suffixBasedMethod() {
            var expected = new MessageType(MessageEnhancedWithSuffixGenerations.getDescriptor());
            assertThat(MessageEnhancedWithSuffixGenerations.ownType())
                    .isEqualTo(expected);
        }
    }

    @Nested
    @DisplayName("generate a custom nested class for a message using")
    final class GenerateNestedClasses {

        @Test
        @DisplayName("prefix pattern")
        void basedOnNamePrefix() {
            Class<?> ownClass = MessageEnhancedWithPrefixGenerations.SomeNestedClass.messageClass();
            assertThat(ownClass)
                    .isEqualTo(MessageEnhancedWithPrefixGenerations.class);
        }

        @Test
        @DisplayName("regex pattern")
        void basedOnNameMatchingRegex() {
            Class<?> ownClass = MessageEnhancedWithRegexGenerations.SomeNestedClass.messageClass();
            assertThat(ownClass)
                    .isEqualTo(MessageEnhancedWithRegexGenerations.class);
        }

        @Test
        @DisplayName("suffix pattern")
        void basedOnNameSuffix() {
            Class<?> ownClass = MessageEnhancedWithSuffixGenerations.SomeNestedClass.messageClass();
            assertThat(ownClass)
                    .isEqualTo(MessageEnhancedWithSuffixGenerations.class);
        }
    }

    @Nested
    @DisplayName("generate methods using multiple factories applying")
    final class MultiFactoryGeneration {

        @Test
        @DisplayName("`UuidMethodFactory` if a message has single `uuid` field")
        void uuidMethodFactory() {
            Assertions.assertNotEquals(MFGTMessage.generate(), MFGTMessage.generate());
            var uuid = Identifier.newUuid();
            assertEquals(MFGTMessage.of(uuid), MFGTMessage.of(uuid));
        }

        @Test
        @DisplayName("a custom factory specified in the `modelCompiler/java` build settings")
        void testMethodFactory() {
            assertThat(MFGTMessage.ownType())
                    .isEqualTo(new MessageType(MFGTMessage.getDescriptor()));
        }
    }

    @Test
    @DisplayName("generate columns for a queryable entity type")
    void generateColumns() {
        EntityColumn<?, ?> column = Movie.Column.title();
        var expectedName = "title";
        assertThat(column.name().value())
                .isEqualTo(expectedName);
    }

    @Test
    @DisplayName("generate fields for a subscribable message type")
    void generateFields() {
        SubscribableField field = MovieTitleChanged.Field.oldTitle().value();
        var expectedFieldPath = "old_title.value";
        assertThat(field.getField().toString())
                .isEqualTo(expectedFieldPath);
    }

    @CanIgnoreReturnValue
    private static Class<?> checkMarkerInterface(String fqn) throws ClassNotFoundException {
        var cls = Class.forName(fqn);
        assertThat(cls.isInterface())
                .isTrue();
        assertThat(cls)
                .isAssignableTo(Message.class);

        assertThat(cls.getDeclaredMethods())
                .hasLength(0);
        return cls;
    }
}
