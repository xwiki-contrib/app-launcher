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

import org.xwiki.component.annotation.Role;
import org.xwiki.stability.Unstable;

/**
 * Forwards to the administrators the suggestion of a new application made by the current user, by a notification and
 * by e-mail. Nothing is stored by the extension.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Role
@Unstable
public interface ApplicationSuggester
{
    /**
     * Sends the suggestion to the members of the administrator group of the current wiki.
     *
     * @param suggestion the suggestion, validated with the same rules as a shortcut
     * @throws AppLauncherException with the reason {@link AppLauncherException.Reason#FORBIDDEN} for a guest,
     *     {@link AppLauncherException.Reason#INVALID} if the suggestion is invalid or the user sent too many
     *     suggestions, {@link AppLauncherException.Reason#ERROR} if nobody could be warned
     */
    void suggest(ApplicationSuggestion suggestion) throws AppLauncherException;
}
