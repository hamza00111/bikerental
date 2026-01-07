# DDD Architecture Analysis - Bike Rental System

## Executive Summary

This document analyzes the current architecture from a **Domain-Driven Design (DDD)** perspective, identifying the **Core Domain**, **Supporting Subdomains**, and **Generic Subdomains**. The analysis reveals a well-structured system with proper bounded contexts, but highlights that the **Core Domain (Rental/Booking)** has not yet been implemented.

---

## 1. DOMAIN CLASSIFICATION

### 1.1 Core Domain 🎯 (NOT YET IMPLEMENTED)

**Definition**: The core domain is what makes your business unique and provides competitive advantage. It contains the most complex business logic and should receive the most investment in terms of architecture, modeling, and domain expertise.

#### **RENTAL/BOOKING DOMAIN** ❌ Not Implemented

This is the **heart of the bike rental business** and should be your core domain:

**Why this is the Core Domain:**
- **Business Differentiator**: This is what makes your company a "bike rental" business
- **Complex Business Logic**: Pricing strategies, availability algorithms, rental policies
- **Revenue Generation**: Direct impact on business profitability
- **Competitive Advantage**: Better rental experience = competitive edge

**Expected Capabilities** (to be implemented):
- **Rental Lifecycle Management**:
  - Initiate rental (reserve bike, calculate pricing)
  - Start rental (unlock bike, start billing)
  - Extend rental (dynamic pricing adjustments)
  - End rental (return bike, finalize charges)
  - Handle early returns vs. late returns

- **Pricing Engine**:
  - Hourly/daily/weekly rates
  - Dynamic pricing (demand-based, time-of-day)
  - Membership tiers and discounts
  - Surge pricing during peak hours
  - Promotional codes

- **Availability Management**:
  - Real-time bike availability
  - Reservation system (hold bikes for X minutes)
  - Predictive availability (based on typical return times)
  - Location-based availability (bikes near user)

- **Rental Policies**:
  - Maximum rental duration
  - Age restrictions
  - Deposit requirements
  - Damage assessment workflows
  - Late return penalties
  - Service area boundaries

**Expected Aggregate Root: `Rental`**
```java
// Future implementation
public class Rental extends AggregateRoot {
    private RentalId rentalId;
    private UserId userId;
    private BikeId bikeId;
    private RentalStatus status; // RESERVED, ACTIVE, COMPLETED, CANCELLED
    private Money totalCost;
    private LocalDateTime scheduledStart;
    private LocalDateTime actualStart;
    private LocalDateTime scheduledReturn;
    private LocalDateTime actualReturn;
    private Location startLocation;
    private Location endLocation;
    private PricingStrategy pricingStrategy;

    // Business operations
    public void startRental() { /* ... */ }
    public void extendRental(Duration extension) { /* ... */ }
    public void completeRental(BikeCondition condition) { /* ... */ }
    public void cancelRental(CancellationReason reason) { /* ... */ }
}
```

**Integration with Existing Domains:**
- Reads from **Bike Module** (query side) to check availability
- Publishes events that trigger state changes in **Bike Module** (e.g., `RentalStartedEvent` → marks bike as IN_USE)
- Reads from **User Module** (query side) to validate user eligibility
- Integrates with **Payment Domain** (future) for billing

---

### 1.2 Supporting Subdomains 🔧 (PARTIALLY IMPLEMENTED)

**Definition**: Supporting subdomains are necessary for the business but don't provide competitive differentiation. They still require custom implementation because off-the-shelf solutions don't fit your specific needs.

#### **1.2.1 BIKE MANAGEMENT (Fleet Management)** ✅ Implemented

**Status**: ✅ **Fully Implemented**

**Location**: `/src/main/java/com/hsamid/bikerental/bike/`

**Why this is a Supporting Subdomain:**
- Essential for operations but not a differentiator
- Supports the Core Domain (Rental) but doesn't generate direct revenue
- Important for operational efficiency, but competitors likely have similar capabilities

**Current Implementation:**

**Aggregate Root**: `Bike`
- **State Machine**:
  ```
  AVAILABLE → IN_USE → AVAILABLE
       ↓           ↓
  MAINTENANCE  RETIRED
  ```

**Business Capabilities** (Implemented):
1. **Inventory Management**:
   - Register new bikes (`RegisterBikeCommand`)
   - Retire old bikes (`RetireBikeCommand`)
   - Track bike types (MOUNTAIN, CITY, etc.)

2. **Maintenance Scheduling**:
   - Mark bikes for maintenance (`MarkBikeForMaintenanceCommand`)
   - Complete maintenance (`CompleteBikeMaintenanceCommand`)
   - State transitions enforce business rules (e.g., can't retire IN_USE bikes)

3. **Location Tracking**:
   - Update bike GPS location (`UpdateBikeLocationCommand`)
   - Haversine distance calculations (`Location.distanceTo()`)
   - Geospatial queries (MongoDB compound index on lat/lon)

4. **Lifecycle Management**:
   - Event-sourced bike lifecycle
   - Optimistic locking for concurrent updates
   - Complete audit trail via event store

**Read Model** (CQRS):
- **BikeReadModel** (MongoDB)
- Fields: `bikeId`, `bikeType`, `status`, `latitude`, `longitude`, `totalRentals`
- Indexes: bikeId (primary), status, (lat, lon) compound

**Domain Events**:
- `BikeRegisteredEvent`
- `BikeLocationUpdatedEvent`
- `BikeMarkedForMaintenanceEvent`
- `BikeMaintenanceCompletedEvent`
- `BikeRetiredEvent`

**Business Rules Enforced**:
- Only AVAILABLE bikes can go to MAINTENANCE
- Only MAINTENANCE bikes can complete maintenance
- Cannot retire IN_USE bikes
- Cannot update location of RETIRED bikes
- GPS coordinates must be valid (-90 to 90 lat, -180 to 180 lon)

**DDD Assessment**:
- ✅ Well-defined bounded context
- ✅ Rich domain model with state machine
- ✅ Proper encapsulation of business rules
- ✅ Event-sourced for complete audit trail
- ⚠️ Currently isolated - needs integration with future Rental domain

**Future Integration**:
When the Rental domain is implemented:
- `RentalStartedEvent` → triggers `Bike.markAsInUse()`
- `RentalCompletedEvent` → triggers `Bike.markAsAvailable()`
- Rental domain queries BikeReadModel for availability

---

#### **1.2.2 USER MANAGEMENT** ✅ Implemented

**Status**: ✅ **Implemented** (Registration & Verification only)

**Location**: `/src/main/java/com/hsamid/bikerental/user/`

**Why this is a Supporting Subdomain:**
- Necessary for business operations but not unique
- Supports authentication and rental processes
- Could potentially use off-the-shelf solutions (Auth0, Cognito), but custom implementation provides more control

**Current Implementation:**

**Aggregate Root**: `User`
- **State Machine**:
  ```
  NOT_VERIFIED → VERIFIED → SUSPENDED
                     ↓
               UNDER_REVIEW
  ```

**Business Capabilities** (Implemented):
1. **User Registration**:
   - Register user (`RegisterUserCommand`)
   - Email uniqueness enforcement
   - Role assignment (USER, ADMIN)
   - BCrypt password hashing

2. **Email Verification**:
   - Generate verification tokens (`GenerateVerificationTokenCommand`)
   - 24-hour token expiration
   - Verify email (`VerifyEmailCommand`)
   - Resend verification (`ResendVerificationEmailCommand`)

3. **User Lifecycle**:
   - Event-sourced user lifecycle
   - Status transitions (NOT_VERIFIED → VERIFIED)
   - Saga orchestration (`UserRegistrationSaga`)

**Read Models** (CQRS):
- **UserReadModel** (MongoDB): User profile data, verification status
- **UserCredential** (MongoDB): Password hash storage (separate for security)

**Domain Events**:
- `UserRegisteredEvent`
- `VerificationTokenGeneratedEvent`
- `UserEmailVerifiedEvent`
- `VerificationEmailSentEvent`

**Business Rules Enforced**:
- Email must be unique
- Password minimum 8 characters
- Verification token expires after 24 hours
- Cannot verify already verified users

**Process Managers (Sagas)**:
- **UserRegistrationSaga**: Orchestrates registration workflow
  ```
  UserRegisteredEvent
      ↓
  Dispatch GenerateVerificationTokenCommand
      ↓
  VerificationTokenGeneratedEvent
      ↓
  VerificationEmailNotifier sends email
  ```

**DDD Assessment**:
- ✅ Well-defined bounded context
- ✅ Event-sourced with saga orchestration
- ✅ Proper separation of concerns (credentials in separate collection)
- ⚠️ Limited user management (no profile updates, password reset, etc.)

**Missing Capabilities** (Future):
- Profile management (update name, phone, address)
- Password reset workflow
- User preferences (preferred bike types, notification settings)
- User tiers/membership levels
- Payment methods management
- Rental history (integrated with Rental domain)

**Future Integration**:
- Rental domain will query UserReadModel to validate eligibility
- User status (VERIFIED, SUSPENDED) affects rental permissions

---

### 1.3 Generic Subdomains 🔌 (IMPLEMENTED)

**Definition**: Generic subdomains solve common technical problems and don't provide business differentiation. These could be replaced with off-the-shelf solutions, libraries, or frameworks.

#### **1.3.1 AUTHENTICATION & AUTHORIZATION** ✅ Implemented

**Status**: ✅ **Implemented**

**Location**: `/src/main/java/com/hsamid/bikerental/auth/`

**Why this is Generic:**
- Common problem solved by many vendors (Auth0, Cognito, Okta)
- Standard JWT-based authentication
- No unique business logic beyond standard security patterns
- Could be replaced with third-party identity providers

**Current Implementation:**

**Domain Objects** (NOT aggregates - not event-sourced):
- **RefreshToken** (MongoDB):
  - Token rotation for security
  - Tracks IP address, user agent
  - Revocation support
  - Expiration management

- **AccessTokenClaims** (value object):
  - userId, email, roles
  - Standard JWT payload

**Business Capabilities**:
1. **Login**: Validate credentials, issue JWT + refresh token
2. **Refresh**: Rotate refresh token, issue new access token
3. **Logout**: Revoke refresh token

**AuthService Operations**:
- `login(email, password)` → Issues access + refresh tokens
- `refreshToken(refreshToken)` → Rotates tokens
- `logout(refreshToken)` → Revokes token

**Security Features**:
- JWT access tokens (short-lived)
- Refresh token rotation (invalidates old token)
- Account status validation (must be VERIFIED, not SUSPENDED)
- BCrypt password verification
- IP tracking for security auditing

**DDD Assessment**:
- ⚠️ NOT modeled as domain aggregates (no event sourcing)
- ⚠️ More of an application service than a bounded context
- ✅ Appropriately simple for a generic subdomain
- ⚠️ Could be replaced with Auth0/Cognito for less code maintenance

**Recommendation**:
- Consider migrating to managed identity provider (Auth0, AWS Cognito)
- If keeping custom: Add MFA, OAuth2, SSO support
- Currently sufficient for MVP

---

#### **1.3.2 COMMON / INFRASTRUCTURE** ✅ Implemented

**Status**: ✅ **Implemented**

**Location**: `/src/main/java/com/hsamid/bikerental/common/`

**Why this is Generic:**
- Technical infrastructure, not business logic
- Could use frameworks like Axon Framework for CQRS/Event Sourcing
- Standard patterns (event bus, command bus, event store)

**Current Implementation:**

**Subdirectories**:
1. **Domain Abstractions** (`/domain/`):
   - `AggregateRoot` - Base class for aggregates
   - `Command` - Base interface for commands
   - `DomainEvent` - Base class for events
   - `EventStore` - Interface for event persistence

2. **Application Services** (`/application/`):
   - `CommandBus` - Command dispatch
   - `CommandHandler` - Command handler interface
   - `CommandInterceptor` - Logging interceptor

3. **Messaging** (`/messaging/`):
   - `EventBus` - Pub/sub interface
   - `ResilientEventBus` - Retry + DLQ implementation
   - `EventHandler` - Event handler interface
   - `DeadLetterQueue` - Failed event storage

4. **Event Store** (`/eventstore/`):
   - `PostgresEventStore` - Event persistence in PostgreSQL
   - `AvroEventSerializer` - JSON + Avro serialization
   - Optimistic locking for concurrency

5. **Idempotency** (`/idempotency/`):
   - `IdempotencyService` - Redis-based cache
   - `CachedResponse` - HTTP response caching
   - 24-hour TTL

6. **Value Objects** (`/valueobjects/`):
   - `BikeStatus`, `BikeType`, `Location` (Bike domain)
   - `UserStatus`, `UserRole`, `VerificationToken` (User domain)

7. **Security** (`/security/`):
   - `PasswordEncoderAdapter` - BCrypt wrapper
   - JWT configuration

8. **Cross-Cutting Concerns**:
   - `Alerting` - Monitoring and alerts
   - `Logging` - Axon-style event lifecycle logging
   - `DLQ` - Dead letter queue for failed projections

**Technology Choices**:
- **Event Store**: PostgreSQL with JSONB
- **Read Models**: MongoDB
- **Idempotency Cache**: Redis
- **Event Serialization**: JSON + Avro
- **Messaging**: In-process EventBus (Kafka configured but not used)

**DDD Assessment**:
- ✅ Proper infrastructure layer separation
- ✅ Domain-agnostic abstractions
- ⚠️ Could use **Axon Framework** to reduce custom code
- ✅ Resilience patterns (retry, DLQ, idempotency)

**Recommendation**:
- Consider migrating to **Axon Framework** for:
  - Aggregate lifecycle management
  - Event sourcing infrastructure
  - Command/Event bus
  - Saga orchestration
  - Snapshot management
- Pros: Less code to maintain, battle-tested, better tooling
- Cons: Framework lock-in, learning curve

---

## 2. BOUNDED CONTEXT MAP

```
┌────────────────────────────────────────────────────────────────┐
│                    BIKE RENTAL SYSTEM                           │
└────────────────────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────────────────────┐
│                    CORE DOMAIN (Not Implemented)                  │
│  ┌────────────────────────────────────────────────────────────┐  │
│  │  RENTAL / BOOKING DOMAIN                                    │  │
│  │                                                              │  │
│  │  - Rental Lifecycle (Reserve, Start, Extend, Complete)     │  │
│  │  - Pricing Engine (Dynamic pricing, discounts)             │  │
│  │  - Availability Management (Real-time, reservations)       │  │
│  │  - Rental Policies (Duration limits, penalties)            │  │
│  │  - Damage Assessment                                        │  │
│  │                                                              │  │
│  │  Aggregate: Rental                                          │  │
│  │  Integration: Reads from Bike & User, publishes events     │  │
│  └────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────┘
                                ↓
                    (uses data from supporting domains)
                                ↓
┌──────────────────────────────────────────────────────────────────┐
│                    SUPPORTING SUBDOMAINS                          │
├───────────────────────────────┬──────────────────────────────────┤
│  BIKE MANAGEMENT (Fleet)      │  USER MANAGEMENT                 │
│  ✅ Implemented                │  ✅ Implemented (Basic)          │
│                                │                                  │
│  - Bike Inventory              │  - User Registration            │
│  - Maintenance Scheduling      │  - Email Verification           │
│  - Location Tracking           │  - User Lifecycle               │
│  - Lifecycle (Available/       │  - Role Management              │
│    InUse/Maintenance/Retired)  │  - Password Management          │
│                                │                                  │
│  Aggregate: Bike               │  Aggregate: User                │
│  Event Sourced: ✅             │  Event Sourced: ✅              │
│                                │                                  │
│  Commands: 5                   │  Commands: 4                    │
│  Events: 5                     │  Events: 4                      │
│  Read Model: BikeReadModel     │  Read Models: UserReadModel,    │
│              (MongoDB)         │    UserCredential (MongoDB)     │
└───────────────────────────────┴──────────────────────────────────┘
                                ↓
                    (uses generic infrastructure)
                                ↓
┌──────────────────────────────────────────────────────────────────┐
│                    GENERIC SUBDOMAINS                             │
├───────────────────────────────┬──────────────────────────────────┤
│  AUTHENTICATION & AUTHZ        │  COMMON / INFRASTRUCTURE        │
│  ✅ Implemented                │  ✅ Implemented                  │
│                                │                                  │
│  - Login / Logout              │  - CQRS (CommandBus)            │
│  - JWT Access Tokens           │  - Event Sourcing (EventStore)  │
│  - Refresh Token Rotation      │  - Event Bus (pub/sub)          │
│  - Account Validation          │  - Idempotency (Redis)          │
│                                │  - Dead Letter Queue            │
│  Domain Objects:               │  - Retry Logic                  │
│  - RefreshToken (MongoDB)      │  - Distributed Tracing          │
│  - NOT event-sourced           │  - Axon-style Logging           │
│                                │  - Password Encoding            │
│  Service: AuthService          │                                 │
│  Could replace with: Auth0,    │  Could replace with: Axon       │
│  Cognito, Okta                 │  Framework, Eventuate           │
└───────────────────────────────┴──────────────────────────────────┘
```

---

## 3. CONTEXT RELATIONSHIPS & INTEGRATION PATTERNS

### 3.1 Current Integrations (Implemented)

#### **User → Auth** (Conformist)
- **Pattern**: Shared Kernel (read models)
- **Flow**:
  - Auth reads from `UserReadModel` (MongoDB) to validate account status
  - Auth reads from `UserCredential` (MongoDB) to verify password
- **Coupling**: Tight coupling via shared MongoDB collections
- **Relationship**: Auth is a **Conformist** - depends on User's read model structure

#### **User Module → User Module** (Internal)
- **Pattern**: Saga orchestration
- **Flow**:
  - `UserRegistrationSaga` listens to `UserRegisteredEvent`
  - Saga dispatches `GenerateVerificationTokenCommand`
  - Command handled by `UserCommandHandler`
- **Integration**: In-process EventBus

#### **Common → All Modules** (Published Language)
- **Pattern**: Generic infrastructure layer
- **Flow**: All modules depend on common abstractions
  - `AggregateRoot`, `DomainEvent`, `Command`
  - `CommandBus`, `EventBus`, `EventStore`
- **Relationship**: Common provides **Published Language** (shared abstractions)

---

### 3.2 Missing Integrations (To Be Implemented)

#### **Rental → Bike** (Customer-Supplier)
**Pattern**: Event-driven integration (loose coupling)

**Flow** (future):
```
1. User initiates rental
   → Rental.startRental()
   → RentalStartedEvent published

2. Bike module listens to RentalStartedEvent
   → Bike.markAsInUse()
   → BikeMarkedAsInUseEvent published

3. Rental module updates read model
   → RentalReadModel shows bike is IN_USE

4. User completes rental
   → Rental.completeRental()
   → RentalCompletedEvent published

5. Bike module listens to RentalCompletedEvent
   → Bike.markAsAvailable()
   → BikeMarkedAsAvailableEvent published
```

**Read Side** (future):
- Rental domain queries `BikeReadModel` (MongoDB) to find available bikes
- Bike domain owns the write model; Rental is read-only consumer

**DDD Pattern**: **Customer-Supplier**
- Rental (Customer) depends on Bike (Supplier)
- Bike provides API/events for Rental to consume
- Bike doesn't know about Rental (loose coupling)

---

#### **Rental → User** (Customer-Supplier)
**Pattern**: Query-based integration

**Flow** (future):
```
1. User initiates rental
   → Rental.startRental()
   → Check UserReadModel for eligibility
      - Is user VERIFIED?
      - Is user not SUSPENDED?
      - Does user have payment method?

2. If eligible:
   → Create Rental aggregate
   → RentalStartedEvent published

3. If not eligible:
   → Throw UserNotEligibleException
```

**Read Side**:
- Rental domain queries `UserReadModel` (MongoDB) read-only
- User domain owns the write model
- No events flow from Rental to User (one-way dependency)

**DDD Pattern**: **Customer-Supplier**
- Rental (Customer) depends on User (Supplier)
- User provides read model for Rental to query
- User doesn't know about Rental

---

#### **Rental → Payment** (Customer-Supplier) - Not Yet Designed
**Pattern**: Event-driven saga

**Flow** (future):
```
1. Rental completed
   → RentalCompletedEvent published

2. PaymentSaga listens
   → Dispatch ChargeUserCommand
   → Payment module charges user

3. Payment succeeded
   → PaymentSucceededEvent published
   → RentalSaga marks rental as PAID

4. Payment failed
   → PaymentFailedEvent published
   → RentalSaga marks rental as PAYMENT_PENDING
   → Send notification to user
```

**Saga Orchestration**:
- `RentalPaymentSaga` coordinates the workflow
- Handles compensation (e.g., retry failed payments)

---

## 4. ARCHITECTURAL ASSESSMENT

### 4.1 Strengths ✅

1. **Proper Bounded Contexts**:
   - Clear separation between Bike, User, Auth modules
   - Each module has its own command/query separation
   - Well-defined aggregate boundaries

2. **CQRS Implementation**:
   - Separate command side (event-sourced) and query side (MongoDB)
   - Optimized read models for queries
   - Projections update read models from events

3. **Event Sourcing**:
   - Complete audit trail via event store
   - Time travel capabilities (replay events)
   - Proper aggregate rehydration from event streams

4. **Domain Modeling**:
   - Rich domain models (Bike, User aggregates)
   - State machines with enforced transitions
   - Business rules encapsulated in aggregates
   - Value objects for type safety (Location, BikeStatus, etc.)

5. **Resilience Patterns**:
   - Idempotency via Redis cache
   - Dead Letter Queue for failed projections
   - Retry logic with exponential backoff
   - Optimistic locking for concurrency

6. **Saga Orchestration**:
   - `UserRegistrationSaga` demonstrates process management
   - Proper correlation and causation tracking
   - Ready for complex workflows

7. **Distributed Tracing**:
   - `correlationId` tracks entire workflow
   - `causationId` links events to their cause
   - SLF4J MDC for logging context

8. **Reactive Architecture**:
   - WebFlux for non-blocking I/O
   - Mono/Flux for async operations
   - Better scalability for high-concurrency scenarios

---

### 4.2 Gaps & Concerns ⚠️

1. **Missing Core Domain**:
   - ❌ **Rental/Booking domain not implemented**
   - This is the most critical business capability
   - Current system is just supporting infrastructure

2. **Limited User Management**:
   - ⚠️ No profile updates
   - ⚠️ No password reset workflow
   - ⚠️ No membership tiers or preferences
   - ⚠️ No payment method management

3. **No Payment Integration**:
   - ❌ No billing system
   - ❌ No payment gateway integration
   - ❌ No transaction history

4. **Auth as Generic Subdomain**:
   - ⚠️ Custom implementation could be replaced with Auth0/Cognito
   - ⚠️ No MFA, OAuth2, or SSO support
   - ⚠️ Increases maintenance burden

5. **Kafka Not Utilized**:
   - ⚠️ Kafka configured but not used
   - ⚠️ In-process EventBus limits scalability
   - ⚠️ Cannot scale command and query sides independently

6. **No Cross-Module Events**:
   - ⚠️ Bike and User modules are isolated
   - ⚠️ No events flow between bounded contexts
   - ⚠️ Ready for integration but not connected yet

7. **Projection Rebuilding**:
   - ⚠️ No documented process for rebuilding projections from event store
   - ⚠️ Critical for recovering from data corruption or schema changes

8. **Testing Strategy**:
   - ❓ No visible test coverage in exploration
   - ❓ Unit tests for aggregates?
   - ❓ Integration tests for sagas?
   - ❓ End-to-end tests for API workflows?

---

## 5. STRATEGIC DDD RECOMMENDATIONS

### 5.1 Immediate Priorities (Core Domain)

#### **1. Implement Rental/Booking Domain** 🎯 HIGH PRIORITY

**Why**: This is the core business capability. Without it, you have infrastructure without a business.

**Implementation Steps**:

1. **Define Rental Aggregate**:
   ```java
   public class Rental extends AggregateRoot {
       private RentalId rentalId;
       private UserId userId;
       private BikeId bikeId;
       private RentalStatus status;
       private Money pricing;
       private RentalPeriod period;

       // Factory method
       public static Rental initiateRental(
           UserId userId,
           BikeId bikeId,
           RentalPeriod period,
           PricingStrategy strategy
       ) {
           // Business rules:
           // - User must be VERIFIED
           // - Bike must be AVAILABLE
           // - User must have valid payment method
           // - Apply pricing strategy

           return new Rental(/* ... */);
       }

       public void startRental() {
           if (status != RentalStatus.RESERVED) {
               throw new InvalidRentalStateException();
           }
           apply(new RentalStartedEvent(rentalId, bikeId, userId));
       }

       public void completeRental(BikeCondition condition) {
           if (status != RentalStatus.ACTIVE) {
               throw new InvalidRentalStateException();
           }
           apply(new RentalCompletedEvent(rentalId, condition, calculateFinalCost()));
       }
   }
   ```

2. **Define Value Objects**:
   - `RentalPeriod` (startTime, endTime, duration)
   - `Money` (amount, currency)
   - `PricingStrategy` (hourly, daily, membership)
   - `BikeCondition` (for damage assessment)
   - `RentalStatus` (RESERVED, ACTIVE, COMPLETED, CANCELLED)

3. **Define Commands**:
   - `InitiateRentalCommand` (userId, bikeId, period)
   - `StartRentalCommand` (rentalId)
   - `ExtendRentalCommand` (rentalId, extension)
   - `CompleteRentalCommand` (rentalId, bikeCondition)
   - `CancelRentalCommand` (rentalId, reason)

4. **Define Events**:
   - `RentalInitiatedEvent` (creates reservation)
   - `RentalStartedEvent` (unlocks bike)
   - `RentalExtendedEvent` (updates pricing)
   - `RentalCompletedEvent` (locks bike, triggers billing)
   - `RentalCancelledEvent` (releases bike)

5. **Implement Sagas**:
   - `RentalProcessSaga`: Orchestrates rental lifecycle
     - Listens to `RentalStartedEvent`
     - Dispatches `MarkBikeAsInUseCommand` to Bike module
     - Listens to `RentalCompletedEvent`
     - Dispatches `MarkBikeAsAvailableCommand` to Bike module
     - Dispatches `ChargeUserCommand` to Payment module

6. **Integration Points**:
   - **Rental → Bike**: Event-driven (Customer-Supplier)
   - **Rental → User**: Query-based (Customer-Supplier)
   - **Rental → Payment**: Saga-orchestrated (Customer-Supplier)

---

#### **2. Implement Pricing Engine** 💰

**Location**: Within Rental domain (could be separate module if complex)

**Responsibilities**:
- Calculate rental cost based on:
  - Duration (hourly/daily/weekly rates)
  - Bike type (premium bikes cost more)
  - Demand (surge pricing during peak hours)
  - User tier (discounts for members)
  - Promotions (promo codes)

**Implementation**:
```java
public interface PricingStrategy {
    Money calculatePrice(RentalPeriod period, BikeType bikeType, UserTier tier);
}

public class StandardPricingStrategy implements PricingStrategy {
    private final RateCard rateCard;

    @Override
    public Money calculatePrice(RentalPeriod period, BikeType bikeType, UserTier tier) {
        Money baseRate = rateCard.getRateFor(bikeType);
        Money durationCost = baseRate.multiply(period.hours());
        Money discount = tier.getDiscountRate();
        return durationCost.apply(discount);
    }
}

public class DynamicPricingStrategy implements PricingStrategy {
    private final DemandForecaster demandForecaster;

    @Override
    public Money calculatePrice(RentalPeriod period, BikeType bikeType, UserTier tier) {
        Money baseRate = calculateBaseRate(bikeType);
        double demandMultiplier = demandForecaster.getSurgeMultiplier(period);
        return baseRate.multiply(period.hours()).multiply(demandMultiplier).apply(tier.getDiscountRate());
    }
}
```

**Value Objects**:
- `Money` (amount, currency)
- `RateCard` (rates per bike type)
- `UserTier` (STANDARD, PREMIUM, GOLD)
- `PromotionCode` (code, discount, expiration)

---

### 5.2 Medium Priority (Supporting Domains)

#### **3. Enhance User Management** 👤

**Missing Features**:
- Profile updates (name, phone, address)
- Password reset workflow
- User preferences (preferred bike types, notification settings)
- Membership tiers (STANDARD, PREMIUM, GOLD)
- Payment method management
- Rental history (read from Rental domain)

**New Commands**:
- `UpdateUserProfileCommand`
- `RequestPasswordResetCommand`
- `ResetPasswordCommand`
- `UpdateUserPreferencesCommand`
- `UpgradeMembershipCommand`

**New Events**:
- `UserProfileUpdatedEvent`
- `PasswordResetRequestedEvent`
- `PasswordResetEvent`
- `MembershipUpgradedEvent`

---

#### **4. Implement Payment Domain** 💳

**New Bounded Context**: Payment

**Aggregate**: `Payment`

**Responsibilities**:
- Process rental charges
- Handle refunds (for cancellations)
- Track transaction history
- Integrate with payment gateway (Stripe, PayPal)

**Commands**:
- `ChargeUserCommand` (rentalId, amount)
- `RefundPaymentCommand` (paymentId, reason)

**Events**:
- `PaymentSucceededEvent`
- `PaymentFailedEvent`
- `RefundIssuedEvent`

**Integration**:
- Listens to `RentalCompletedEvent` from Rental domain
- Publishes `PaymentSucceededEvent` consumed by Rental domain

---

### 5.3 Low Priority (Generic Domains)

#### **5. Consider Replacing Auth with Managed Service** 🔐

**Options**:
- **Auth0**: Comprehensive identity platform
- **AWS Cognito**: AWS-native, integrates with AWS services
- **Okta**: Enterprise-grade identity management

**Benefits**:
- Less code to maintain
- MFA, OAuth2, SSO out of the box
- Better security (managed by experts)
- Compliance (SOC2, GDPR)

**Trade-offs**:
- Vendor lock-in
- Monthly costs
- Less control over auth flow

**Recommendation**: Migrate after MVP, unless team lacks security expertise.

---

#### **6. Migrate to Axon Framework** ⚙️

**Current State**: Custom CQRS/Event Sourcing implementation

**Axon Framework Provides**:
- Aggregate lifecycle management
- Event store with snapshots
- Command/Query/Event buses
- Saga orchestration
- Distributed tracing
- Monitoring and tooling (Axon Server)

**Benefits**:
- Less boilerplate code
- Battle-tested infrastructure
- Built-in scalability (Axon Server)
- Better developer experience

**Trade-offs**:
- Framework lock-in
- Learning curve
- Migration effort

**Recommendation**: Evaluate after implementing Rental domain. If custom code becomes maintenance burden, consider migration.

---

## 6. INTEGRATION ARCHITECTURE (TARGET STATE)

```
┌─────────────────────────────────────────────────────────────┐
│                      API GATEWAY                             │
│  - Rate Limiting                                             │
│  - Authentication (JWT validation)                           │
│  - Request routing                                           │
└────────────────┬────────────────────────────────────────────┘
                 │
    ┌────────────┼────────────┬────────────────┐
    │            │            │                │
┌───▼────┐  ┌───▼────┐  ┌───▼────┐      ┌───▼────┐
│ Rental │  │  Bike  │  │  User  │      │  Auth  │
│ Module │  │ Module │  │ Module │      │ Module │
└───┬────┘  └───┬────┘  └───┬────┘      └───┬────┘
    │           │           │                │
    │   ┌───────┼───────────┼────────────────┤
    │   │       │           │                │
    └───▼───────▼───────────▼────────────────▼──┐
        │      KAFKA EVENT BUS (Future)          │
        │  - Topic: bike-events                  │
        │  - Topic: user-events                  │
        │  - Topic: rental-events                │
        │  - Topic: payment-events               │
        └────────────────────────────────────────┘
                        │
        ┌───────────────┼───────────────┐
        │               │               │
    ┌───▼────┐      ┌──▼─────┐     ┌──▼─────┐
    │ Rental │      │  Bike  │     │  User  │
    │  Saga  │      │  Proj  │     │  Proj  │
    └───┬────┘      └───┬────┘     └───┬────┘
        │               │               │
        │   Commands    │   Read Models │
        └───────────────┼───────────────┘
                        │
            ┌───────────┴───────────┐
            │                       │
     ┌──────▼──────┐       ┌───────▼──────┐
     │  PostgreSQL │       │   MongoDB    │
     │ Event Store │       │ Read Models  │
     └─────────────┘       └──────────────┘
```

**Event Flow** (Target):
1. User initiates rental → API Gateway → Rental Module
2. Rental module publishes `RentalStartedEvent` → Kafka
3. Bike module consumes event → Updates bike status to IN_USE
4. Payment saga consumes event → Charges user
5. All modules update their read models (MongoDB)

**Benefits of Kafka Integration**:
- **Scalability**: Modules can scale independently
- **Resilience**: Events persisted in Kafka (replay capability)
- **Loose Coupling**: Modules don't know about each other
- **Event Sourcing**: Kafka as distributed event store

---

## 7. TACTICAL DDD PATTERNS SUMMARY

### Current Implementation

| Pattern | Bike Module | User Module | Auth Module | Rental Module |
|---------|-------------|-------------|-------------|---------------|
| **Aggregate** | ✅ Bike | ✅ User | ❌ No aggregate | ❌ Not implemented |
| **Entity** | ✅ Bike | ✅ User | ✅ RefreshToken | ❌ |
| **Value Object** | ✅ Location, BikeStatus, BikeType | ✅ VerificationToken, Email, UserStatus | ✅ AccessTokenClaims | ❌ |
| **Domain Event** | ✅ 5 events | ✅ 4 events | ❌ No events | ❌ |
| **Command** | ✅ 5 commands | ✅ 4 commands | ❌ Service methods | ❌ |
| **Repository** | ✅ EventStore + MongoDB | ✅ EventStore + MongoDB | ✅ MongoDB only | ❌ |
| **Factory** | ✅ Bike.register() | ✅ User.register() | ❌ | ❌ |
| **Saga/Process Manager** | ❌ | ✅ UserRegistrationSaga | ❌ | ❌ |
| **Anti-Corruption Layer** | ❌ | ❌ | ❌ | ❌ |
| **Event Sourcing** | ✅ | ✅ | ❌ | ❌ |
| **CQRS** | ✅ | ✅ | ⚠️ Partial | ❌ |

---

## 8. CONCLUSION & NEXT STEPS

### Current State Assessment

**What You Have** ✅:
- Solid technical foundation (CQRS, Event Sourcing, Event Bus)
- Two well-designed supporting subdomains (Bike, User)
- Generic authentication infrastructure
- Resilience patterns (idempotency, DLQ, retry)
- Proper bounded contexts with clear separation

**What You're Missing** ❌:
- **Core Domain**: Rental/Booking functionality (the business!)
- Payment integration
- Cross-module event flows
- Kafka utilization for scalability
- Comprehensive user management

---

### Recommended Implementation Order

#### **Phase 1: Core Domain (4-6 weeks)**
1. ✅ Design Rental aggregate and state machine
2. ✅ Implement Rental commands and events
3. ✅ Build RentalProcessSaga for orchestration
4. ✅ Integrate Rental with Bike (event-driven)
5. ✅ Integrate Rental with User (query-based)
6. ✅ Build Rental read models and query APIs

#### **Phase 2: Pricing & Business Logic (2-3 weeks)**
7. ✅ Implement PricingStrategy interface
8. ✅ Build StandardPricingStrategy (fixed rates)
9. ✅ Build DynamicPricingStrategy (surge pricing)
10. ✅ Add membership tiers to User domain
11. ✅ Implement promotion code system

#### **Phase 3: Payment Integration (2-3 weeks)**
12. ✅ Design Payment bounded context
13. ✅ Integrate with Stripe/PayPal
14. ✅ Implement payment commands and events
15. ✅ Build payment saga for rental completion
16. ✅ Handle refunds and failed payments

#### **Phase 4: Kafka Integration (1-2 weeks)**
17. ✅ Configure Kafka topics (bike-events, user-events, rental-events)
18. ✅ Replace in-process EventBus with KafkaEventBus
19. ✅ Implement event serialization with Avro
20. ✅ Test cross-module event flows

#### **Phase 5: Enhancements (Ongoing)**
21. ⚠️ Add user profile management
22. ⚠️ Implement password reset workflow
23. ⚠️ Build rental history and analytics
24. ⚠️ Add location-based bike search
25. ⚠️ Implement notification system

---

### DDD Maturity Roadmap

**Current Maturity**: **Level 2 - Tactical DDD**
- ✅ Proper aggregates and entities
- ✅ Domain events and commands
- ✅ Event sourcing and CQRS
- ⚠️ Missing core domain

**Target Maturity**: **Level 3 - Strategic DDD**
- ✅ Clear core domain identification
- ✅ Proper bounded context relationships
- ✅ Anti-corruption layers where needed
- ✅ Event-driven architecture with Kafka
- ✅ Full saga orchestration

**Long-term Goal**: **Level 4 - Evolutionary Architecture**
- ⚠️ Microservices deployment (if needed)
- ⚠️ Event-driven microservices with Kafka
- ⚠️ CQRS at scale (separate read/write databases)
- ⚠️ Distributed tracing (OpenTelemetry)

---

## APPENDIX A: DDD Pattern Glossary

### Strategic Patterns

- **Core Domain**: The main business differentiator; where you invest the most
- **Supporting Subdomain**: Necessary but not differentiating; custom implementation
- **Generic Subdomain**: Common problems; use off-the-shelf solutions
- **Bounded Context**: Explicit boundary around a domain model
- **Context Map**: Diagram showing relationships between bounded contexts

### Tactical Patterns

- **Aggregate**: Cluster of entities with a root entity; consistency boundary
- **Entity**: Object with identity that persists over time
- **Value Object**: Immutable object defined by its attributes (no identity)
- **Domain Event**: Something that happened in the domain (past tense)
- **Command**: Request to perform an action (imperative)
- **Repository**: Abstraction for persisting and retrieving aggregates
- **Factory**: Creates complex aggregates
- **Saga/Process Manager**: Orchestrates long-running business processes
- **Anti-Corruption Layer**: Protects your domain from external models

### Context Relationships

- **Shared Kernel**: Two contexts share a common model (tight coupling)
- **Customer-Supplier**: Downstream (customer) depends on upstream (supplier)
- **Conformist**: Downstream accepts upstream's model without translation
- **Anti-Corruption Layer**: Downstream translates upstream's model
- **Published Language**: Upstream publishes well-documented model for consumers
- **Separate Ways**: Contexts are independent (no integration)

---

## APPENDIX B: Architecture Decision Records (ADRs)

### ADR-001: Use Event Sourcing for Core Domains
**Status**: ✅ Accepted
**Context**: Need complete audit trail and time-travel capabilities
**Decision**: Use event sourcing for Bike and User aggregates
**Consequences**: More complex but provides full history and flexibility

### ADR-002: Use CQRS for Read/Write Separation
**Status**: ✅ Accepted
**Context**: Different read and write performance requirements
**Decision**: Separate command side (PostgreSQL) and query side (MongoDB)
**Consequences**: Eventual consistency but optimized queries

### ADR-003: Use In-Process Event Bus (Temporary)
**Status**: ⚠️ Temporary
**Context**: Kafka configured but not yet utilized
**Decision**: Use in-process EventBus for MVP
**Consequences**: Simpler initially but limits scalability; migrate to Kafka later

### ADR-004: Custom Auth Implementation
**Status**: ⚠️ Under Review
**Context**: Need authentication for user access
**Decision**: Build custom JWT-based auth
**Consequences**: Full control but more maintenance; consider Auth0/Cognito later

### ADR-005: MongoDB for Read Models
**Status**: ✅ Accepted
**Context**: Need flexible schema for read models
**Decision**: Use MongoDB for all read models
**Consequences**: Fast queries with flexible schema but eventual consistency

---

**Document Version**: 1.0
**Last Updated**: 2026-01-07
**Author**: DDD Architecture Review
**Status**: Living Document (update as architecture evolves)
