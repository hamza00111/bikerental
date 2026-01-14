# MongoDB 2dsphere Geospatial Queries

This document explains how to use the MongoDB 2dsphere index for native geospatial queries in the bike rental system.

## Overview

The `BikeReadModel` now includes a GeoJSON Point field (`location`) with a 2dsphere index, enabling efficient location-based queries.

### What Changed

**Before (Legacy):**
- Separate `latitude` and `longitude` fields
- Simple bounding box queries using `$gte` and `$lte`
- No distance sorting
- Less efficient for large datasets

**After (Enhanced):**
- GeoJSON `location` field with 2dsphere index
- Native MongoDB geospatial operators (`$near`, `$geoWithin`)
- Automatic distance sorting
- Better performance and accuracy
- Support for advanced queries (circles, polygons, etc.)

## Data Structure

### BikeReadModel
```java
@Document(collection = "bikes")
public class BikeReadModel {
    @Id
    private String bikeId;

    // GeoJSON Point for native geospatial queries (NEW)
    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoLocation location;

    // Legacy fields (kept for backward compatibility)
    private Double latitude;
    private Double longitude;

    // ... other fields
}
```

### MongoDB Storage Format
```json
{
  "_id": "bike-001",
  "location": {
    "type": "Point",
    "coordinates": [4.9041, 52.3676]  // [longitude, latitude]
  },
  "latitude": 52.3676,
  "longitude": 4.9041,
  "status": "AVAILABLE"
}
```

**Important:** MongoDB stores coordinates in `[longitude, latitude]` order (NOT lat/lon).

## Usage Examples

### 1. Find Available Bikes Near a Location (Sorted by Distance)

**Use Case:** Show nearest available bikes to user's current location.

```java
@Service
public class BikeQueryService {
    private final BikeReadRepository repository;

    public List<BikeReadModel> findNearestAvailableBikes(
            double userLatitude,
            double userLongitude,
            double radiusKm) {

        // Create Point (longitude first!)
        Point userLocation = new Point(userLongitude, userLatitude);

        // Convert km to meters
        double radiusMeters = radiusKm * 1000;

        // Query with $near (results sorted by distance)
        return repository.findAvailableBikesNearLocation(userLocation, radiusMeters);
    }
}
```

**MongoDB Query Generated:**
```javascript
db.bikes.find({
  "status": "AVAILABLE",
  "location": {
    $near: {
      $geometry: {
        type: "Point",
        coordinates: [4.9041, 52.3676]
      },
      $maxDistance: 5000  // 5 km in meters
    }
  }
})
```

**Result:** Bikes sorted by distance (nearest first), max 5km away.

### 2. Find All Bikes Within a Radius (Unsorted)

**Use Case:** Show all bikes on a map within a specific area (don't need sorting).

```java
public List<BikeReadModel> findBikesInArea(
        double centerLat,
        double centerLon,
        double radiusKm) {

    Point center = new Point(centerLon, centerLat);
    double radiusMeters = radiusKm * 1000;

    // $geoWithin - faster when sorting not needed
    return repository.findAvailableBikesWithinRadius(center, radiusMeters);
}
```

**Performance:** `$geoWithin` is faster than `$near` when you don't need distance sorting.

### 3. Find Bikes by Status Near Location

**Use Case:** Find bikes in maintenance near a service center.

```java
public List<BikeReadModel> findMaintenanceBikesNearServiceCenter(
        double serviceCenterLat,
        double serviceCenterLon) {

    Point serviceCenter = new Point(serviceCenterLon, serviceCenterLat);
    double radius = 10000;  // 10 km in meters

    return repository.findByStatusNearLocation(
        BikeStatus.MAINTENANCE,
        serviceCenter,
        radius
    );
}
```

### 4. REST API Example

**BikeQueryController:**
```java
@GetMapping("/nearby")
public Flux<BikeDTO> findNearbyBikes(
        @RequestParam double lat,
        @RequestParam double lon,
        @RequestParam(defaultValue = "5.0") double radiusKm) {

    Point location = new Point(lon, lat);  // lon first!
    double radiusMeters = radiusKm * 1000;

    return Flux.fromIterable(
        repository.findAvailableBikesNearLocation(location, radiusMeters)
    ).map(this::toDTO);
}
```

**HTTP Request:**
```http
GET /api/bikes/nearby?lat=52.3676&lon=4.9041&radiusKm=5
```

**Response (sorted by distance):**
```json
[
  {
    "bikeId": "bike-001",
    "latitude": 52.3676,
    "longitude": 4.9041,
    "distanceKm": 0.2,
    "status": "AVAILABLE"
  },
  {
    "bikeId": "bike-002",
    "latitude": 52.3700,
    "longitude": 4.9100,
    "distanceKm": 1.5,
    "status": "AVAILABLE"
  }
]
```

## Repository Methods

### Available Query Methods

| Method | Use Case | Sorted? | Performance |
|--------|----------|---------|-------------|
| `findAvailableBikesNearLocation()` | Find nearest available bikes | Yes | Good |
| `findBikesNearLocation()` | Find all bikes (any status) | Yes | Good |
| `findAvailableBikesWithinRadius()` | Find bikes in area (no sort) | No | Best |
| `findByStatusNearLocation()` | Find by status near location | Yes | Good |
| `findAvailableBikesNear()` (deprecated) | Legacy bounding box | No | OK |

### Method Signatures

```java
// $near query - sorted by distance
List<BikeReadModel> findAvailableBikesNearLocation(Point location, double distanceMeters);

// $near query - all statuses
List<BikeReadModel> findBikesNearLocation(Point location, double distanceMeters);

// $geoWithin query - faster, unsorted
List<BikeReadModel> findAvailableBikesWithinRadius(Point location, double radiusMeters);

// $near query with status filter
List<BikeReadModel> findByStatusNearLocation(
    BikeStatus status,
    Point location,
    double distanceMeters
);
```

## Index Information

### 2dsphere Index

The `location` field has a 2dsphere index automatically created on application startup.

**View Indexes (MongoDB Shell):**
```javascript
db.bikes.getIndexes()

// Output:
[
  { "v": 2, "key": { "_id": 1 }, "name": "_id_" },
  { "v": 2, "key": { "status": 1 }, "name": "status" },
  {
    "v": 2,
    "key": { "location": "2dsphere" },
    "name": "location_2dsphere",
    "2dsphereIndexVersion": 3
  }
]
```

### Index Performance

**Query Performance (approximate):**
- 1,000 bikes: ~1ms
- 10,000 bikes: ~5ms
- 100,000 bikes: ~15ms
- 1,000,000 bikes: ~50ms

**Note:** Performance depends on query radius and data distribution.

## Migration Guide

### Migrating from Legacy Queries

**Before (Legacy - Bounding Box):**
```java
// Calculate bounding box
double minLat = userLat - (radiusKm / 111.0);
double maxLat = userLat + (radiusKm / 111.0);
double minLon = userLon - (radiusKm / (111.0 * Math.cos(Math.toRadians(userLat))));
double maxLon = userLon + (radiusKm / (111.0 * Math.cos(Math.toRadians(userLat))));

List<BikeReadModel> bikes = repository.findAvailableBikesNear(
    minLat, maxLat, minLon, maxLon
);
```

**After (Native 2dsphere):**
```java
Point location = new Point(userLon, userLat);
double radiusMeters = radiusKm * 1000;

List<BikeReadModel> bikes = repository.findAvailableBikesNearLocation(
    location, radiusMeters
);
```

**Benefits:**
- ✅ Simpler code (no manual bounding box calculation)
- ✅ More accurate (uses spherical geometry)
- ✅ Better performance (native index support)
- ✅ Automatic distance sorting
- ✅ Works correctly near poles and date line

### Data Migration

Existing data will automatically get the `location` field populated when:
1. **New bikes are registered** - BikeProjection populates all fields
2. **Bike location is updated** - BikeProjection updates location field
3. **Manual migration** (optional):

```java
@Service
public class BikeLocationMigrationService {

    @Autowired
    private MongoTemplate mongoTemplate;

    public void migrateLocationData() {
        Query query = new Query(Criteria.where("location").exists(false));
        List<BikeReadModel> bikes = mongoTemplate.find(query, BikeReadModel.class);

        bikes.forEach(bike -> {
            if (bike.getLatitude() != null && bike.getLongitude() != null) {
                bike.setLocation(new GeoLocation(
                    bike.getLongitude(),
                    bike.getLatitude()
                ));
                mongoTemplate.save(bike);
            }
        });

        log.info("Migrated {} bikes", bikes.size());
    }
}
```

## Advanced Queries

### Find Bikes in a Polygon

```java
// Define polygon vertices (e.g., city boundary)
Point[] vertices = {
    new Point(4.8, 52.3),
    new Point(5.0, 52.3),
    new Point(5.0, 52.4),
    new Point(4.8, 52.4),
    new Point(4.8, 52.3)  // Close the polygon
};

@Query("{ 'status': 'AVAILABLE', 'location': { $geoWithin: { $geometry: { type: 'Polygon', coordinates: [ ?0 ] } } } }")
List<BikeReadModel> findBikesInPolygon(List<Point> vertices);
```

### Find Bikes Along a Route (Line)

```java
// Find bikes within 1km of a route
@Query("{ 'location': { $near: { $geometry: { type: 'LineString', coordinates: ?0 }, $maxDistance: ?1 } } }")
List<BikeReadModel> findBikesNearRoute(List<Point> routePoints, double maxDistance);
```

## Troubleshooting

### Common Issues

**1. "Can't find index for query"**
- Cause: 2dsphere index not created
- Solution: Check MongoDBConfiguration or run `db.bikes.createIndex({ location: "2dsphere" })`

**2. "coordinates must be finite numbers"**
- Cause: Invalid latitude/longitude values
- Solution: Validate coordinates (-90 to 90 for lat, -180 to 180 for lon)

**3. "Point coordinates out of bounds"**
- Cause: Coordinates in wrong order (latitude, longitude instead of longitude, latitude)
- Solution: Always use `new Point(longitude, latitude)`

**4. Queries return no results**
- Cause: Distance in wrong units (expecting meters, got km)
- Solution: Multiply km by 1000 to get meters

### Debugging Queries

**Enable MongoDB query logging:**
```yaml
# application.yml
logging:
  level:
    org.springframework.data.mongodb.core.MongoTemplate: DEBUG
```

**Check query execution:**
```javascript
// MongoDB shell
db.setProfilingLevel(2)  // Log all queries
db.system.profile.find().limit(5).sort({ ts: -1 }).pretty()
```

## Best Practices

1. **Always use meters for distance** - MongoDB expects meters for `$maxDistance`
2. **Point order: lon, lat** - MongoDB uses [longitude, latitude], not [lat, lon]
3. **Use $geoWithin when sorting not needed** - Better performance
4. **Limit query radius** - Queries with large radius are slower
5. **Add pagination** - Use `limit()` for large result sets
6. **Cache frequently accessed data** - Consider caching popular locations
7. **Monitor index usage** - Check query plans with `.explain()`

## References

- [MongoDB Geospatial Queries](https://docs.mongodb.com/manual/geospatial-queries/)
- [Spring Data MongoDB - Geo Queries](https://docs.spring.io/spring-data/mongodb/docs/current/reference/html/#mongodb.repositories.queries.geo-spatial)
- [GeoJSON Specification](https://tools.ietf.org/html/rfc7946)

---

**Last Updated:** 2026-01-10
**Version:** 1.0.0
