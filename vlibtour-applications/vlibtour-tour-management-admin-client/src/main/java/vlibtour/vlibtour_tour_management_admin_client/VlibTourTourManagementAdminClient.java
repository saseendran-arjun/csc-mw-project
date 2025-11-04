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
package vlibtour.vlibtour_tour_management_admin_client;

import javax.naming.InitialContext;
import vlibtour.vlibtour_tour_management_api.VlibTourTourManagementService;
import vlibtour.vlibtour_common.ExampleOfAVisitWithTwoTourists;

/**
 * This class defines the administration client of the case study vlibtour.
 * <ul>
 * <li>USAGE:
 * <ul>
 * <li>vlibtour.vlibtour_admin_client.VlibTourAdminClient populate toursAndPOIs
 * </li>
 * <li>vlibtour.vlibtour_admin_client.VlibTourAdminClient empty toursAndPOIs
 * </li>
 * </ul>
 * </li>
 * </ul>
 * 
 * @author Denis Conan
 */
public class VlibTourTourManagementAdminClient {
    
    private VlibTourTourManagementService tourService;
    
    public VlibTourTourManagementAdminClient() throws Exception {
        InitialContext context = new InitialContext();
        tourService = (VlibTourTourManagementService) context.lookup(
            "java:global/vlibtour-tour-management-bean/VlibTourTourManagementBean!" +
            "vlibtour.vlibtour_tour_management_api.VlibTourTourManagementService");
    }
    
    private void populateToursAndPOIs() {
        // Create 3 POIs
        tourService.createPOI("poi1", 
            ExampleOfAVisitWithTwoTourists.POSITION4.getName(),
            ExampleOfAVisitWithTwoTourists.POSITION4.getDescription());
            
        tourService.createPOI("poi2",
            ExampleOfAVisitWithTwoTourists.POSITION19.getName(),
            ExampleOfAVisitWithTwoTourists.POSITION19.getDescription());
            
        tourService.createPOI("poi3",
            ExampleOfAVisitWithTwoTourists.POSITION47.getName(),
            ExampleOfAVisitWithTwoTourists.POSITION47.getDescription());
        
        // Create tour
        tourService.createTour("ParisBigTour", "ParisBigTour", 
            "The unusual Paris", 180.0);
        
        // Add POIs to tour
        tourService.addPOIToTour("ParisBigTour", "poi1");
        tourService.addPOIToTour("ParisBigTour", "poi2");
        tourService.addPOIToTour("ParisBigTour", "poi3");
        
        System.out.println("Database populated!");
    }
    
    private void emptyToursAndPOIs() {
        tourService.deleteTour("ParisBigTour");
        tourService.deletePOI("poi1");
        tourService.deletePOI("poi2");
        tourService.deletePOI("poi3");
        System.out.println("Database emptied!");
    }
    
    public static void main(final String[] args) throws Exception {
        VlibTourTourManagementAdminClient client = new VlibTourTourManagementAdminClient();
        
        if (args.length == 2 && args[0].equals("populate") && args[1].equals("toursAndPOIs")) {
            client.populateToursAndPOIs();
        } else if (args.length == 2 && args[0].equals("empty") && args[1].equals("toursAndPOIs")) {
            client.emptyToursAndPOIs();
        }
    }
}