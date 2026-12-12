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

import org.xwiki.stability.Unstable;

/**
 * Error raised by a App Launcher operation, with a {@link Reason} that tells the caller why it failed. The REST layer
 * translates the reason into an HTTP status.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Unstable
public class AppLauncherException extends Exception
{
    /**
     * Why an operation failed.
     */
    public enum Reason
    {
        /**
         * The input of the operation is invalid.
         */
        INVALID,

        /**
         * The current user is not allowed to perform the operation.
         */
        FORBIDDEN,

        /**
         * The target of the operation doesn't exist.
         */
        NOT_FOUND,

        /**
         * The target of the operation was modified since it was read.
         */
        CONFLICT,

        /**
         * The operation failed for a technical reason, for example a storage error.
         */
        ERROR
    }

    private static final long serialVersionUID = 1L;

    private final Reason reason;

    /**
     * @param reason why the operation failed
     * @param message the technical description of the error
     */
    public AppLauncherException(Reason reason, String message)
    {
        super(message);
        this.reason = reason;
    }

    /**
     * @param reason why the operation failed
     * @param message the technical description of the error
     * @param cause the cause of the error
     */
    public AppLauncherException(Reason reason, String message, Throwable cause)
    {
        super(message, cause);
        this.reason = reason;
    }

    /**
     * @return why the operation failed
     */
    public Reason getReason()
    {
        return this.reason;
    }
}
