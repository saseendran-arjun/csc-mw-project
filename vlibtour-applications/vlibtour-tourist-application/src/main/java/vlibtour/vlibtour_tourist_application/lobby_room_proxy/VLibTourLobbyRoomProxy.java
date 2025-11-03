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
/**
 * Proxy for communicating with the Lobby Room Server from tourist applications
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

import vlibtour.vlibtour_lobby_room_api.VLibTourLobbyService;

/**
 * Proxy class for tourist applications to communicate with the Lobby Room
 * Server
 * Following the same pattern as RPCClient3 from the tutorial
 */
public class VLibTourLobbyRoomProxy {

    /**
     * Maximum number of connection retries.
     */
    private static final int MAX_RETRIES = 30;

    /**
     * Waiting time between connection attempts in seconds.
     */
    private static final long WAIT_BEFORE_RETRYING = 2;

    /**
     * The connection to the RabbitMQ broker.
     */
    private Connection connection;

    /**
     * The channel for producing and consuming.
     */
    private Channel channel;

    /**
     * The RabbitMQ JSON RPC client.
     */
    private JsonRpcClient jsonRpcClient;

    /**
     * The lobby service proxy.
     */
    private VLibTourLobbyService client;

    /**
     * Empty constructor as specified in the requirements.
     * Connection is established when first used.
     */
    public VLibTourLobbyRoomProxy() {
        // Empty constructor - connection is established lazily
    }

    /**
     * Initializes the connection and JSON-RPC client if not already initialized.
     * 
     * @throws IOException      communication problems.
     * @throws TimeoutException broker too long to connect to.
     * @throws JsonRpcException JSON problem in marshaling or un-marshaling.
     */
    private void initializeClient() throws IOException, TimeoutException, JsonRpcException {
        if (client != null) {
            return; // Already initialized
        }

        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost("localhost");

        // Retry logic for connecting to the broker (following RPCClient3 pattern)
        int retries = 0;
        while (connection == null) {
            try {
                connection = factory.newConnection();
            } catch (ConnectException ex) {
                System.err.println("Something went wrong trying to connect to the broker. Trying again after "
                        + WAIT_BEFORE_RETRYING + " seconds.");
                try {
                    TimeUnit.SECONDS.sleep(WAIT_BEFORE_RETRYING);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                if (retries == MAX_RETRIES) {
                    System.err.println("No connection to the broker after " + MAX_RETRIES + " retries. Give up.");
                    throw new IOException("Failed to connect to RabbitMQ broker after " + MAX_RETRIES + " attempts",
                            ex);
                }
                retries++;
            }
        }

        channel = connection.createChannel();

        // Create JSON-RPC client using constants from VLibTourLobbyService interface
        // Following the same pattern as RPCClient3: new JsonRpcClient(channel,
        // EXCHANGE_NAME, BINDING_KEY)
        jsonRpcClient = new JsonRpcClient(channel, VLibTourLobbyService.EXCHANGE_NAME,
                VLibTourLobbyService.BINDING_KEY);

        // Create the service proxy (following RPCClient3 pattern)
        client = jsonRpcClient.createProxy(VLibTourLobbyService.class);
    }

    /**
     * Creates or joins a group communication system.
     * If the tourist application is the initiator, then the method calls
     * createGCSAndJoinIt
     * on the lobby room server, else it calls joinAGroup on the lobby room server.
     *
     * @param gcsId       the group communication system identifier.
     * @param userId      the user identifier.
     * @param isInitiator true if the user is creating the group, false if joining
     *                    existing group.
     * @return the URL to connect to the group communication system.
     * @throws IOException      if RPC call fails.
     * @throws TimeoutException if operation times out.
     */
    public String createGCS(String gcsId, String userId, boolean isInitiator)
            throws IOException, TimeoutException {

        try {
            // Initialize the client if not already done
            initializeClient();

            String result;

            if (isInitiator) {
                System.out.println(
                        " [x] Tourist application (initiator) creating group: " + gcsId + " for user: " + userId);
                // Call createGCSAndJoinIt on the lobby room server
                result = client.createGCSAndJoinIt(gcsId, userId);
            } else {
                System.out
                        .println(" [x] Tourist application joining existing group: " + gcsId + " for user: " + userId);
                // Call joinAGroup on the lobby room server
                result = client.joinAGroup(gcsId, userId);
            }

            System.out.println(" [.] Received URL from lobby room: " + result);
            return result;

        } catch (JsonRpcException e) {
            System.err.println(" [x] JSON RPC call failed: " + e.getMessage());
            throw new IOException("JSON RPC call to lobby room failed", e);
        }
    }

    /**
     * Convenience method for initiator creating a new group.
     * Calls createGCSAndJoinIt on the lobby room server.
     *
     * @param gcsId  the group communication system identifier.
     * @param userId the user identifier.
     * @return the URL to connect to the group communication system.
     * @throws IOException      if RPC call fails.
     * @throws TimeoutException if operation times out.
     */
    public String createGCSAndJoinIt(String gcsId, String userId)
            throws IOException, TimeoutException {
        return createGCS(gcsId, userId, true);
    }

    /**
     * Convenience method for joining an existing group.
     * Calls joinAGroup on the lobby room server.
     *
     * @param gcsId  the group communication system identifier.
     * @param userId the user identifier.
     * @return the URL to connect to the group communication system.
     * @throws IOException      if RPC call fails.
     * @throws TimeoutException if operation times out.
     */
    public String joinAGroup(String gcsId, String userId)
            throws IOException, TimeoutException {
        return createGCS(gcsId, userId, false);
    }

    /**
     * Closes the JSON RPC client, the channel and the connection with the broker.
     * Following the same pattern as RPCClient3.close().
     *
     * @throws IOException      communication problem.
     * @throws TimeoutException broker too long to communicate with.
     */
    public void close() throws IOException, TimeoutException {
        if (jsonRpcClient != null) {
            jsonRpcClient.close();
        }
        if (channel != null) {
            channel.close();
        }
        if (connection != null) {
            connection.close();
        }
    }

    /**
     * Main method for testing the proxy (optional).
     *
     * @param argv command line arguments: [gcsId] [userId]
     *             [isInitiator(true/false)]
     * @throws Exception communication problem with the broker.
     */
    public static void main(final String[] argv) throws Exception {
        if (argv.length != 3) {
            System.err.println("Usage: VLibTourLobbyRoomProxy <gcsId> <userId> <isInitiator>");
            System.exit(1);
        }

        String gcsId = argv[0];
        String userId = argv[1];
        boolean isInitiator = Boolean.parseBoolean(argv[2]);

        VLibTourLobbyRoomProxy proxy = new VLibTourLobbyRoomProxy();
        try {
            String url = proxy.createGCS(gcsId, userId, isInitiator);
            System.out.println(" [x] Success! Connection URL: " + url);
        } finally {
            proxy.close();
        }
    }
}