/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.applauncher;

import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.AppLauncherException.Reason;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Unit tests for {@link AppLauncherException}.
 *
 * @version $Id$
 */
class AppLauncherExceptionTest
{
    @Test
    void reasonAndMessage()
    {
        AppLauncherException exception = new AppLauncherException(Reason.CONFLICT, "The page was modified.");

        assertEquals(Reason.CONFLICT, exception.getReason());
        assertEquals("The page was modified.", exception.getMessage());
        assertNull(exception.getCause());
    }

    @Test
    void reasonMessageAndCause()
    {
        Throwable cause = new IllegalStateException("Store error");
        AppLauncherException exception = new AppLauncherException(Reason.ERROR, "Failed to save.", cause);

        assertEquals(Reason.ERROR, exception.getReason());
        assertEquals("Failed to save.", exception.getMessage());
        assertSame(cause, exception.getCause());
    }
}
