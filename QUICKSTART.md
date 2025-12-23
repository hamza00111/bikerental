# Quick Start Guide

## Architecture

- **PostgreSQL**: Event Store (source of truth) - Command Side
- **MongoDB**: Read Models (query optimization) - Query Side

## 1. Start Databases (PostgreSQL + MongoDB)

```bash
docker-compose up -d
```

## 2. Verify Databases are Running

```bash
# Check both containers
docker-compose ps

# Verify PostgreSQL (Event Store)
docker exec -it bikerental-postgres psql -U postgres -d bikerental -c "SELECT 1;"

# Verify MongoDB (Read Models)
docker exec -it bikerental-mongodb mongosh --eval "db.adminCommand('ping')"
```

## 3. Run the Application

```bash
./mvnw spring-boot:run
```

## 4. Test the Event Sourcing Flow

### Register a Bike (Command Side)

```bash
curl -X POST http://localhost:8080/api/bikes \
  -H "Content-Type: application/json" \
  -d '{
    "bikeType": "MOUNTAIN",
    "latitude": 40.7128,
    "longitude": -74.0060
  }'
```

**Expected Response:**
```json
{
  "bikeId": "bike-abc123...",
  "message": "Bike registered successfully"
}
```

### Query All Bikes (Query Side)

```bash
curl http://localhost:8080/api/bikes
```

**Expected Response:**
```json
[
  {
    "bikeId": "bike-abc123...",
    "bikeType": "MOUNTAIN",
    "latitude": 40.7128,
    "longitude": -74.006,
    "status": "AVAILABLE",
    "totalRentals": 0
  }
]
```

### Verify Event Store (PostgreSQL)

```bash
docker exec -it bikerental-postgres psql -U postgres -d bikerental -c \
  "SELECT event_type, aggregate_id, timestamp FROM event_store ORDER BY timestamp DESC LIMIT 5;"
```

You should see `BikeRegisteredEvent` in the PostgreSQL event store!

### Verify Read Model (MongoDB)

```bash
docker exec -it bikerental-mongodb mongosh bikerental --eval \
  "db.bikes.find().pretty()"
```

You should see the bike document in MongoDB!

## Event Sourcing + CQRS in Action

**What just happened:**

1. **Command** → `RegisterBikeCommand` dispatched via `CommandBus`
2. **Aggregate** → `Bike` aggregate created, generates `BikeRegisteredEvent`
3. **Event Store** → Event saved to PostgreSQL `event_store` table (JSONB) via JDBC
4. **Event Bus** → Event published to subscribers
5. **Projection** → `BikeProjection` updates MongoDB `bikes` collection via Spring Data
6. **Query** → GET request reads from MongoDB (denormalized, optimized for reads)

**Key Architecture Points:**
- PostgreSQL = Source of truth (events never change)
- MongoDB = Query optimization (can be rebuilt from events anytime)
- JDBC for writes (precise control)
- Spring Data MongoDB for reads (convenient, fast)

## Stop Services

```bash
docker-compose down
```

## Clean Up (Remove Data)

```bash
docker-compose down -v
```
