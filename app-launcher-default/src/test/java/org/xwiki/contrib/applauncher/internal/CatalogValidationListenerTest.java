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

import org.junit.jupiter.api.Test;
import org.xwiki.bridge.event.DocumentCreatingEvent;
import org.xwiki.bridge.event.DocumentDeletingEvent;
import org.xwiki.bridge.event.DocumentUpdatingEvent;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.observation.event.CancelableEvent;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import com.xpn.xwiki.doc.XWikiDocument;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CatalogValidationListener}.
 *
 * @version $Id$
 */
@ComponentTest
class CatalogValidationListenerTest
{
    private static final DocumentReference REFERENCE =
        new DocumentReference("xwiki", AppLauncherModel.CATEGORIES_SPACE, "dev");

    @InjectMockComponents
    private CatalogValidationListener listener;

    @MockComponent
    private CatalogValidator validator;

    private final XWikiDocument document = mock(XWikiDocument.class);

    @Test
    void listensToSaveAndDeletion()
    {
        assertEquals(CatalogValidationListener.NAME, this.listener.getName());
        assertEquals(List.of(new DocumentCreatingEvent(), new DocumentUpdatingEvent(), new DocumentDeletingEvent()),
            this.listener.getEvents());
    }

    @Test
    void cancelsInvalidSave()
    {
        CatalogError urlError = CatalogError.of("applauncher.validation.shortcut.url.missing");
        CatalogError nameError = CatalogError.of("applauncher.validation.name.length", 60);
        when(this.validator.validateSave(this.document)).thenReturn(List.of(urlError, nameError));
        when(this.validator.getMessage(urlError)).thenReturn("The URL is mandatory.");
        when(this.validator.getMessage(nameError)).thenReturn("The name must contain 1 to 60 characters.");

        CancelableEvent event = new DocumentUpdatingEvent();
        this.listener.onEvent(event, this.document, null);

        assertTrue(event.isCanceled());
        assertEquals("The URL is mandatory. The name must contain 1 to 60 characters.", event.getReason());
    }

    @Test
    void acceptsValidSave()
    {
        when(this.validator.validateSave(this.document)).thenReturn(List.of());

        CancelableEvent event = new DocumentCreatingEvent();
        this.listener.onEvent(event, this.document, null);

        assertFalse(event.isCanceled());
    }

    @Test
    void cancelsInvalidDeletion()
    {
        CatalogError error = CatalogError.of("applauncher.validation.category.notEmpty", 2L);
        when(this.document.getDocumentReference()).thenReturn(REFERENCE);
        when(this.validator.validateDeletion(REFERENCE)).thenReturn(List.of(error));
        when(this.validator.getMessage(error)).thenReturn("This category contains 2 shortcut(s).");

        CancelableEvent event = new DocumentDeletingEvent();
        this.listener.onEvent(event, this.document, null);

        assertTrue(event.isCanceled());
        assertEquals("This category contains 2 shortcut(s).", event.getReason());
    }

    @Test
    void acceptsValidDeletion()
    {
        when(this.document.getDocumentReference()).thenReturn(REFERENCE);
        when(this.validator.validateDeletion(REFERENCE)).thenReturn(List.of());

        CancelableEvent event = new DocumentDeletingEvent();
        this.listener.onEvent(event, this.document, null);

        assertFalse(event.isCanceled());
    }
}
