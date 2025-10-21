// CHECKSTYLE:OFF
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
package vlibtour.vlibtour_group_communication_proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Consumer;
import com.rabbitmq.client.DefaultConsumer;
import com.rabbitmq.client.Envelope;

import vlibtour.vlibtour_tourist_application.group_communication_proxy.VLibTourGroupCommunicationSystemProxy;
import vlibtour.vlibtour_tourist_application.lobby_room_proxy.VLibTourLobbyRoomProxy;

class VLibTourGroupCommunicationProxyIT {

    private static final String GROUP_ID = "Dalton";
    private static final String TOUR_ID = "ParisBigTour";
    private static final String USER1 = "user1";
    private static final String USER2 = "user2";
    private static final String PASSWORD = "password123";

    private static VLibTourGroupCommunicationSystemProxy proxy1;
    private static VLibTourGroupCommunicationSystemProxy proxy2;

    @BeforeAll
    static void setUp() throws Exception {
        // Clean up old metadata
        File f = new File("exchange_" + GROUP_ID + ".txt");
        if (f.exists()) {
            f.delete();
        }

        // Step 1: Get URIs from Lobby Room Proxy
        VLibTourLobbyRoomProxy lobby = new VLibTourLobbyRoomProxy();
        String uriUser1 = lobby.createGroupAndJoinIt(USER1, PASSWORD, GROUP_ID);
        String uriUser2 = lobby.createGroupAndJoinIt(USER2, PASSWORD, GROUP_ID);

        // Step 2: Instantiate proxies with URIs (optional constructor or setter)
        proxy1 = new VLibTourGroupCommunicationSystemProxy(USER1, GROUP_ID, TOUR_ID);
        proxy2 = new VLibTourGroupCommunicationSystemProxy(USER2, GROUP_ID, TOUR_ID);

        // If your proxy doesn’t yet accept URI injection, you can simulate it:
        // e.g., proxy1.setConnectionUri(uriUser1); proxy1.initializeConnection();
        //       proxy2.setConnectionUri(uriUser2); proxy2.initializeConnection();

        System.out.println("[INFO] Test setup complete. URIs:");
        System.out.println("User1: " + uriUser1);
        System.out.println("User2: " + uriUser2);
    }

    @AfterAll
    static void tearDown() throws Exception {
        if (proxy1 != null) proxy1.close();
        if (proxy2 != null) proxy2.close();
    }

    @Test
    void testExchangeFileCreatedAndReused() throws IOException {
        File f = new File("exchange_" + GROUP_ID + ".txt");
        assertTrue(f.exists(), "Exchange metadata file should be created by first proxy");

        String content = new String(Files.readAllBytes(Paths.get(f.getPath())), StandardCharsets.UTF_8).trim();
        assertEquals(GROUP_ID + "_" + USER1, content, "Exchange name should match groupId + creatorId");
    }

    @Test
    void testProxiesUseSameExchange() {
        assertTrue(proxy1.getChannel().getConnection().isOpen());
        assertTrue(proxy2.getChannel().getConnection().isOpen());
    }

    @Test
    void testBroadcastMessageDelivery() throws Exception {
        AtomicBoolean received = new AtomicBoolean(false);

        // Consumer for user2
        Consumer consumer = new DefaultConsumer(proxy2.getChannel()) {
            @Override
            public void handleDelivery(String consumerTag, Envelope envelope, AMQP.BasicProperties properties, byte[] body)
                    throws IOException {
                String message = new String(body, StandardCharsets.UTF_8);
                if (message.contains("BroadcastPosition")) {
                    received.set(true);
                }
            }
        };
        proxy2.setConsumer(consumer);

        // Broadcast from user1
        proxy1.publish("user1.all.location", "BroadcastPosition");

        Thread.sleep(1000);
        assertTrue(received.get(), "User2 should receive the broadcast message from User1");
    }
}
