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
package org.xwiki.contrib.applauncher.internal;

import java.util.Set;

import org.xwiki.eventstream.TargetableEvent;

/**
 * Event fired when a user suggests an application: the notification is addressed to the administrators only. Its type
 * is the name of this class, and the template displaying it is
 * {@code notification/org.xwiki.contrib.applauncher.internal.ApplicationSuggestedEvent.vm}.
 *
 * @version $Id$
 * @since 1.0.0
 */
public class ApplicationSuggestedEvent implements TargetableEvent
{
    private final Set<String> target;

    /**
     * Matches every event of this type, for a listener.
     */
    public ApplicationSuggestedEvent()
    {
        this(Set.of());
    }

    /**
     * @param target the serialized references of the users to warn
     */
    public ApplicationSuggestedEvent(Set<String> target)
    {
        this.target = Set.copyOf(target);
    }

    @Override
    public Set<String> getTarget()
    {
        return this.target;
    }

    @Override
    public boolean matches(Object otherEvent)
    {
        return otherEvent instanceof ApplicationSuggestedEvent;
    }
}
