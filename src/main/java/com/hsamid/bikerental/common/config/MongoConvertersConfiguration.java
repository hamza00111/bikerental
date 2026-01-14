package com.hsamid.bikerental.common.config;

import com.hsamid.bikerental.common.valueobjects.GeoLocation;
import org.bson.Document;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;

import java.util.Arrays;
import java.util.List;

/**
 * MongoDB custom converters configuration.
 * Separated from MongoDBConfiguration to avoid circular dependency issues.
 *
 * Custom Converters:
 * - GeoLocation reading/writing for proper GeoJSON serialization
 */
@Configuration
public class MongoConvertersConfiguration {

    /**
     * Register custom converters for MongoDB serialization/deserialization.
     */
    @Bean
    public MongoCustomConversions customConversions() {
        return new MongoCustomConversions(Arrays.asList(
                new GeoLocationReadConverter(),
                new GeoLocationWriteConverter()
        ));
    }

    /**
     * Converter to read GeoLocation from MongoDB Document (GeoJSON format).
     */
    public static class GeoLocationReadConverter implements Converter<Document, GeoLocation> {
        @Override
        public GeoLocation convert(Document source) {
            List<?> coordinates = source.get("coordinates", List.class);
            if (coordinates == null || coordinates.size() != 2) {
                return null;
            }

            double longitude = ((Number) coordinates.get(0)).doubleValue();
            double latitude = ((Number) coordinates.get(1)).doubleValue();

            return new GeoLocation(longitude, latitude);
        }
    }

    /**
     * Converter to write GeoLocation to MongoDB Document (GeoJSON format).
     */
    public static class GeoLocationWriteConverter implements Converter<GeoLocation, Document> {
        @Override
        public Document convert(GeoLocation source) {
            if (source == null) {
                return null;
            }

            Document doc = new Document();
            doc.put("type", "Point");
            doc.put("coordinates", Arrays.asList(source.getX(), source.getY()));

            return doc;
        }
    }
}
