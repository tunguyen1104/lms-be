# LMS Modular Monolith Architecture

## Overview

This Learning Management System (LMS) follows a **Modular Monolith** architecture pattern, which provides the benefits of modularity while maintaining the simplicity of a single deployable unit.

## Architecture Principles

### 1. Module Boundaries
Each module represents a distinct business capability and contains:
- **API Layer**: REST controllers and DTOs
- **Application Layer**: Use cases and application services
- **Domain Layer**: Entities, value objects, and domain repositories
- **Infrastructure Layer**: Repository implementations and external service integrations

### 2. Dependency Rules
- Modules can only depend on the `shared` package
- Modules **cannot** directly depend on other modules
- Cross-module communication happens through:
  - Domain events (preferred)
  - Shared interfaces
  - API calls (when necessary)

## Module Structure

```
src/main/java/com/project/lms/
├── LmsApplication.java
├── modules/
│   ├── user/                    # User Management Module
│   │   ├── api/                 # UserController, DTOs
│   │   ├── application/         # UserService (use cases)
│   │   ├── domain/              # User entity, UserRepository interface
│   │   ├── infrastructure/      # UserRepository implementation
│   │   └── UserModuleConfiguration.java
│   ├── course/                  # Course Management Module
│   │   ├── api/                 # CourseController, DTOs
│   │   ├── application/         # CourseService (use cases)
│   │   ├── domain/              # Course entity, CourseRepository interface
│   │   ├── infrastructure/      # CourseRepository implementation
│   │   └── CourseModuleConfiguration.java
│   ├── communication/           # Messaging & Notifications Module
│   └── enrollment/              # Student Enrollment Module
├── shared/                      # Shared components across modules
│   ├── domain/                  # BaseEntity, common value objects
│   ├── infrastructure/          # DomainEventPublisher, common utilities
│   ├── events/                  # Domain event interfaces and base classes
│   └── config/                  # Shared configuration
└── infrastructure/              # Global infrastructure concerns
    ├── persistence/             # Database configuration
    ├── security/                # Security configuration
    ├── web/                     # Web configuration
    └── messaging/               # Event handling
```

## Domain Modules

### User Module
**Responsibility**: User management, authentication, and authorization
- **Entities**: User, UserRole
- **Use Cases**: Create user, authenticate, update profile, manage roles
- **API**: `/api/users/*`

### Course Module
**Responsibility**: Course creation, management, and content delivery
- **Entities**: Course, CourseModule, CourseStatus
- **Use Cases**: Create course, publish course, manage modules, archive course
- **API**: `/api/courses/*`

### Assessment Module (Future)
**Responsibility**: Quizzes, assignments, and grading
- **Entities**: Assessment, Question, Submission, Grade
- **Use Cases**: Create assessment, submit answers, grade submissions
- **API**: `/api/assessments/*`

### Communication Module (Future)
**Responsibility**: Messaging, notifications, and announcements
- **Entities**: Message, Notification, Announcement
- **Use Cases**: Send message, create announcement, manage notifications
- **API**: `/api/communications/*`

### Enrollment Module (Future)
**Responsibility**: Student enrollment and course management
- **Entities**: Enrollment, StudentProgress
- **Use Cases**: Enroll student, track progress, manage prerequisites
- **API**: `/api/enrollments/*`

## Shared Components

### Domain
- `BaseEntity`: Common entity properties (ID, timestamps, version)
- Common value objects and domain primitives

### Events
- `DomainEvent`: Interface for all domain events
- `BaseDomainEvent`: Base implementation for domain events
- `DomainEventPublisher`: Publishes events across modules

### Infrastructure
- Database configuration
- Security configuration
- Web configuration
- Common utilities and helpers

## Module Communication Patterns

### 1. Domain Events (Recommended)
```java
// When a user is created, publish an event
@EventListener
public void handleUserCreated(UserCreatedEvent event) {
    // Other modules can listen and react
}
```

### 2. Shared Interfaces
```java
// Define contracts in shared package
public interface UserLookupService {
    Optional<UserDto> findById(UUID userId);
}
```

### 3. Direct API Calls (Last Resort)
Only when synchronous communication is absolutely necessary.

## Development Guidelines

### 1. Adding New Modules
1. Create the module directory structure
2. Define domain entities and repositories
3. Implement application services
4. Create API controllers
5. Add module configuration class
6. Import configuration in `LmsApplication`

### 2. Module Dependencies
- ✅ **Allowed**: Module → Shared
- ✅ **Allowed**: Module → Infrastructure (database, security)
- ❌ **Not Allowed**: Module → Module
- ❌ **Not Allowed**: Shared → Module

### 3. Testing Strategy
- **Unit Tests**: Test each layer independently
- **Integration Tests**: Test module boundaries and database interactions
- **API Tests**: Test REST endpoints
- **Architecture Tests**: Validate dependency rules using ArchUnit

### 4. Database Schema
Each module manages its own database tables:
- `users` table (User module)
- `courses`, `course_modules` tables (Course module)
- Cross-module relationships use IDs, not foreign keys

## Benefits of This Architecture

1. **Modularity**: Clear separation of concerns
2. **Testability**: Each module can be tested independently
3. **Team Autonomy**: Different teams can work on different modules
4. **Evolution Path**: Can be split into microservices later if needed
5. **Deployment Simplicity**: Single deployable unit
6. **Shared Resources**: Database connections, security, caching shared across modules

## Migration Path to Microservices

If needed, modules can be extracted to microservices:
1. Extract module to separate service
2. Replace domain events with message queues
3. Replace shared database with service-specific databases
4. Replace direct dependencies with HTTP/gRPC calls

## Configuration

Each module has its own configuration class that:
- Configures component scanning for the module
- Sets up JPA repositories and entities
- Defines module-specific beans

The main application imports all module configurations ensuring proper initialization.