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
package vlibtour.vlibtour_tour_management_api;

import jakarta.ejb.Remote;
import java.util.List;
import vlibtour.vlibtour_tour_management_entity.POI;
import vlibtour.vlibtour_tour_management_entity.Tour;

/**
 * This interface defines the operation for managing POIs and Tours.
 * 
 * @author Denis Conan
 */
@Remote
public interface VlibTourTourManagementService {
    
    /**
     * creates a new tour.
     * 
     * @param id
     *            the tour identifier.
     * @param name
     *            the tour name.
     * @param description
     *            the tour description.
     * @param duration
     *            the tour duration.
     * @return the created tour.
     */
    Tour createTour(String id, String name, String description, double duration);
    
    /**
     * finds a tour by its identifier.
     * 
     * @param id
     *            the tour identifier.
     * @return the tour or null if not found.
     */
    Tour findTourById(String id);
    
    /**
     * gets all tours.
     * 
     * @return the list of all tours.
     */
    List<Tour> getAllTours();
    
    /**
     * deletes a tour.
     * 
     * @param id
     *            the tour identifier.
     */
    void deleteTour(String id);
    
    /**
     * creates a new POI.
     * 
     * @param id
     *            the POI identifier.
     * @param name
     *            the POI name.
     * @param description
     *            the POI description.
     * @return the created POI.
     */
    POI createPOI(String id, String name, String description);
    
    /**
     * finds a POI by its identifier.
     * 
     * @param id
     *            the POI identifier.
     * @return the POI or null if not found.
     */
    POI findPOIById(String id);
    
    /**
     * gets all POIs.
     * 
     * @return the list of all POIs.
     */
    List<POI> getAllPOIs();
    
    /**
     * deletes a POI.
     * 
     * @param id
     *            the POI identifier.
     */
    void deletePOI(String id);
    
    /**
     * adds a POI to a tour.
     * 
     * @param tourId
     *            the tour identifier.
     * @param poiId
     *            the POI identifier.
     */
    void addPOIToTour(String tourId, String poiId);
    
    /**
     * removes a POI from a tour.
     * 
     * @param tourId
     *            the tour identifier.
     * @param poiId
     *            the POI identifier.
     */
    void removePOIFromTour(String tourId, String poiId);
}
