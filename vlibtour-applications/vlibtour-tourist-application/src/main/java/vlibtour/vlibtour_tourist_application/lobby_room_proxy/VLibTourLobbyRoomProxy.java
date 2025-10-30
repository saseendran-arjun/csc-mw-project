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

import java.io.IOException;
import java.net.ConnectException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.tools.jsonrpc.JsonRpcClient;
import com.rabbitmq.tools.jsonrpc.JsonRpcException;

import vlibtour.vlibtour_lobby_room_api.InAMQPPartException;
import vlibtour.vlibtour_lobby_room_api.VLibTourLobbyService;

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

    // RPC Client Fields
    private Connection connection;
    private Channel channel;
    private JsonRpcClient jsonRpcClient;
    private VLibTourLobbyService lobbyServiceProxy;

    /**
     * Default constructor: Establishes the connection and sets up the RPC proxy.
     * * @throws InAMQPPartException If there is a problem connecting to the broker
     * or setting up the RPC client.
     */
    public VLibTourLobbyRoomProxy() throws InAMQPPartException {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(HOST);
        factory.setPort(PORT);

        // Connection Retry Logic (based on RPCClient3)
        int retries = 0;
        while (connection == null) {
            try {
                connection = factory.newConnection();
            } catch (ConnectException ex) {
                System.err.println("Something went wrong trying to connect to the broker");
                try {
                    TimeUnit.SECONDS.sleep(2);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                if (retries == 30) {
                    System.err.println("No connection to the broker after " + 30 + " retries");
                    System.exit(1);
                }
                retries++;
            } catch (IOException | TimeoutException e) {
                // Catch IOException or TimeoutException from newConnection()
                throw new InAMQPPartException(e);
            }
        }

        // RPC Client Setup
        try {
            channel = connection.createChannel();
            // Use constants from the Lobby Server to identify the RPC endpoint
            jsonRpcClient = new JsonRpcClient(channel, VLibTourLobbyService.EXCHANGE_NAME,
                    VLibTourLobbyService.BINDING_KEY);
            // Create the proxy object to make remote calls
            lobbyServiceProxy = jsonRpcClient.createProxy(VLibTourLobbyService.class);
        } catch (IOException | JsonRpcException | TimeoutException e) {
            throw new InAMQPPartException(e);
        }
    }

    /**
     * Creates a group communication system (GCS) or joins an existing one
     * and returns the URI for the tourist application to connect to RabbitMQ.
     * * This is the proposed 'createGCS' method from the instructions.
     * * @param gcsId The ID of the group/GCS.
     * 
     * @param userId      The user identifier (used for RabbitMQ authentication).
     * @param isInitiator True if the user is creating a new group, false to join an
     *                    existing one.
     * @return a URI string like: amqp://user:password@host:port/vhost, or null on
     *         failure.
     */
    public String createGCS(String gcsId, String userId, boolean isInitiator) {
        System.out.println(" [x] Tourist app requesting GCS operation for user: " + userId + ", GCS ID: " + gcsId);

        String vhostName;

        try {
            if (isInitiator) {
                // Call the remote method to CREATE the GCS (VHost, user, permissions)
                vhostName = lobbyServiceProxy.createGCSAndJoinIt(gcsId, userId);
                System.out.println(" [.] Remote call to createGCSAndJoinIt complete.");
            } else {
                // Call the remote method to JOIN the GCS (user, permissions)
                vhostName = lobbyServiceProxy.joinAGroup(gcsId, userId);
                System.out.println(" [.] Remote call to joinAGroup complete.");
            }

        } catch (Exception e) {
            System.err.println("Error during RPC call to Lobby Server: " + e.getMessage());
            e.printStackTrace();
            return null;
        }

        if (vhostName == null) {
            System.err.println("Lobby Server returned null VHost name, operation failed.");
            return null;
        }

        // Assuming the password for the new user is the same as the userId (as
        // implemented in the server)
        final String password = userId;

        // Build the final AMQP URI string for the client to use
        String uri = "amqp://" + userId + ":" + password + "@" +
                HOST + ":" + PORT + "/" + vhostName;

        System.out.println("Lobby Room generated URI: " + uri);
        return uri;
    }

    /**
     * The original method has been replaced/superseded by createGCS to handle both
     * cases.
     * It is kept as a placeholder/delegator but is incomplete based on the RPC
     * goal.
     * We implement the RPC logic in the new createGCS method.
     */
    public String createGroupAndJoinIt(String userId, String password, String vhost) {
        // This method does not implement the RPC logic, which is now in createGCS.
        // It is retained for completeness but its original logic (string building)
        // is now integrated into createGCS after the successful RPC call.
        return null;
    }

    /**
     * Closes the JSON RPC client, the channel and the connection with the broker.
     */
    public void close() throws InAMQPPartException {
        try {
            if (jsonRpcClient != null) {
                jsonRpcClient.close();
            }
            if (channel != null) {
                channel.close();
            }
            if (connection != null) {
                connection.close();
            }
        } catch (IOException | TimeoutException e) {
            throw new InAMQPPartException(e);
        }
    }
}
