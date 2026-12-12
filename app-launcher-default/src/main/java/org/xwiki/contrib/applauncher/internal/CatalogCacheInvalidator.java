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

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

import org.xwiki.bridge.event.DocumentCreatedEvent;
import org.xwiki.bridge.event.DocumentDeletedEvent;
import org.xwiki.bridge.event.DocumentUpdatedEvent;
import org.xwiki.component.annotation.Component;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.observation.AbstractEventListener;
import org.xwiki.observation.event.Event;

import com.xpn.xwiki.doc.XWikiDocument;

/**
 * Forgets the catalog of a wiki when one of its data or media pages is created, modified or deleted.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Named(CatalogCacheInvalidator.NAME)
@Singleton
public class CatalogCacheInvalidator extends AbstractEventListener
{
    /**
     * The name of the listener.
     */
    public static final String NAME = "applauncher.catalogCacheInvalidator";

    @Inject
    private CatalogStore store;

    /**
     * Creates the listener.
     */
    public CatalogCacheInvalidator()
    {
        super(NAME, new DocumentCreatedEvent(), new DocumentUpdatedEvent(), new DocumentDeletedEvent());
    }

    @Override
    public void onEvent(Event event, Object source, Object data)
    {
        DocumentReference reference = ((XWikiDocument) source).getDocumentReference();
        if (AppLauncherModel.isUnderSpace(reference, AppLauncherModel.DATA_SPACE)
            || AppLauncherModel.isUnderSpace(reference, AppLauncherModel.MEDIA_SPACE)) {
            this.store.invalidate(reference.getWikiReference().getName());
        }
    }
}
