/**
 * This file is part of the course CSC5002.
 *
 *  *Copyright (C) 2017-2023 Télécom SudParis
 *
 *  *This is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 *  *This software platform is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 *  *You should have received a copy of the GNU Lesser General Public License
 * along with the muDEBS platform. If not, see <http://www.gnu.org/licenses/>.
 *
 *  *Initial developer(s): Denis Conan Contributor(s):
 */
package vlibtour.vlibtour_tourist_application;

import static vlibtour.vlibtour_common.ExampleOfAVisitWithTwoTourists.USER_ID_AVREL;
import static vlibtour.vlibtour_common.ExampleOfAVisitWithTwoTourists.USER_ID_JOE;
import static vlibtour.vlibtour_common.Log.VLIBTOUR;

import java.awt.Color;
import java.awt.Font;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeoutException;

import org.openstreetmap.gui.jmapviewer.MapMarkerDot;

import com.rabbitmq.tools.jsonrpc.JsonRpcException;

import jakarta.resource.spi.IllegalStateException;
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

/**
 * This class is the client application of the tourists. The access to the lobby
 * room server, to the group communication system, and to the visit emulation
 * server visit should be implemented using the design pattern Delegation (see
 * https://en.wikipedia.org/wiki/Delegation_pattern).
 *
 * A client creates two queues to receive messages from the broker; the binding
 * keys are of the form "{@code *.*.identity}" and "{@code *.*.location}" while
 * the routing keys are of the form "{@code sender.receiver.identity|location}".
 *
 * This class uses the classes {@code MapHelper} and {@code BasicMap} for
 * displaying the tourists on the map of Paris. Use the attributes for the
 * color, the map, the map marker dot, etc.
 *
 * @author Denis Conan
 */
public class VLibTourVisitTouristApplication {

    /**
     * the long duration: painting the map takes around 1s per user (thus, 2 x
     * 1000).
     */
    private static final long LONG_DURATION = 2000;
    /**
     * the map to manipulate. Not all the clients need to have a map, but only
     * the initiator.
     */
    private static BasicMap map;
    /**
     * the dots of the tourists on the map.
     */
    @SuppressWarnings("unused")
    private static Map<String, MapMarkerDot> mapDots;
    /**
     * the user identifier of the tourist application.
     */
    @SuppressWarnings("unused")
    private String userId;
    /**
     * delegation to the proxy of type
     * {@link vlibtour.vlibtour_tourist_application.tour_management_proxy.VLibTourTourManagementProxy}.
     */
    @SuppressWarnings("unused")
    private static VLibTourTourManagementProxy tourManagementProxy;
    /**
     * delegation to the proxy of type
     * {@link vlibtour.vlibtour_tourist_application.lobby_room_proxy.VLibTourLobbyRoomProxy}.
     */

    private static VLibTourLobbyRoomProxy lobbyRoomProxy;
    /**
     * delegation to the proxy of type
     * {@link vlibtour.vlibtour_tourist_application.group_communication_proxy.VLibTourGroupCommunicationSystemProxy}.
     */
    @SuppressWarnings("unused")
    private VLibTourGroupCommunicationSystemProxy groupCommProxy;
    /**
     * delegation to the proxy of type
     * {@link vlibtour.vlibtour_emulation_visit_proxy.VLibTourVisitEmulationProxy}.
     */
    @SuppressWarnings("unused")
    private static VisitEmulationProxy visitEmulationProxy;

    /**
     * creates a client application, which will join to a group communication
     * system. The algorithm is the following one:
     * <ul>
     * <li>Create the AMQP artifacts (e.g. virtual hosts, users with their
     * corresponding login and password, etc.) of the group communication system
     * by calling the lobby room microservice via the
     * {@link #visitEmulationProxy} proxy.</li>
     * <li>Instantiate the {@link #groupCommProxy} proxy, which opens a
     * connection, a channel and create an exchange, a queue, etc.</li>
     * <li>Set the consumer of RabbitMQ messages of the group communication
     * system (via a call to @link #groupCommProxy}):
     * <ul>
     * <li>the consumer is a default consumer;</li>
     * <li>the {@code handleDelivery} method of the consumer implements some of
     * the functionality of the tourist application, i.e. get members' new
     * position, check whether all the members have reached the next POI, etc.
     * <p>
     * (Please, do not implement all these parts in the {@code handleDelivery}
     * method of the anonymous class, but create instance methods!)</li>
     * </ul>
     * </li>
     * </ul>
     *
     * @param tourId      the tour identifier of this application.
     * @param gcsId       the identifier of the group communication system that the
     *                    application is going to connect to (create/join). AMQP
     *                    speaking, this
     *                    string is used to name the virtual host—i.e. by a slight
     *                    abuse of
     *                    language, the group communication system.
     * @param userId      the user identifier of this client application.
     * @param isInitiator the boolean stating whether this user is the initiator
     *                    of the visit.
     * @throws InAMQPPartException             the exception thrown in case of a
     *                                         problem in
     *                                         the AMQP part.
     * @throws VlibTourTourManagementException problem in the name or
     *                                         description of POIs.
     * @throws IOException                     problem when setting the
     *                                         communication configuration
     *                                         with the broker.
     * @throws TimeoutException                problem in creation of connection,
     *                                         channel,
     *                                         client before the RPC to the lobby
     *                                         room.
     * @throws JsonRpcException                problem in creation of connection,
     *                                         channel,
     *                                         client before the RPC to the lobby
     *                                         room.
     * @throws InterruptedException            thread interrupted in call sleep.
     */
    public VLibTourVisitTouristApplication(final String tourId, final String gcsId, final String userId,
            final boolean isInitiator) throws InAMQPPartException, VlibTourTourManagementException, IOException,
            JsonRpcException, TimeoutException, InterruptedException {
        if (tourId == null || tourId.equals("")) {
            throw new IllegalArgumentException("tourId cannot be null");
        }
        if (userId == null || userId.equals("")) {
            throw new IllegalArgumentException("userId cannot be null");
        }
        this.userId = userId;

        lobbyRoomProxy = new VLibTourLobbyRoomProxy();
        // TODO LOBBYROOM and GROUPCOMM
        // call the lobby room proxy in order to create the AMQP artifacts (e.g. virtual
        // hosts, users with their corresponding login and password, etc.) of the group
        // communication system
        // this call should return the necessary information for the creation of the
        // group communication proxy
        // GCSInfo gcsInfo = xxx

        // Use the Lobby Room Proxy to create the AMQP artifacts and get the connection
        // URI
        String uri = lobbyRoomProxy.createGCS(gcsId, userId, isInitiator);

        if (uri == null) {
            throw new InAMQPPartException(null);
        }

        System.out.println("[INFO] Received connection URI from Lobby Room: " + uri);

        // TODO GROUPCOMM
        // instantiate the group communication proxy, which opens a connection, a
        // channel and create an exchange, a queue, etc.
        // groupCommProxy = xxx
        // Call lobby room to get AMQP connection info
        // Extract groupId from gcsId

        // String groupId =
        // gcsId.split(VLibTourLobbyService.GROUP_TOUR_USER_DELIMITER)[1];
        String groupId = uri.substring(uri.lastIndexOf('/') + 1);

        // TEMPORARY: Build URI manually (will be provided by lobby room later)
        // URI format: amqp://userName:password@hostName:portNumber/virtualHost
        String password = "password123"; // Temporary hardcoded password
        // String uri = "amqp://" + userId + ":" + password + "@localhost:5672/" +
        // groupId;

        System.out.println("[INFO] Connecting to vhost: " + groupId + " as user: " + userId);

        // Create group communication proxy (no lobby room needed yet)
        // try {
        // groupCommProxy = new VLibTourGroupCommunicationSystemProxy(
        // uri,
        // tourId,
        // userId);
        // System.out.println("[✓] Group communication proxy created for " + userId);
        // } catch (Exception e) {
        // System.err.println("[✗] Failed to create group comm proxy: " +
        // e.getMessage());
        // throw new IOException("Failed to initialize group communication: " +
        // e.getMessage(), e);
        // }

        // Create group communication proxy using the URI from the lobby room
        try {
            groupCommProxy = new VLibTourGroupCommunicationSystemProxy(
                    uri,
                    tourId,
                    userId);
            System.out.println("[✓] Group communication proxy created for " + userId);
        } catch (Exception e) {
            System.err.println("[✗] Failed to create group comm proxy: " + e.getMessage());
            throw new IOException("Failed to initialize group communication: " + e.getMessage(), e);
        }

        // Bind queue to routing patterns (application decides patterns)
        try {
            // Based on diagram: *.all.# and *.tourId_userId.#
            groupCommProxy.bindQueue("*.all.#");
            groupCommProxy.bindQueue("*." + tourId + "_" + userId + ".#");
            System.out.println("[✓] Queue bindings configured");
        } catch (IOException e) {
            System.err.println("[✗] Failed to configure bindings: " + e.getMessage());
            throw e;
        }
        // TODO GROUPCOMM
        // set the consumer of RabbitMQ messages of the group communication system (via
        // a call to the proxy)
        // - the consumer is a default consumer
        // - the handleDelivery method of the consumer implements some of the
        // functionality of the tourist application, i.e. get members' new position,
        // check whether all the members have reached the next POI, etc.
        // (Please, do not implement all these parts in the handleDelivery
        // method of the anonymous class, but create instance methods!)
        // - set the consumer, etc.
        // Set consumer (does NOT start consuming yet)
        try {
            com.rabbitmq.client.DefaultConsumer consumer = new com.rabbitmq.client.DefaultConsumer(
                    groupCommProxy.getChannel()) {
                @Override
                public void handleDelivery(String consumerTag, com.rabbitmq.client.Envelope envelope,
                        com.rabbitmq.client.AMQP.BasicProperties properties, byte[] body) {
                    try {
                        String message = new String(body, java.nio.charset.StandardCharsets.UTF_8);
                        String routingKey = envelope.getRoutingKey();

                        // Route messages - use outer class reference
                        if (routingKey.endsWith(".location")) {
                            VLibTourVisitTouristApplication.this.handleLocationUpdate(routingKey, message); // ✅
                        } else if (routingKey.endsWith(".identity")) {
                            VLibTourVisitTouristApplication.this.handleIdentityUpdate(routingKey, message); // ✅
                        } else if (routingKey.endsWith(".poi")) {
                            VLibTourVisitTouristApplication.this.handlePOIArrival(routingKey, message); // ✅
                        } else if (routingKey.endsWith(".completed")) {
                            VLibTourVisitTouristApplication.this.handleCompletion(routingKey, message); // ✅
                        }
                    } catch (Exception e) {
                        System.err.println("[✗] Error handling message: " + e.getMessage());
                    }
                }
            };

            groupCommProxy.setConsumer(consumer);
            System.out.println("[✓] Consumer registered for " + userId);

            // Explicitly start consumption (separate from setConsumer)
            groupCommProxy.startConsumption();
            System.out.println("[✓] Started consuming messages for " + userId);

        } catch (IOException e) {
            System.err.println("[✗] Failed to set up consumer: " + e.getMessage());
            throw new IOException("Failed to set up message consumer: " + e.getMessage(), e);
        }
    }

    /**
     * executes the tourist application. <br>
     * We prefer insert comments in the method instead of detailing the method
     * here.
     *
     * @param args the command line arguments.
     * @throws Exception all the potential problems (since this is a
     *                   demonstrator, apply the strategy "fail fast").
     */
    public static void main(final String[] args) throws Exception {
        String usage = "USAGE: " + VLibTourVisitTouristApplication.class.getCanonicalName()
                + " userId (either Joe or Avrel) mode (initiate or join) tourId groupId";
        final int nbArgs = 4;
        if (args.length != nbArgs) {
            throw new IllegalArgumentException(usage);
        }
        String userId = args[0];
        if (!userId.equals(USER_ID_AVREL) && !userId.equals(USER_ID_JOE)) {
            throw new IllegalArgumentException("user id must be either " + USER_ID_AVREL + " or " + USER_ID_JOE);
        }
        boolean isInitiator = args[1].equals("initiate");
        String tourId = args[2];
        if (tourId == null || tourId.equals("")) {
            throw new IllegalArgumentException("tourId cannot be null");
        }
        String groupId = args[nbArgs - 1];
        if (groupId == null || groupId.equals("")) {
            throw new IllegalArgumentException("visitAlias cannot be null");
        }
        if (!groupId.equals(ExampleOfAVisitWithTwoTourists.DALTON_GROUP_ID)) {
            throw new IllegalArgumentException(
                    "For now, we only know the groupId " + ExampleOfAVisitWithTwoTourists.DALTON_GROUP_ID);
        }
        Set<String> group = ExampleOfAVisitWithTwoTourists.DALTON_GROUP;
        VLIBTOUR.info("{}", () -> userId + "'s application is starting");
        // instantiate the tour management proxy in order to get the list of POIs of the
        // tour
        // TODO TOUR

        // instantiate the tourManagement proxy
        // tourManagementProxy = new VLibTourTourManagementProxy();
        // // TODO TOUR (necessary for the VISITEMULATION)
        // // populate the tour information
        // Tour tour = tourManagementProxy.findTour(tourId);
        // TODO TOUR - Hardcoded for REST lab (will be replaced when EJB is deployed)
        List<POI> pois = new ArrayList<>();

        POI poi1 = new POI();
        poi1.setName(ExampleOfAVisitWithTwoTourists.POSITION4.getName());
        poi1.setDescription(ExampleOfAVisitWithTwoTourists.POSITION4.getDescription());
        pois.add(poi1);

        POI poi2 = new POI();
        poi2.setName(ExampleOfAVisitWithTwoTourists.POSITION19.getName());
        poi2.setDescription(ExampleOfAVisitWithTwoTourists.POSITION19.getDescription());
        pois.add(poi2);

        POI poi3 = new POI();
        poi3.setName(ExampleOfAVisitWithTwoTourists.POSITION47.getName());
        poi3.setDescription(ExampleOfAVisitWithTwoTourists.POSITION47.getDescription());
        pois.add(poi3);

        Tour tour = new Tour();
        tour.setName(tourId);
        tour.setDescription("description of " + tourId);
        tour.setPOIs(pois);

        VLIBTOUR.info("{}", () -> "Tour '" + tourId + "' successfully retrieved. POIs: " + tour.getPOIs().size());

        // TODO GROUPCOMM
        // the identifier of the group communication system is the string concatenation
        // of the identifier of the tour,
        // VLibTourLobbyService.GROUP_TOUR_USER_DELIMITER, and the identifier of the
        // group
        // AMQP speaking, this string is used to name the virtual host—i.e. by a slight
        // abuse of language, the group communication system
        String gcsId = tourId + VLibTourLobbyService.GROUP_TOUR_USER_DELIMITER + groupId;
        // instantiate the VLibTourVisitTouristApplication
        @SuppressWarnings("unused")
        final VLibTourVisitTouristApplication client = new VLibTourVisitTouristApplication(tourId, gcsId, userId,
                isInitiator);
        // Broadcast that we joined
        try {
            if (client.groupCommProxy != null) {
                String routingKey = userId + ".all.identity";
                String message = userId + "|joined";
                client.groupCommProxy.publish(routingKey, message);
            }
        } catch (IOException e) {
            System.err.println("[✗] Failed to publish join message: " + e.getMessage());
        }
        final long shortDuration = 1000;
        mapDots = new java.util.HashMap<>();

        // TODO VISITEMULATION instantiate the visit emulation proxy
        visitEmulationProxy = new VisitEmulationProxy();
        // visitEmulationProxy = xxx
        // TODO VISITEMULATION through the emulation proxy, get the first position of
        Position userPosition = visitEmulationProxy.getNextPOIPosition(userId); // the tourist
        VLIBTOUR.info("{}", () -> userId + "'s starting position: " + userPosition.getName());
        // who launched the application (whose name is in userId)

        // if this is the initiator
        // - set the map viewer of the scenario
        // - while setting the map, check that the POIs of the tour match the ones
        // defined in ExampleOfAVisitWithTwoTourists.POSITIONS_OF_SOME_POIS
        if (isInitiator) {
            // CHECKSTYLE:OFF
            map = MapHelper.createMapWithCenterAndZoomLevel(48.851412, 2.343166, 14);
            Font font = new Font("bold20", Font.BOLD, 20);
            // CHECKSTYLE:ON
            // Show the POIs on the map
            for (POI poi : tour.getPOIs()) {
                Optional<Position> position = ExampleOfAVisitWithTwoTourists.POSITIONS_OF_SOME_POIS.stream()
                        .filter(p -> poi.getName().equals(p.getName())).findFirst();
                if (position.isEmpty()) {
                    throw new IllegalStateException("the position of POI " + poi.getName()
                            + " has not been found in ExampleOfAVisitWithTwoTourists.POSITIONS_OF_SOME_POIS");
                }
                MapHelper.addMarkerDotOnMap(map, position.get().getGpsPosition().getLatitude(),
                        position.get().getGpsPosition().getLongitude(), Color.BLACK, font, poi.getName());
            }

            Thread.sleep(shortDuration);
            // TODO VISITEMULATION
            // Show userId first position on the map
            MapMarkerDot userDot = MapHelper.addTouristOnMap(map, ExampleOfAVisitWithTwoTourists.COLOR_TOURIST, font,
                    userId, userPosition);
            mapDots.put(userId, userDot);
            // MapHelper.addTouristOnMap(map, ExampleOfAVisitWithTwoTourists.COLOR_TOURIST,
            // font,
            // userId, userPosition);

            // TODO show other users first position on the map, they can start at the same
            // position as the initiator
            // Repaint the modified map
            map.repaint();
            // wait for painting the map
            Thread.sleep(LONG_DURATION);
        }
        // TODO GROUPCOMM
        // start the consumption of messages (e.g. positions of group members)
        // from the group communication system

        // TODO GROUPCOMM and VISITEMULATION
        Position currentPosition = userPosition;// loop until the end of the visit is detected
        for (POI poi : tour.getPOIs()) {
            VLIBTOUR.info("{}", () -> userId + " moving towards " + poi.getName());
            Position nextPOIPosition = visitEmulationProxy.getNextPOIPosition(userId);
            while (!currentPosition.getName().equals(nextPOIPosition.getName())) {
                currentPosition = visitEmulationProxy.stepInCurrentPath(userId);
                final Position positionForLog = currentPosition;
                VLIBTOUR.info("{}", () -> userId + " at position: " + positionForLog.getName());

                // Broadcast current position to group
                // Broadcast current position to group
                try {
                    if (client.groupCommProxy != null) {
                        String routingKey = userId + ".all.location";
                        String message = client.formatPositionMessage(currentPosition);
                        client.groupCommProxy.publish(routingKey, message);
                    }
                } catch (IOException e) {
                    System.err.println("[✗] Failed to broadcast position: " + e.getMessage());
                }

                if (isInitiator) { // For the initiator
                    MapMarkerDot dot = mapDots.get(userId);
                    MapHelper.moveTouristOnMap(dot, currentPosition);
                    map.repaint();
                }

                // EVERYONE sleeps (not just initiator)
                Thread.sleep(LONG_DURATION);
            }
            VLIBTOUR.info("{}", () -> userId + " reached POI: " + poi.getName());
            visitEmulationProxy.stepInVisit(userId);
        }

        // TODO GROUPCOMM and LOBBYROOM
        // At the end of the loop
        // lobby room proxy: nothing to closeS
        // group communication proxy: close the channel and the connection
        if (client.groupCommProxy != null) {
            try {
                client.groupCommProxy.close();
            } catch (Exception e) {
                System.err.println("[✗] Error closing group comm: " + e.getMessage());
            }
        }
        // TODO VISITEMULATION close the visit emulation proxy
        if (visitEmulationProxy != null) {
            visitEmulationProxy.close();
        }
        // close the map
        if (isInitiator) {
            map.dispatchEvent(new WindowEvent(map, WindowEvent.WINDOW_CLOSING));
        }
        Thread.sleep(2 * LONG_DURATION);
        VLIBTOUR.info("{}", () -> "\n\nThe demonstration has finished. Hit return to end the services.\n\n");
    }

    /**
     * Handles location updates from other group members.
     */
    private void handleLocationUpdate(String routingKey, String message) {
        try {
            // Extract sender from routing key (format: "sender.receiver.location")
            String sender = routingKey.split("\\.")[0];

            // Don't process our own messages
            if (sender.equals(this.userId)) {
                return;
            }

            // Parse the position
            Position position = parsePositionMessage(message);
            if (position == null) {
                System.err.println("[✗] Failed to parse position from: " + message);
                return;
            }

            System.out.println("[←] " + sender + " is at: " + position.getName());

            // Update map if we're the initiator (have the map)
            if (map != null && mapDots.containsKey(sender)) {
                MapMarkerDot dot = mapDots.get(sender);
                MapHelper.moveTouristOnMap(dot, position);
                map.repaint();
            }
        } catch (Exception e) {
            System.err.println("[✗] Error handling location: " + e.getMessage());
        }
    }

    /**
     * Handles identity updates (join/leave).
     */
    private void handleIdentityUpdate(String routingKey, String message) {
        try {
            String sender = routingKey.split("\\.")[0];

            // Don't process our own identity messages
            if (sender.equals(this.userId)) {
                return;
            }

            String[] parts = message.split("\\|");
            if (parts.length >= 2) {
                String action = parts[1];

                if (action.equals("joined") && map != null) {
                    // Another user joined - add them to the map
                    System.out.println("[ℹ] " + sender + " joined the group");

                    // Get their starting position (same as ours for now)
                    try {
                        Position startPos = visitEmulationProxy.getNextPOIPosition(sender);

                        // Create a different color dot for each user
                        java.awt.Color userColor = sender.equals("Joe") ? java.awt.Color.BLUE : java.awt.Color.RED;

                        Font font = new Font("bold20", Font.BOLD, 20);
                        MapMarkerDot dot = MapHelper.addTouristOnMap(
                                map, userColor, font, sender, startPos);

                        mapDots.put(sender, dot);
                        map.repaint();

                        System.out.println("[✓] Added " + sender + " to map at " + startPos.getName());
                    } catch (Exception e) {
                        System.err.println("[✗] Failed to add " + sender + " to map: " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[✗] Error handling identity: " + e.getMessage());
        }
    }

    /**
     * Parses a position message.
     * Format: "name|latitude|longitude"
     * This logic belongs in the application, not the proxy.
     */
    private Position parsePositionMessage(String message) {
        try {
            String[] parts = message.split("\\|");
            if (parts.length >= 3) {
                String name = parts[0];
                double latitude = Double.parseDouble(parts[1]);
                double longitude = Double.parseDouble(parts[2]);

                vlibtour.vlibtour_common.GPSPosition gpsPosition = new vlibtour.vlibtour_common.GPSPosition(latitude,
                        longitude);
                return new Position(name, gpsPosition);
            }
        } catch (Exception e) {
            System.err.println("[✗] Error parsing position: " + e.getMessage());
        }
        return null;
    }

    /**
     * Formats a position as a message string.
     * Format: "name|latitude|longitude"
     */
    private String formatPositionMessage(Position position) {
        return position.getName() + "|" +
                position.getGpsPosition().getLatitude() + "|" +
                position.getGpsPosition().getLongitude();
    }

    private void handlePOIArrival(String routingKey, String message) {
        try {
            String sender = routingKey.split("\\.")[0];
            if (sender.equals(this.userId)) {
                return;
            }
            String[] parts = message.split("\\|");
            if (parts.length >= 3) {
                String poiName = parts[2];
                System.out.println("[ℹ] " + sender + " arrived at " + poiName);
            }
        } catch (Exception e) {
            System.err.println("[✗] Error handling POI arrival: " + e.getMessage());
        }
    }

    private void handleCompletion(String routingKey, String message) {
        try {
            String sender = routingKey.split("\\.")[0];
            if (sender.equals(this.userId)) {
                return;
            }
            System.out.println("[ℹ] " + sender + " completed the tour");
        } catch (Exception e) {
            System.err.println("[✗] Error handling completion: " + e.getMessage());
        }
    }

}
