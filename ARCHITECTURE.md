# Architecture Overview

## Database Strategy: Polyglot Persistence

This application uses **Polyglot Persistence** - different databases for different purposes:

```
┌─────────────────────────────────────────────────────────┐
│                     Application                          │
└─────────────────────────────────────────────────────────┘
                         │
        ┌────────────────┴────────────────┐
        │                                 │
        ▼                                 ▼
┌───────────────┐                 ┌──────────────┐
│  PostgreSQL   │                 │   MongoDB    │
│  (Event Store)│                 │ (Read Models)│
│               │                 │              │
│ - JSONB events│                 │ - Documents  │
│ - ACID        │                 │ - Indexes    │
│ - Versioning  │                 │ - Fast reads │
│ - Append-only │                 │ - Flexible   │
└───────────────┘                 └──────────────┘
 Source of Truth                   Query Side
```

## Why This Separation?

### PostgreSQL for Event Store (Command Side)

**Use Case:** Storing immutable domain events

**Why PostgreSQL:**
- ✅ **ACID Transactions**: Strong consistency for event persistence
- ✅ **JSONB Support**: Native JSON storage with indexing
- ✅ **Optimistic Locking**: Version-based concurrency control
- ✅ **Relational Queries**: When we need to query event history
- ✅ **Maturity**: Battle-tested for critical data

**Why JDBC over JPA:**
- Direct SQL control for append-only operations
- No ORM overhead for immutable events
- Precise transaction boundaries
- Better performance for event replay
- No entity lifecycle management needed

**Schema:**
```sql
event_store
├── event_id         UUID       -- Unique event identifier
├── aggregate_id     VARCHAR    -- Which aggregate this belongs to
├── event_type       VARCHAR    -- BikeRegisteredEvent, etc.
├── event_version    BIGINT     -- Version for optimistic locking
├── event_data       JSONB      -- Full event payload
└── timestamp        TIMESTAMP  -- When it happened
```

### MongoDB for Read Models (Query Side)

**Use Case:** Denormalized views optimized for queries

**Why MongoDB:**
- ✅ **Document Model**: Natural fit for denormalized projections
- ✅ **Flexible Schema**: Easy to evolve read models
- ✅ **Fast Reads**: Optimized for query patterns
- ✅ **Geospatial Queries**: Built-in location-based search
- ✅ **Horizontal Scaling**: Sharding for high read throughput

**Why Spring Data MongoDB:**
- Declarative repository pattern
- Automatic index creation
- Type-safe queries
- Perfect for document-based reads

**Collection:**
```javascript
bikes
{
  "_id": "bike-123",
  "bikeType": "MOUNTAIN",
  "latitude": 40.7128,
  "longitude": -74.0060,
  "status": "AVAILABLE",
  "totalRentals": 0
}
```

## Event Sourcing Flow

### Write Path (Command Side)

```
1. POST /api/bikes
        ↓
2. RegisterBikeCommand → CommandBus
        ↓
3. BikeCommandHandler
        ↓
4. Bike Aggregate (generates BikeRegisteredEvent)
        ↓
5. PostgreSQL EventStore.saveEvents()
        ↓  (using JDBC for control)
6. INSERT INTO event_store (event_data JSONB)
```

### Read Path (Query Side)

```
1. EventBus.publish(BikeRegisteredEvent)
        ↓
2. BikeProjection.handle()
        ↓
3. Update MongoDB bikes collection
        ↓  (using Spring Data MongoDB)
4. db.bikes.insertOne({...})

---

5. GET /api/bikes
        ↓
6. BikeReadRepository.findAll()
        ↓
7. MongoDB bikes collection
```

## Key Benefits

### 1. **Separation of Concerns**
- Write operations optimized for consistency (PostgreSQL)
- Read operations optimized for performance (MongoDB)

### 2. **Independent Scaling**
- Scale PostgreSQL for write throughput
- Scale MongoDB for read throughput
- Different caching strategies

### 3. **Technology Optimization**
- Use each database's strengths
- PostgreSQL for ACID & versioning
- MongoDB for flexible documents & geospatial

### 4. **Evolution**
- Event store is immutable (never changes)
- Read models can be rebuilt or redesigned anytime
- Add new read models without touching event store

## Trade-offs

### ✅ Advantages
- Optimal performance for both reads and writes
- Clear separation between source of truth and views
- Easy to add new query patterns

### ⚠️ Challenges
- **Eventual Consistency**: Read models may lag slightly
- **Operational Complexity**: Managing two databases
- **Data Synchronization**: Ensuring projections stay updated

## Running the Stack

```bash
# Start both databases
docker-compose up -d

# Verify PostgreSQL (Event Store)
docker exec -it bikerental-postgres psql -U postgres -d bikerental -c \
  "SELECT COUNT(*) FROM event_store;"

# Verify MongoDB (Read Models)
docker exec -it bikerental-mongodb mongosh bikerental --eval \
  "db.bikes.countDocuments()"
```

## Future Enhancements

1. **Event Replay**: Rebuild MongoDB from PostgreSQL events
2. **CQRS Snapshots**: Store aggregate snapshots in PostgreSQL
3. **Geospatial Queries**: Use MongoDB's 2dsphere indexes
4. **Read Replicas**: MongoDB replicas for read scaling
5. **Event Streaming**: Kafka for distributed event bus
