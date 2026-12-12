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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.xwiki.bridge.event.DocumentCreatedEvent;
import org.xwiki.bridge.event.DocumentDeletedEvent;
import org.xwiki.bridge.event.DocumentUpdatedEvent;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import com.xpn.xwiki.doc.XWikiDocument;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Unit tests for {@link CatalogCacheInvalidator}.
 *
 * @version $Id$
 */
@ComponentTest
class CatalogCacheInvalidatorTest
{
    @InjectMockComponents
    private CatalogCacheInvalidator invalidator;

    @MockComponent
    private CatalogStore store;

    @Test
    void listensToDocumentChanges()
    {
        assertEquals(CatalogCacheInvalidator.NAME, this.invalidator.getName());
        assertEquals(List.of(new DocumentCreatedEvent(), new DocumentUpdatedEvent(), new DocumentDeletedEvent()),
            this.invalidator.getEvents());
    }

    @ParameterizedTest
    @ValueSource(strings = { "AppLauncher.Data.Shortcuts", "AppLauncher.Data.Categories", "AppLauncher.Data",
        "AppLauncher.Media" })
    void invalidatesOnCatalogChange(String space)
    {
        this.invalidator.onEvent(new DocumentUpdatedEvent(), document("subwiki", space), null);

        verify(this.store).invalidate("subwiki");
    }

    @ParameterizedTest
    @ValueSource(strings = { "Main", "AppLauncher", "AppLauncher.Code", "Sandbox.AppLauncher.Data",
        "AppLauncher.Database" })
    void ignoresOtherChanges(String space)
    {
        this.invalidator.onEvent(new DocumentDeletedEvent(), document("xwiki", space), null);

        verify(this.store, never()).invalidate(anyString());
    }

    private XWikiDocument document(String wiki, String space)
    {
        return new XWikiDocument(new DocumentReference(wiki, List.of(space.split("\\.")), "Page"));
    }
}
