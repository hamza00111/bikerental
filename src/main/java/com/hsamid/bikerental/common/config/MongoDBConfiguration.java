package com.hsamid.bikerental.common.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.data.mongodb.core.index.IndexResolver;
import org.springframework.data.mongodb.core.index.MongoPersistentEntityIndexResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

import jakarta.annotation.PostConstruct;

/**
 * MongoDB configuration for ensuring indexes are created.
 *
 * This configuration automatically creates all indexes defined in @Document entities
 * on application startup, including:
 * - @Indexed fields
 * - @CompoundIndex definitions
 * - @GeoSpatialIndexed fields (2dsphere indexes)
 *
 * Note: Custom converters are configured in MongoConvertersConfiguration
 *
 * Production Note:
 * - In production, consider creating indexes manually or via migration scripts
 * - Auto-index creation can impact startup time with large collections
 * - Disable auto-indexing in production by setting: spring.data.mongodb.auto-index-creation=false
 */
@Slf4j
@Configuration
public class MongoDBConfiguration {

    private final MongoTemplate mongoTemplate;
    private final MongoMappingContext mongoMappingContext;

    public MongoDBConfiguration(MongoTemplate mongoTemplate, MongoMappingContext mongoMappingContext) {
        this.mongoTemplate = mongoTemplate;
        this.mongoMappingContext = mongoMappingContext;
    }

    /**
     * Ensure all indexes are created on application startup.
     * This includes the 2dsphere index on BikeReadModel.location field.
     */
    @PostConstruct
    public void initIndexes() {
        log.info("Initializing MongoDB indexes...");

        IndexResolver resolver = new MongoPersistentEntityIndexResolver(mongoMappingContext);

        mongoMappingContext.getPersistentEntities()
                .forEach(entity -> {
                    Class<?> type = entity.getType();
                    IndexOperations indexOps = mongoTemplate.indexOps(type);

                    log.debug("Creating indexes for entity: {}", type.getSimpleName());

                    resolver.resolveIndexFor(type).forEach(indexDefinition -> {
                        try {
                            indexOps.ensureIndex(indexDefinition);
                            log.debug("Index created/verified: {} for {}",
                                indexDefinition.getIndexKeys(), type.getSimpleName());
                        } catch (Exception e) {
                            log.error("Failed to create index for {}: {}",
                                type.getSimpleName(), e.getMessage());
                        }
                    });
                });

        log.info("MongoDB indexes initialized successfully");
    }
}
