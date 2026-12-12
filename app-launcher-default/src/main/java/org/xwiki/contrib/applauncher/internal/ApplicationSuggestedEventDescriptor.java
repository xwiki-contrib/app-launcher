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

import javax.inject.Named;
import javax.inject.Singleton;

import org.xwiki.component.annotation.Component;
import org.xwiki.eventstream.AbstractRecordableEventDescriptor;

/**
 * Describes {@link ApplicationSuggestedEvent} in the notification settings of the users.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Named("org.xwiki.contrib.applauncher.internal.ApplicationSuggestedEvent")
@Singleton
public class ApplicationSuggestedEventDescriptor extends AbstractRecordableEventDescriptor
{
    /**
     * The type of the event, as recorded in the event stream.
     */
    public static final String EVENT_TYPE = ApplicationSuggestedEvent.class.getCanonicalName();

    /**
     * The identifier of the application, used as the source of the event.
     */
    public static final String APPLICATION = "AppLauncher";

    /**
     * Creates the descriptor.
     */
    public ApplicationSuggestedEventDescriptor()
    {
        super("applauncher.suggestion.event.name", "applauncher.suggestion.event.description");
    }

    @Override
    public String getEventType()
    {
        return EVENT_TYPE;
    }

    @Override
    public String getApplicationId()
    {
        return APPLICATION;
    }

    @Override
    public String getApplicationIcon()
    {
        return "th";
    }
}
