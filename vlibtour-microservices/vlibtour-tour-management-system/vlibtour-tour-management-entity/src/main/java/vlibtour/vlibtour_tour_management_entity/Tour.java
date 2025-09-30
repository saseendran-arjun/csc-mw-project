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
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
/**
 * The entity bean defining a tour in the VLibTour case study. A tour is a
 * sequence of points of interest ({@link POI}).
 * 
 * For the sake of simplicity, we suggest that you use named queries.
 * 
 * @author Denis Conan
 */

/**
 * The entity.
 */
@Entity
public class Tour implements Serializable {
	/**
	 * the serial version UID.
	 */
	private static final long serialVersionUID = 1L;
	
	/**
	 * the identifier of the tour
	 */
	@Id
	private String id;
	
	/**
	 * the name of the tour
	 */
	private String name;
	
	/**
	 * the description of the tour
	 */
	private String description;
	
	/**
	 * the estimated duration of the tour
	 */
	private double duration;
	
	/**
	 * the list of POIs of the tour
	 */
	@ElementCollection
	private List<POI> pointsOfInterest = new ArrayList<>();
	
	/**
	 * gets the identifier of the tour.
	 * 
	 * @return the identifier of the tour.
	 */
	public String getId() { 
		return id; 
	}

	/**
	 * sets the identifier of the tour.
	 * 
	 * @param id
	 *            the new identifier.
	 */
	public void setId(final String id) { 
		this.id = id; 
	}

	/**
	 * gets the description of the tour.
	 * 
	 * @return the description of the tour.
	 */
	public String getDescription() { 
		return description; 
	}

	/**
	 * sets the description of the tour.
	 * 
	 * @param description
	 *            the new description.
	 */
	public void setDescription(final String description) { 
		this.description = description; 
	}

	/**
	 * gets the duration of the tour.
	 * 
	 * @return the duration of the tour in hours.
	 */
	public double getDuration() { 
		return duration; 
	}

	/**
	 * sets the duration of the tour.
	 * 
	 * @param duration
	 *            the new duration in hours.
	 */
	public void setDuration(final double duration) { 
		this.duration = duration; 
	}
	/**
	 * sets the name of the tour.
	 * 
	 * @param name
	 *            the new name.
	 */
	public void setName(final String name) {
		this.name = name;
	}
	
	/**
	 * adds a POI to the tour.
	 * 
	 * @param poi
	 *            the POI to add.
	 */
	public void addPOI(final POI poi) {
		if (poi != null && !this.pointsOfInterest.contains(poi)) {
			this.pointsOfInterest.add(poi);
		}
	}

	/**
	 * removes a POI from the tour.
	 * 
	 * @param poi
	 *            the POI to remove.
	 */
	public void removePOI(final POI poi) {
		this.pointsOfInterest.remove(poi);
	}

	/**
	 * gets the name of the tour.
	 * 
	 * @return the name of the tour.
	 */
	public String getName() {
		return name;
	}
	
	/**
	 * sets the list of POIs.
	 * 
	 * @param newValue
	 *            the new list.
	 */
	public void setPOIs(final List<POI> newValue) {
		this.pointsOfInterest = newValue;
	}

	/**
	 * gets the sequence of POIs.
	 * 
	 * @return the sequence of POIs as a list.
	 */
	@OneToMany(cascade = CascadeType.ALL, mappedBy = "tourist")
	public List<POI> getPOIs() {
		return pointsOfInterest;
	}
	
}
