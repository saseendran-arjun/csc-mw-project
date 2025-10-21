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
package vlibtour.vlibtour_tourist_application.lobby_room_proxy;

import com.rabbitmq.client.ConnectionFactory;

/**
 * The AMQP/RabbitMQ Proxy (for clients) of the Lobby Room Server.
 * 
 * This class simulates the Lobby Room server-side behavior responsible for
 * creating a group and returning a connection URI to the tourist application.
 * 
 * Example returned URI:
 * amqp://userName:password@hostName:portNumber/virtualHost
 * 
 * @author Denis Conan
 */
public final class VLibTourLobbyRoomProxy {

    // Example RabbitMQ parameters (these could be loaded from config)
    private static final String HOST = "localhost";
    private static final int PORT = 5672;

    /**
     * Creates a group (virtual host) and returns the URI for the tourist
     * application to connect to RabbitMQ.
     * 
     * @param userId   the user identifier (used for RabbitMQ authentication)
     * @param password the user password
     * @param vhost    the virtual host name for the group
     * @return a URI string like: amqp://user:password@host:port/vhost
     */
    public String createGroupAndJoinIt(String userId, String password, String vhost) {
        try {
            // Create a connection factory
            ConnectionFactory factory = new ConnectionFactory();
            factory.setHost(HOST);
            factory.setPort(PORT);
            factory.setUsername(userId);
            factory.setPassword(password);

            // Build the URI string
            String uri = "amqp://" + userId + ":" + password + "@" +
                         factory.getHost() + ":" + factory.getPort() + "/" + vhost;

            System.out.println("Lobby Room generated URI: " + uri);
            return uri;

        } catch (Exception e) {
            System.err.println("Error creating group and building URI: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}
