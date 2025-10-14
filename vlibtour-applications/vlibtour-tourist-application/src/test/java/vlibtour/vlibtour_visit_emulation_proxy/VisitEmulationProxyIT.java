// CHECKSTYLE:OFF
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
 *  *Initial developer(s): Chantal Taconet and Denis Conan Contributor(s):
 */
package vlibtour.vlibtour_visit_emulation_proxy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import vlibtour.vlibtour_common.ExampleOfAVisitWithTwoTourists;
import vlibtour.vlibtour_common.Position;
import vlibtour.vlibtour_tourist_application.visit_emulation_proxy.VisitEmulationProxy;

final class VisitEmulationProxyIT {

    private static VisitEmulationProxy proxy;

    @BeforeAll
    static void setUp() {
        // this is an integration test that assumes that the visit emulation server is
        // started and ready to receive requests
        proxy = new VisitEmulationProxy();
    }

    @Test
    void testGetNextPOIPosition() {
        Position position = proxy.getNextPOIPosition(ExampleOfAVisitWithTwoTourists.USER_ID_JOE);
        Assertions.assertNotNull(position);
        Assertions.assertNotNull(position.getName());
    }

    @Test
    void testGetCurrentPosition() {
        Position position = proxy.getCurrentPosition(ExampleOfAVisitWithTwoTourists.USER_ID_JOE);
        Assertions.assertNotNull(position);
        Assertions.assertNotNull(position.getName());
    }

    @Test
    void testStepInCurrentPath() {
        Position position = proxy.stepInCurrentPath(ExampleOfAVisitWithTwoTourists.USER_ID_JOE);
        Assertions.assertNotNull(position);
        Assertions.assertNotNull(position.getName());
    }

    @Test
    void testStepInVisit() {
        Position positionBefore = proxy.getNextPOIPosition(ExampleOfAVisitWithTwoTourists.USER_ID_JOE);
        Position positionAfter = proxy.stepInVisit(ExampleOfAVisitWithTwoTourists.USER_ID_JOE);
        Assertions.assertNotNull(positionAfter);
        Assertions.assertNotEquals(positionBefore.getName(), positionAfter.getName());
    }

    @AfterAll
    static void tearDown() {
        if (proxy != null) {
            proxy.close();
        }
    }
}
