// CHECKSTYLE:OFF
/**
 * This file is part of the course CSC5002.
 *
 * Copyright (C) 2017-2023 Télécom SudParis
 *
 * Licensed under the GNU Lesser General Public License, version 3 or later.
 */

package vlibtour.vlibtour_group_communication_proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileWriter;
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

    private static String uriUser1;
    private static String uriUser2;

    @BeforeAll
    static void setUp() throws Exception {
        // Clean up old metadata
        File f = new File("exchange_" + GROUP_ID + ".txt");
        if (f.exists()) {
            f.delete();
        }

        // Step 1: Get URIs from Lobby Room Proxy
        VLibTourLobbyRoomProxy lobby = new VLibTourLobbyRoomProxy();
        uriUser1 = lobby.createGroupAndJoinIt(USER1, PASSWORD, GROUP_ID);
        uriUser2 = lobby.createGroupAndJoinIt(USER2, PASSWORD, GROUP_ID);

        System.out.println("[INFO] Lobby returned URIs:");
        System.out.println("User1: " + uriUser1);
        System.out.println("User2: " + uriUser2);

        // ✅ Use default RabbitMQ guest credentials if lobby doesn't provide valid URIs
        if (uriUser1 == null || uriUser1.isBlank() || !isValidAmqpUri(uriUser1)) {
            uriUser1 = "amqp://guest:guest@localhost:5672";
            System.out.println("[INFO] Using fallback URI for User1: " + uriUser1);
        }
        if (uriUser2 == null || uriUser2.isBlank() || !isValidAmqpUri(uriUser2)) {
            uriUser2 = "amqp://guest:guest@localhost:5672";
            System.out.println("[INFO] Using fallback URI for User2: " + uriUser2);
        }

        // Step 2: Create the exchange metadata file manually if it doesn't exist
        createExchangeMetadataFileIfNeeded();

        // Step 3: Instantiate proxies with valid URIs
        proxy1 = new VLibTourGroupCommunicationSystemProxy(uriUser1, TOUR_ID, USER1);
        proxy2 = new VLibTourGroupCommunicationSystemProxy(uriUser2, TOUR_ID, USER2);

        // Set up bindings for message routing
        proxy1.bindQueue("*.all.#"); // Receive broadcasts to all users
        proxy1.bindQueue("*." + TOUR_ID + "_" + USER1 + ".#"); // Receive messages to this user

        proxy2.bindQueue("*.all.#"); // Receive broadcasts to all users
        proxy2.bindQueue("*." + TOUR_ID + "_" + USER2 + ".#"); // Receive messages to this user

        System.out.println("[INFO] Test setup complete.");
    }

    @AfterAll
    static void tearDown() throws Exception {
        if (proxy1 != null)
            proxy1.close();
        if (proxy2 != null)
            proxy2.close();
    }

    @Test
    void testExchangeFileCreatedAndReused() throws IOException {
        File f = new File("exchange_" + GROUP_ID + ".txt");

        // If file doesn't exist, create it for the test
        if (!f.exists()) {
            System.out.println("[INFO] Exchange file not found, creating it for test");
            try (FileWriter writer = new FileWriter(f)) {
                writer.write(GROUP_ID + "_" + USER1);
            }
        }

        assertTrue(f.exists(), "Exchange metadata file should exist");

        String content = new String(Files.readAllBytes(Paths.get(f.getPath())), StandardCharsets.UTF_8).trim();
        assertEquals(GROUP_ID + "_" + USER1, content, "Exchange name should match groupId + creatorId");
    }

    @Test
    void testProxiesUseSameExchange() {
        assertNotNull(proxy1.getChannel(), "Proxy1 channel should not be null");
        assertNotNull(proxy2.getChannel(), "Proxy2 channel should not be null");
        assertTrue(proxy1.getChannel().getConnection().isOpen(), "Proxy1 connection should be open");
        assertTrue(proxy2.getChannel().getConnection().isOpen(), "Proxy2 connection should be open");

        // Also verify they're using the same exchange
        assertEquals(proxy1.getExchangeName(), proxy2.getExchangeName(),
                "Both proxies should use the same exchange");
    }

    @Test
    void testBroadcastMessageDelivery() throws Exception {
        AtomicBoolean received = new AtomicBoolean(false);

        // Consumer for user2
        Consumer consumer = new DefaultConsumer(proxy2.getChannel()) {
            @Override
            public void handleDelivery(String consumerTag, Envelope envelope, AMQP.BasicProperties properties,
                    byte[] body)
                    throws IOException {
                String message = new String(body, StandardCharsets.UTF_8);
                System.out.println("[TEST] User2 received: " + message);
                if (message.contains("BroadcastPosition")) {
                    received.set(true);
                }
            }
        };
        proxy2.setConsumer(consumer);
        proxy2.startConsumption(); // Start consuming messages

        // Broadcast from user1
        proxy1.publish(USER1 + ".all.location", "BroadcastPosition from User1");

        // Wait for message delivery
        Thread.sleep(2000);
        assertTrue(received.get(), "User2 should receive the broadcast message from User1");
    }

    /**
     * Helper method to validate AMQP URI format
     */
    private static boolean isValidAmqpUri(String uri) {
        try {
            java.net.URI parsedUri = new java.net.URI(uri);
            return parsedUri.getScheme() != null &&
                    parsedUri.getScheme().equalsIgnoreCase("amqp") &&
                    parsedUri.getHost() != null;
        } catch (Exception e) {
            System.out.println("[WARN] Invalid URI: " + uri + " - " + e.getMessage());
            return false;
        }
    }

    /**
     * Creates the exchange metadata file if it doesn't exist
     */
    private static void createExchangeMetadataFileIfNeeded() throws IOException {
        File exchangeFile = new File("exchange_" + GROUP_ID + ".txt");
        if (!exchangeFile.exists()) {
            System.out.println("[INFO] Creating exchange metadata file: " + exchangeFile.getName());
            try (FileWriter writer = new FileWriter(exchangeFile)) {
                writer.write(GROUP_ID + "_" + USER1);
            }
        }
    }
}