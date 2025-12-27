package com.hsamid.bikerental.bike.query.readmodel;

import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Read model for Bike queries stored in MongoDB.
 */
@Document(collection = "bikes")
@CompoundIndex(name = "location_idx", def = "{'latitude': 1, 'longitude': 1}")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BikeReadModel {

    @Id
    private String bikeId;

    private BikeType bikeType;

    private Double latitude;

    private Double longitude;

    @Indexed
    private BikeStatus status;

    @Builder.Default
    private Integer totalRentals = 0;

    /**
     * Transient field to calculate distance from a given location.
     * Not persisted to database.
     */
    private transient Double distanceKm;
}
