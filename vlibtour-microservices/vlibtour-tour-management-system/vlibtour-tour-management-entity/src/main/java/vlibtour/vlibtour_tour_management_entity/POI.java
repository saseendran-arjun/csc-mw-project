/**
This file is part of the course CSC5002.

Copyright (C) 2017-2023 Télécom SudParis

This is free software: you can redistribute it and/or modify
it under the terms of the GNU Lesser General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This software platform is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU Lesser General Public License for more details.

You should have received a copy of the GNU Lesser General Public License
along with the muDEBS platform. If not, see <http://www.gnu.org/licenses/>.

Initial developer(s): Denis Conan
Contributor(s):
 */
package vlibtour.vlibtour_tour_management_entity;

import java.io.Serializable;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;


/**
 * The entity bean defining a point of interest (POI). A {@link Tour} is a
 * sequence of points of interest.
 * 
 * For the sake of simplicity, we suggest that you use named queries.
 * 
 * @author Denis Conan
 */

/**
 * The entity.
 */
@Entity
public class POI implements Serializable {
	/**
	 * the serial version UID.
	 */
	private static final long serialVersionUID = 1L;
	
	/**
	 * the identifier of the POI
	 */
	@Id
	private String id;
	
	/**
	 * the name of the POI
	 */
	private String name;
	
	/**
	 * the description of the POI
	 */
	private String description;
	
	/**
	 * the category of the POI
	 */
	@Enumerated(EnumType.STRING)
	private POICategory category;
	
	public enum POICategory{
		MUSEUM,
		MONUMENT,
		PARK,
		RELIGIOUS_SITE,
		SHOPPING,
		GALLERY;
	}
	
	/**
	 * the image of the POI
	 */
	private String imageURL;
	private double visitTime;
	private double latitude;   //for GEO location 
    private double longitude;
	/**
	 * the location of the POI
	 */
	// private GeoLocation location;
	
	/**
	 * sets the name of the POI.
	 * 
	 * @param name
	 *            the new name.
	 */
	public void setName(final String name) {
		this.name = name;
	}
	
	/**
	 * gets the name of the POI.
	 * 
	 * @return the name of the POI.
	 */
	public String getName() {
		return name;
	}
	/**
 * sets the category of the POI.
 * 
 * @param category
 *            the new category.
 */
public void setCategory(final POICategory category) {
    this.category = category;
}

/**
 * gets the category of the POI.
 * 
 * @return the category of the POI.
 */
public POICategory getCategory() {
    return category;
}

/**
 * sets the image URL of the POI.
 * 
 * @param imageURL
 *            the new image URL.
 */
public void setImageURL(final String imageURL) {
    this.imageURL = imageURL;
}

/**
 * gets the image URL of the POI.
 * 
 * @return the image URL of the POI.
 */
public String getImageURL() {
    return imageURL;
}

/**
 * sets the visit time of the POI.
 * 
 * @param visitTime
 *            the new visit time.
 */
public void setVisitTime(final double visitTime) {
    this.visitTime = visitTime;
}

/**
 * gets the visit time of the POI.
 * 
 * @return the visit time of the POI.
 */
public double getVisitTime() {
    return visitTime;
}

/**
 * sets the latitude of the POI.
 * 
 * @param latitude
 *            the new latitude.
 */
public void setLatitude(final double latitude) {
    this.latitude = latitude;
}

/**
 * gets the latitude of the POI.
 * 
 * @return the latitude of the POI.
 */
public double getLatitude() {
    return latitude;
}

/**
 * sets the longitude of the POI.
 * 
 * @param longitude
 *            the new longitude.
 */
public void setLongitude(final double longitude) {
    this.longitude = longitude;
}

/**
 * gets the longitude of the POI.
 * 
 * @return the longitude of the POI.
 */
public double getLongitude() {
    return longitude;
}
	public String getId() { return id; }
    public void setId(String id) { this.id = id; }

	public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    

	public String getDetails() {
        return String.format("POI: %s (%s) - %s", name, category, description);
    }
	
	public boolean isOpen() {
		ZonedDateTime paris = ZonedDateTime.now(ZoneId.of("Europe/Paris"));
        LocalTime currentTime = paris.toLocalTime();

        
        LocalTime openingHour = LocalTime.of(10, 0);
        LocalTime closingHour = LocalTime.of(18, 0);

        if (currentTime.isBefore(openingHour) || currentTime.isAfter(closingHour)) {
            System.out.println("It's not open yet.");
            return false;
        } else {
            System.out.println("Welcome.");
            return true;
        }
	}
}
