package vlibtour.vlibtour_tourist_application;

import static vlibtour.vlibtour_common.ExampleOfAVisitWithTwoTourists.USER_ID_AVREL;
import static vlibtour.vlibtour_common.ExampleOfAVisitWithTwoTourists.USER_ID_JOE;
import static vlibtour.vlibtour_common.Log.VLIBTOUR;

import java.awt.Color;
import java.awt.Font;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeoutException;


import com.rabbitmq.tools.jsonrpc.JsonRpcException;

import vlibtour.vlibtour_common.ExampleOfAVisitWithTwoTourists;
import vlibtour.vlibtour_common.Position;
import vlibtour.vlibtour_lobby_room_api.InAMQPPartException;
import vlibtour.vlibtour_lobby_room_api.VLibTourLobbyService;
import vlibtour.vlibtour_scenario.map_viewer.BasicMap;
import vlibtour.vlibtour_scenario.map_viewer.MapHelper;
import vlibtour.vlibtour_tour_management_entity.POI;
import vlibtour.vlibtour_tour_management_entity.Tour;
import vlibtour.vlibtour_tour_management_entity.VlibTourTourManagementException;
import vlibtour.vlibtour_tourist_application.group_communication_proxy.VLibTourGroupCommunicationSystemProxy;
import vlibtour.vlibtour_tourist_application.lobby_room_proxy.VLibTourLobbyRoomProxy;
import vlibtour.vlibtour_tourist_application.tour_management_proxy.VLibTourTourManagementProxy;
import vlibtour.vlibtour_tourist_application.visit_emulation_proxy.VisitEmulationProxy;

public class VLibTourVisitTouristApplicationWithOnlyREST {
	private String userId;
	private static VisitEmulationProxy visitEmulationProxy;

	public VLibTourVisitTouristApplicationWithOnlyREST(final String userId) {
		this.userId = userId;
		visitEmulationProxy = new VisitEmulationProxy();
	}

	public static void main(final String[] args) throws Exception {
	    String usage = "USAGE: " + VLibTourVisitTouristApplicationWithOnlyREST.class.getCanonicalName()
	            + " userId (either Joe or Avrel)";
	    if (args.length != 1) {
	        throw new IllegalArgumentException(usage);
	    }
	    String userId = args[0];
	    if (!userId.equals(ExampleOfAVisitWithTwoTourists.USER_ID_JOE)
	            && !userId.equals(ExampleOfAVisitWithTwoTourists.USER_ID_AVREL)) {
	        throw new IllegalArgumentException("userId must be either Joe or Avrel");
	    }

	    // Create the proxy and connect to the Visit Emulation server
	    VisitEmulationProxy proxy = new VisitEmulationProxy();

	    // Get current position
	    Position position = proxy.getCurrentPosition(userId);
	    System.out.println("Current position of " + userId + ": " + position);

	    // Step through a few positions in the current path
	    for (int i = 0; i < 3; i++) {
	        position = proxy.stepInCurrentPath(userId);
	        System.out.println("Step " + i + " → new position: " + position);
	        Thread.sleep(1000);
	    }

	    // Move to next POI
	    Position nextPOI = proxy.stepInVisit(userId);
	    System.out.println("Next POI position: " + nextPOI);

	    // Close the proxy
	    proxy.close();
	}

}
