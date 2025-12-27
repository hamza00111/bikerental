package com.hsamid.bikerental.architecture;

import com.hsamid.bikerental.common.domain.AggregateRoot;
import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * ArchUnit tests to enforce architectural rules and constraints.
 * These tests ensure that the modular monolith maintains proper boundaries
 * before potentially splitting into separate modules/services.
 */
@DisplayName("Architecture Tests")
class ArchitectureTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.hsamid.bikerental");
    }

    @Nested
    @DisplayName("Layered Architecture (Hexagonal/Ports & Adapters)")
    class LayeredArchitectureTests {

        @Test
        @DisplayName("Domain layer should not depend on application or infrastructure layers")
        void domainShouldNotDependOnApplicationOrInfrastructure() {
            ArchRule rule = noClasses()
                    .that().resideInAnyPackage("..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..application..",
                            "..infrastructure..",
                            "..api.."
                    )
                    .because("Domain layer should be independent of application and infrastructure concerns");

            rule.check(classes);
        }

        @Test
        @DisplayName("Domain layer should not depend on Spring Framework")
        void domainShouldNotDependOnSpring() {
            ArchRule rule = noClasses()
                    .that().resideInAnyPackage("..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework..",
                            "jakarta.."
                    )
                    .because("Domain should be framework-agnostic");

            rule.check(classes);
        }

        @Test
        @DisplayName("Application layer can depend on domain but not on infrastructure")
        void applicationCanDependOnDomainButNotInfrastructure() {
            ArchRule rule = noClasses()
                    .that().resideInAnyPackage("..application..")
                    .should().dependOnClassesThat().resideInAnyPackage("..infrastructure..")
                    .because("Application layer should not depend on infrastructure implementation details");

            rule.check(classes);
        }
    }

    @Nested
    @DisplayName("Bounded Context Isolation")
    class BoundedContextTests {

        @Test
        @DisplayName("Bike context should not depend on User context internals")
        void bikeContextShouldNotDependOnUserInternals() {
            ArchRule rule = noClasses()
                    .that().resideInAPackage("..bike..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..user..domain..",
                            "..user..application..",
                            "..user..infrastructure.."
                    )
                    .because("Bounded contexts should not depend on each other's internal implementation");

            rule.check(classes);
        }

        @Test
        @DisplayName("User context should not depend on Bike context internals")
        void userContextShouldNotDependOnBikeInternals() {
            ArchRule rule = noClasses()
                    .that().resideInAPackage("..user..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..bike..domain..",
                            "..bike..application..",
                            "..bike..infrastructure.."
                    )
                    .because("Bounded contexts should not depend on each other's internal implementation");

            rule.check(classes);
        }

        @Test
        @DisplayName("Bounded contexts should only communicate through common package")
        void boundedContextsShouldOnlyCommunicateThroughCommon() {
            ArchRule rule = classes()
                    .that().resideInAnyPackage("..bike..", "..user..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "..bike..",
                            "..user..",
                            "..common..",
                            "java..",
                            "org.springframework..",
                            "jakarta..",
                            "lombok..",
                            "org.slf4j..",
                            "com.fasterxml..",
                            "org.apache.avro..", // Apache Avro library
                            "com.hsamid.bikerental.avro.." // Generated Avro classes
                    )
                    .because("Bounded contexts should be isolated from each other");

            rule.check(classes);
        }

    }

    @Nested
    @DisplayName("Naming Conventions")
    class NamingConventionTests {

        @Test
        @DisplayName("Commands should end with 'Command'")
        void commandsShouldEndWithCommand() {
            ArchRule rule = classes()
                    .that().implement(Command.class)
                    .should().haveSimpleNameEndingWith("Command")
                    .because("Commands should follow naming convention *Command");

            rule.check(classes);
        }

        @Test
        @DisplayName("Events should end with 'Event'")
        void eventsShouldEndWithEvent() {
            ArchRule rule = classes()
                    .that().areAssignableTo(DomainEvent.class)
                    .and().areNotAssignableFrom(DomainEvent.class) // Exclude the base class itself
                    .should().haveSimpleNameEndingWith("Event")
                    .because("Events should follow naming convention *Event");

            rule.check(classes);
        }

        @Test
        @DisplayName("Command handlers should end with 'CommandHandler'")
        void commandHandlersShouldEndWithCommandHandler() {
            ArchRule rule = classes()
                    .that().resideInAnyPackage("..application..")
                    .and().haveSimpleNameContaining("Handler")
                    .should().haveSimpleNameEndingWith("CommandHandler")
                    .because("Command handlers should follow naming convention *CommandHandler");

            rule.check(classes);
        }

        @Test
        @DisplayName("Controllers should end with 'Controller'")
        void controllersShouldEndWithController() {
            ArchRule rule = classes()
                    .that().resideInAnyPackage("..api..")
                    .and().areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
                    .should().haveSimpleNameEndingWith("Controller")
                    .because("Controllers should follow naming convention *Controller");

            rule.check(classes);
        }
    }

    @Nested
    @DisplayName("Package Structure")
    class PackageStructureTests {

        @Test
        @DisplayName("Commands should reside in .domain.commands package")
        void commandsShouldResideInCommandsPackage() {
            ArchRule rule = classes()
                    .that().implement(Command.class)
                    .should().resideInAPackage("..domain.commands")
                    .because("Commands should be in domain.commands package");

            rule.check(classes);
        }

        @Test
        @DisplayName("Events should reside in .domain.events package")
        void eventsShouldResideInEventsPackage() {
            ArchRule rule = classes()
                    .that().areAssignableTo(DomainEvent.class)
                    .and().areNotAssignableFrom(DomainEvent.class) // Exclude the base class
                    .should().resideInAPackage("..domain.events")
                    .because("Events should be in domain.events package");

            rule.check(classes);
        }

        @Test
        @DisplayName("Aggregates should reside in .domain package")
        void aggregatesShouldResideInDomainPackage() {
            ArchRule rule = classes()
                    .that().areAssignableTo(AggregateRoot.class)
                    .and().areNotAssignableFrom(AggregateRoot.class) // Exclude the base class
                    .should().resideInAPackage("..domain")
                    .because("Aggregates should be in domain package");

            rule.check(classes);
        }

        @Test
        @DisplayName("Command handlers should reside in .application package")
        void commandHandlersShouldResideInApplicationPackage() {
            ArchRule rule = classes()
                    .that().haveSimpleNameEndingWith("CommandHandler")
                    .should().resideInAPackage("..application..")
                    .because("Command handlers should be in application package");

            rule.check(classes);
        }

        @Test
        @DisplayName("Controllers should reside in .api package")
        void controllersShouldResideInApiPackage() {
            ArchRule rule = classes()
                    .that().haveSimpleNameEndingWith("Controller")
                    .and().areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
                    .should().resideInAPackage("..api..")
                    .because("Controllers should be in api package");

            rule.check(classes);
        }
    }

    @Nested
    @DisplayName("DDD Rules")
    class DddRuleTests {

        @Test
        @DisplayName("Aggregates should extend AggregateRoot")
        void aggregatesShouldExtendAggregateRoot() {
            ArchRule rule = classes()
                    .that().resideInAPackage("..domain")
                    .and().haveSimpleNameNotEndingWith("Event")
                    .and().haveSimpleNameNotEndingWith("Command")
                    .and().haveSimpleNameNotEndingWith("Exception")
                    .and().areNotInterfaces()
                    .and().areNotEnums()
                    .and().areNotRecords()
                    .and().areNotAnnotatedWith("lombok.Value")
                    .and().haveNameMatching(".*\\.(Bike|User|Rental|Payment)")
                    .should().beAssignableTo(AggregateRoot.class)
                    .because("Domain aggregates should extend AggregateRoot");

            rule.check(classes);
        }

        @Test
        @DisplayName("Events should extend DomainEvent")
        void eventsShouldExtendDomainEvent() {
            ArchRule rule = classes()
                    .that().haveSimpleNameEndingWith("Event")
                    .and().resideInAPackage("..domain.events")
                    .should().beAssignableTo(DomainEvent.class)
                    .because("Events should extend DomainEvent");

            rule.check(classes);
        }

        @Test
        @DisplayName("Commands should implement Command interface")
        void commandsShouldImplementCommand() {
            ArchRule rule = classes()
                    .that().haveSimpleNameEndingWith("Command")
                    .and().resideInAPackage("..domain.commands")
                    .and().areNotInterfaces() // Exclude sealed command interfaces like BikeCommand, UserCommand
                    .should().implement(Command.class)
                    .because("Commands should implement Command interface (or sealed command sub-interface)");

            rule.check(classes);
        }

        @Test
        @DisplayName("Value objects should be records, enums, or immutable")
        void valueObjectsShouldBeRecordsOrImmutable() {
            ArchRule rule = classes()
                    .that().resideInAnyPackage("..valueobjects..")
                    .should().beRecords()
                    .orShould().beEnums()
                    .orShould().beAnnotatedWith("lombok.Value")
                    .because("Value objects should be immutable (records, enums, or @Value)");

            rule.check(classes);
        }

        @Test
        @DisplayName("Domain exceptions should reside in .domain.exception package")
        void domainExceptionsShouldResideInExceptionPackage() {
            ArchRule rule = classes()
                    .that().haveSimpleNameEndingWith("Exception")
                    .and().resideInAnyPackage("..domain..")
                    .should().resideInAPackage("..domain.exception")
                    .because("Domain exceptions should be in domain.exception package");

            rule.check(classes);
        }
    }

    @Nested
    @DisplayName("Dependency Rules")
    class DependencyRuleTests {

        @Test
        @DisplayName("No classes should depend on implementation classes from other contexts")
        void noClassesShouldDependOnImplementationClassesFromOtherContexts() {
            ArchRule rule = noClasses()
                    .should().dependOnClassesThat().haveNameMatching(".*\\.infrastructure\\..*Impl")
                    .because("Don't depend on concrete implementations from other contexts");

            rule.check(classes);
        }

        @Test
        @DisplayName("Command repositories should only be accessed from application layer")
        void commandRepositoriesShouldOnlyBeAccessedFromApplicationLayer() {
            ArchRule rule = classes()
                    .that().haveSimpleNameEndingWith("Repository")
                    .and().resideInAPackage("..command..")
                    .should().onlyBeAccessed().byAnyPackage("..application..", "..infrastructure..")
                    .allowEmptyShould(true) // No command-side repositories yet (using event store instead)
                    .because("Command side repositories should only be accessed from application or infrastructure layers");

            rule.check(classes);
        }

        @Test
        @DisplayName("Query repositories can be accessed by query API (read-only queries)")
        void queryRepositoriesCanBeAccessedByQueryApi() {
            ArchRule rule = classes()
                    .that().haveSimpleNameEndingWith("Repository")
                    .and().resideInAPackage("..query..")
                    .should().onlyBeAccessed().byAnyPackage("..query..", "..infrastructure..")
                    .because("Query side repositories can be accessed directly by query controllers (no business logic)");

            rule.check(classes);
        }

        @Test
        @DisplayName("Spring annotations should not be in domain layer")
        void springAnnotationsShouldNotBeInDomain() {
            ArchRule rule = noClasses()
                    .that().resideInAnyPackage("..domain..")
                    .should().beAnnotatedWith("org.springframework.stereotype.Component")
                    .orShould().beAnnotatedWith("org.springframework.stereotype.Service")
                    .orShould().beAnnotatedWith("org.springframework.stereotype.Repository")
                    .because("Domain should be framework-agnostic");

            rule.check(classes);
        }
    }

    @Nested
    @DisplayName("CQRS Rules")
    class CqrsRuleTests {

        @Test
        @DisplayName("Command package should be separate from query package")
        void commandShouldBeSeparateFromQuery() {
            ArchRule rule = noClasses()
                    .that().resideInAPackage("..command..")
                    .should().dependOnClassesThat().resideInAPackage("..query..")
                    .because("Command side should not depend on query side (CQRS separation)");

            rule.check(classes);
        }

        @Test
        @DisplayName("Query controllers should not use command handlers")
        void queryControllersShouldNotUseCommandHandlers() {
            ArchRule rule = noClasses()
                    .that().resideInAPackage("..query.api..")
                    .should().dependOnClassesThat().haveSimpleNameEndingWith("CommandHandler")
                    .because("Query side should not use command handlers");

            rule.check(classes);
        }

        @Test
        @DisplayName("Command controllers should not use query repositories")
        void commandControllersShouldNotUseQueryRepositories() {
            ArchRule rule = noClasses()
                    .that().resideInAPackage("..command.api..")
                    .should().dependOnClassesThat().resideInAPackage("..query.infrastructure..")
                    .because("Command side should not directly use query repositories");

            rule.check(classes);
        }
    }
}
