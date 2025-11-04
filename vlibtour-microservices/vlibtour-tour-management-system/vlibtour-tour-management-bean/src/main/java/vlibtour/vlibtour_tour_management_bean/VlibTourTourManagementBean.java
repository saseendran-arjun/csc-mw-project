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
package vlibtour.vlibtour_tour_management_bean;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

import vlibtour.vlibtour_tour_management_api.VlibTourTourManagementService;
import vlibtour.vlibtour_tour_management_entity.POI;
import vlibtour.vlibtour_tour_management_entity.Tour;
/**
 * This class defines the EJB Bean of the VLibTour tour management.
 * 
 * @author Denis Conan
 */
@Stateless
public class VlibTourTourManagementBean implements VlibTourTourManagementService {
    
    /**
     * the reference to the entity manager.
     */
    @PersistenceContext(unitName = "vlibtour")
    private EntityManager em;
    
    @Override
    public Tour createTour(final String id, final String name, final String description, final double duration) {
        Tour tour = new Tour();
        tour.setId(id);
        tour.setName(name);
        tour.setDescription(description);
        tour.setDuration(duration);
        em.persist(tour);
        return tour;
    }
    
@Override
public Tour findTourById(final String id) {
    Tour tour = em.find(Tour.class, id);
    if (tour != null && tour.getPOIs() != null) {
        // Force loading of POIs collection before returning
        tour.getPOIs().size();
    }
    return tour;
}
    
    @Override
    public List<Tour> getAllTours() {
        return em.createNamedQuery("Tour.findAll", Tour.class).getResultList();
    }
    
    @Override
    public void deleteTour(final String id) {
        Tour tour = findTourById(id);
        if (tour != null) {
            em.remove(tour);
        }
    }
    
    @Override
    public POI createPOI(final String id, final String name, final String description) {
        POI poi = new POI();
        poi.setId(id);
        poi.setName(name);
        poi.setDescription(description);
        em.persist(poi);
        return poi;
    }
    
    @Override
    public POI findPOIById(final String id) {
        return em.find(POI.class, id);
    }
    
    @Override
    public List<POI> getAllPOIs() {
        return em.createNamedQuery("POI.findAll", POI.class).getResultList();
    }
    
    @Override
    public void deletePOI(final String id) {
        POI poi = findPOIById(id);
        if (poi != null) {
            em.remove(poi);
        }
    }
    
    @Override
    public void addPOIToTour(final String tourId, final String poiId) {
        Tour tour = findTourById(tourId);
        POI poi = findPOIById(poiId);
        if (tour != null && poi != null) {
            tour.addPOI(poi);
            em.merge(tour);
        }
    }
    
    @Override
    public void removePOIFromTour(final String tourId, final String poiId) {
        Tour tour = findTourById(tourId);
        POI poi = findPOIById(poiId);
        if (tour != null && poi != null) {
            tour.removePOI(poi);
            em.merge(tour);
        }
    }
}

