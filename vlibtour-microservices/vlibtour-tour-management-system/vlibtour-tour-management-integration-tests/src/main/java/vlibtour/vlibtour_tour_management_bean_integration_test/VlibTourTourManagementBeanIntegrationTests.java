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
package vlibtour.vlibtour_tour_management_bean_integration_test;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.Query;
import vlibtour.vlibtour_tour_management_entity.POI;
import vlibtour.vlibtour_tour_management_entity.Tour;

import java.util.List;

/**
 * Integration tests for VLibTour Tour Management Bean.
 */
public class VlibTourTourManagementBeanIntegrationTests {
    private EntityManagerFactory emf;
    private EntityManager em;

    /**
     * constructs an instance of the test class.
     * 
     * @throws Exception the exception thrown by the lookup.
     */
    private VlibTourTourManagementBeanIntegrationTests() {
    }

    /**
     * the main of the integration tests. The integration tests are written before writing
     * the admin client.
     * 
     * @param args the command line arguments
     * @throws Exception the exception that can be thrown (none is treated).
     */
    public static void main(final String[] args) throws Exception {
        VlibTourTourManagementBeanIntegrationTests tests = new VlibTourTourManagementBeanIntegrationTests();
        
        try {
            tests.initialize();
            tests.runAllIntegrationTests();
            System.out.println("\n\n>>>>>>> ALL INTEGRATION TESTS PASSED SUCCESSFULLY!\n\n");
        } catch (Exception e) {
            System.err.println("\n\n>>>>>>> INTEGRATION TEST FAILED: " + e.getMessage());
            e.printStackTrace();
            throw e;
        } finally {
            tests.cleanup();
        }
    }

    /**
     * Initializes the EntityManager and EntityManagerFactory.
     * 
     * @throws Exception if initialization fails
     */
    private void initialize() throws Exception {
        try {
            emf = Persistence.createEntityManagerFactory("VLibTourTourManagement");
            em = emf.createEntityManager();
            System.out.println(">>>>>>> Database connection established successfully");
        } catch (Exception e) {
            throw new Exception("Failed to initialize database connection: " + e.getMessage(), e);
        }
    }

    /**
     * Cleans up resources.
     */
    private void cleanup() {
        if (em != null && em.isOpen()) {
            em.close();
        }
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
        System.out.println(">>>>>>> Database connection closed");
    }

    /**
     * Runs all integration tests.
     * 
     * @throws Exception if any test fails
     */
    private void runAllIntegrationTests() throws Exception {
        System.out.println("\n>>>>>>> Starting VLibTour Tour Management Integration Tests\n");

        testPOIEntityPersistence();
        testTourEntityPersistence();
        testTourPOIRelationship();
        testPOIQueries();
        testTourQueries();
        testPOIBusinessMethods();
        testTourBusinessMethods();
        testComplexScenarios();

        System.out.println("\n>>>>>>> All integration tests completed successfully");
    }

    /**
     * Tests POI entity persistence operations.
     * 
     * @throws Exception if test fails
     */
    private void testPOIEntityPersistence() throws Exception {
        System.out.println(">>>>>>> Testing POI Entity Persistence...");

        em.getTransaction().begin();
        try {
            // Create and persist multiple POIs
            POI eiffelTower = createPOI("poi_eiffel", "Eiffel Tower", 
                "Iconic iron tower in Paris", POI.POICategory.MONUMENT, 
                "eiffel.jpg", 2.5, 48.8584, 2.2945);

            POI louvre = createPOI("poi_louvre", "Louvre Museum", 
                "World's largest art museum", POI.POICategory.MUSEUM, 
                "louvre.jpg", 4.0, 48.8606, 2.3376);

            POI notreDame = createPOI("poi_notredame", "Notre Dame Cathedral", 
                "Medieval Catholic cathedral", POI.POICategory.RELIGIOUS_SITE, 
                "notredame.jpg", 1.5, 48.8530, 2.3499);

            em.persist(eiffelTower);
            em.persist(louvre);
            em.persist(notreDame);
            em.getTransaction().commit();

            // Verify persistence
            verifyPOIPersistence("poi_eiffel", "Eiffel Tower");
            verifyPOIPersistence("poi_louvre", "Louvre Museum");
            verifyPOIPersistence("poi_notredame", "Notre Dame Cathedral");

            System.out.println(">>>>>>> ✓ POI Entity Persistence Test Passed");
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw new Exception("POI Entity Persistence Test Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Tests Tour entity persistence operations.
     * 
     * @throws Exception if test fails
     */
    private void testTourEntityPersistence() throws Exception {
        System.out.println(">>>>>>> Testing Tour Entity Persistence...");

        em.getTransaction().begin();
        try {
            // Create and persist multiple tours
            Tour parisTour = createTour("tour_paris", "Paris City Tour", 
                "Comprehensive tour of Paris landmarks", 8.0);

            Tour artTour = createTour("tour_art", "Paris Art Tour", 
                "Tour focusing on Paris art and museums", 6.0);

            em.persist(parisTour);
            em.persist(artTour);
            em.getTransaction().commit();

            // Verify persistence
            verifyTourPersistence("tour_paris", "Paris City Tour");
            verifyTourPersistence("tour_art", "Paris Art Tour");

            System.out.println(">>>>>>> ✓ Tour Entity Persistence Test Passed");
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw new Exception("Tour Entity Persistence Test Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Tests the relationship between Tour and POI entities.
     * 
     * @throws Exception if test fails
     */
    private void testTourPOIRelationship() throws Exception {
        System.out.println(">>>>>>> Testing Tour-POI Relationship...");

        em.getTransaction().begin();
        try {
            Tour parisTour = em.find(Tour.class, "tour_paris");
            POI eiffelTower = em.find(POI.class, "poi_eiffel");
            POI louvre = em.find(POI.class, "poi_louvre");
            POI notreDame = em.find(POI.class, "poi_notredame");

            // Add POIs to tour in sequence
            parisTour.addPOI(eiffelTower);
            parisTour.addPOI(louvre);
            parisTour.addPOI(notreDame);

            em.merge(parisTour);
            em.getTransaction().commit();

            // Verify relationship
            Tour updatedTour = em.find(Tour.class, "tour_paris");
            if (updatedTour.getPOIs().size() != 3) {
                throw new Exception("Expected 3 POIs in tour, but found: " + updatedTour.getPOIs().size());
            }

            // Test removing a POI
            em.getTransaction().begin();
            updatedTour.removePOI(notreDame);
            em.merge(updatedTour);
            em.getTransaction().commit();

            Tour finalTour = em.find(Tour.class, "tour_paris");
            if (finalTour.getPOIs().size() != 2) {
                throw new Exception("Expected 2 POIs after removal, but found: " + finalTour.getPOIs().size());
            }

            System.out.println(">>>>>>> ✓ Tour-POI Relationship Test Passed");
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw new Exception("Tour-POI Relationship Test Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Tests POI query operations.
     * 
     * @throws Exception if test fails
     */
    private void testPOIQueries() throws Exception {
        System.out.println(">>>>>>> Testing POI Queries...");

        try {
            // Test JPQL query for all POIs
            Query allPoisQuery = em.createQuery("SELECT p FROM POI p");
            List<POI> allPois = allPoisQuery.getResultList();
            
            if (allPois.isEmpty()) {
                throw new Exception("No POIs found in database");
            }

            System.out.println(">>>>>>> Found " + allPois.size() + " POIs in database");

            // Test finding POI by ID
            POI foundPOI = em.find(POI.class, "poi_eiffel");
            if (foundPOI == null) {
                throw new Exception("POI not found by ID");
            }

            System.out.println(">>>>>>> ✓ POI Queries Test Passed");
        } catch (Exception e) {
            throw new Exception("POI Queries Test Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Tests Tour query operations.
     * 
     * @throws Exception if test fails
     */
    private void testTourQueries() throws Exception {
        System.out.println(">>>>>>> Testing Tour Queries...");

        try {
            // Test JPQL query for all Tours
            Query allToursQuery = em.createQuery("SELECT t FROM Tour t");
            List<Tour> allTours = allToursQuery.getResultList();
            
            if (allTours.isEmpty()) {
                throw new Exception("No Tours found in database");
            }

            System.out.println(">>>>>>> Found " + allTours.size() + " Tours in database");

            // Test finding Tour by ID
            Tour foundTour = em.find(Tour.class, "tour_paris");
            if (foundTour == null) {
                throw new Exception("Tour not found by ID");
            }

            System.out.println(">>>>>>> ✓ Tour Queries Test Passed");
        } catch (Exception e) {
            throw new Exception("Tour Queries Test Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Tests POI business methods.
     * 
     * @throws Exception if test fails
     */
    private void testPOIBusinessMethods() throws Exception {
        System.out.println(">>>>>>> Testing POI Business Methods...");

        try {
            POI poi = em.find(POI.class, "poi_eiffel");
            
            // Test getDetails method
            String details = poi.getDetails();
            if (details == null || details.isEmpty()) {
                throw new Exception("POI getDetails method returned empty result");
            }
            System.out.println(">>>>>>> POI Details: " + details);

            // Test isOpen method
            boolean isOpen = poi.isOpen();
            System.out.println(">>>>>>> POI isOpen: " + isOpen);

            System.out.println(">>>>>>> ✓ POI Business Methods Test Passed");
        } catch (Exception e) {
            throw new Exception("POI Business Methods Test Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Tests Tour business methods.
     * 
     * @throws Exception if test fails
     */
    private void testTourBusinessMethods() throws Exception {
        System.out.println(">>>>>>> Testing Tour Business Methods...");

        try {
            Tour tour = em.find(Tour.class, "tour_paris");
            
            // Test getter methods
            String name = tour.getName();
            String description = tour.getDescription();
            double duration = tour.getDuration();
            List<POI> pois = tour.getPOIs();

            if (name == null || description == null || pois == null) {
                throw new Exception("Tour business methods returned null values");
            }

            System.out.println(">>>>>>> Tour: " + name + " - " + description);
            System.out.println(">>>>>>> Duration: " + duration + " hours");
            System.out.println(">>>>>>> POIs count: " + pois.size());

            System.out.println(">>>>>>> ✓ Tour Business Methods Test Passed");
        } catch (Exception e) {
            throw new Exception("Tour Business Methods Test Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Tests complex scenarios involving multiple entities and operations.
     * 
     * @throws Exception if test fails
     */
    private void testComplexScenarios() throws Exception {
        System.out.println(">>>>>>> Testing Complex Scenarios...");

        em.getTransaction().begin();
        try {
            // Create a new tour with new POIs
            Tour customTour = createTour("tour_custom", "Custom Paris Walk", 
                "Personalized walking tour", 5.0);

            POI arcTriomphe = createPOI("poi_arc", "Arc de Triomphe", 
                "Triumphal arch in Paris", POI.POICategory.MONUMENT, 
                "arc.jpg", 1.0, 48.8738, 2.2950);

            POI sacreCoeur = createPOI("poi_sacrecoeur", "Sacré-Cœur Basilica", 
                "Roman Catholic church in Paris", POI.POICategory.RELIGIOUS_SITE, 
                "sacrecoeur.jpg", 1.5, 48.8867, 2.3431);

            em.persist(arcTriomphe);
            em.persist(sacreCoeur);
            customTour.addPOI(arcTriomphe);
            customTour.addPOI(sacreCoeur);
            em.persist(customTour);

            em.getTransaction().commit();

            // Verify complex scenario
            Tour verifiedTour = em.find(Tour.class, "tour_custom");
            if (verifiedTour.getPOIs().size() != 2) {
                throw new Exception("Complex scenario failed: expected 2 POIs in custom tour");
            }

            System.out.println(">>>>>>> ✓ Complex Scenarios Test Passed");
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw new Exception("Complex Scenarios Test Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Helper method to create a POI instance.
     */
    private POI createPOI(String id, String name, String description, 
                         POI.POICategory category, String imageURL, 
                         double visitTime, double latitude, double longitude) {
        POI poi = new POI();
        poi.setId(id);
        poi.setName(name);
        poi.setDescription(description);
        poi.setCategory(category);
        poi.setImageURL(imageURL);
        poi.setVisitTime(visitTime);
        poi.setLatitude(latitude);
        poi.setLongitude(longitude);
        return poi;
    }

    /**
     * Helper method to create a Tour instance.
     */
    private Tour createTour(String id, String name, String description, double duration) {
        Tour tour = new Tour();
        tour.setId(id);
        tour.setName(name);
        tour.setDescription(description);
        tour.setDuration(duration);
        return tour;
    }

    /**
     * Helper method to verify POI persistence.
     */
    private void verifyPOIPersistence(String poiId, String expectedName) throws Exception {
        POI retrieved = em.find(POI.class, poiId);
        if (retrieved == null || !retrieved.getName().equals(expectedName)) {
            throw new Exception("POI verification failed for: " + expectedName);
        }
    }

    /**
     * Helper method to verify Tour persistence.
     */
    private void verifyTourPersistence(String tourId, String expectedName) throws Exception {
        Tour retrieved = em.find(Tour.class, tourId);
        if (retrieved == null || !retrieved.getName().equals(expectedName)) {
            throw new Exception("Tour verification failed for: " + expectedName);
        }
    }
}