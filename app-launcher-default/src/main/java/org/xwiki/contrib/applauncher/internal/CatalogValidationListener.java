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

import java.util.List;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

import org.xwiki.bridge.event.DocumentCreatingEvent;
import org.xwiki.bridge.event.DocumentDeletingEvent;
import org.xwiki.bridge.event.DocumentUpdatingEvent;
import org.xwiki.component.annotation.Component;
import org.xwiki.observation.AbstractEventListener;
import org.xwiki.observation.event.CancelableEvent;
import org.xwiki.observation.event.Event;

import com.xpn.xwiki.doc.XWikiDocument;

/**
 * Cancels the save or the deletion of catalog data breaking the rules checked by {@link CatalogValidator}. The
 * reason of the cancellation lists the messages of the broken rules.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Named(CatalogValidationListener.NAME)
@Singleton
public class CatalogValidationListener extends AbstractEventListener
{
    /**
     * The name of the listener.
     */
    public static final String NAME = "applauncher.catalogValidation";

    @Inject
    private CatalogValidator validator;

    /**
     * Creates the listener.
     */
    public CatalogValidationListener()
    {
        super(NAME, new DocumentCreatingEvent(), new DocumentUpdatingEvent(), new DocumentDeletingEvent());
    }

    @Override
    public void onEvent(Event event, Object source, Object data)
    {
        XWikiDocument document = (XWikiDocument) source;
        List<CatalogError> errors = event instanceof DocumentDeletingEvent
            ? this.validator.validateDeletion(document.getDocumentReference())
            : this.validator.validateSave(document);
        if (!errors.isEmpty()) {
            ((CancelableEvent) event)
                .cancel(errors.stream().map(this.validator::getMessage).collect(Collectors.joining(" ")));
        }
    }
}
