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
package org.xwiki.contrib.applauncher.internal.rest;

import java.util.List;
import java.util.Map;

import javax.inject.Provider;
import javax.ws.rs.WebApplicationException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.wiki.descriptor.WikiDescriptorManager;

import com.xpn.xwiki.XWikiContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CategoriesResource}.
 *
 * @version $Id$
 */
@ComponentTest
class CategoriesResourceTest
{
    private static final String WIKI = "subwiki";

    @InjectMockComponents
    private CategoriesResource resource;

    @MockComponent
    private ShortcutCatalog catalog;

    @MockComponent
    private WikiDescriptorManager wikiDescriptorManager;

    @MockComponent
    private ContextualAuthorizationManager authorization;

    @MockComponent
    private Provider<XWikiContext> contextProvider;

    private final XWikiContext xcontext = mock(XWikiContext.class);

    @BeforeEach
    void setUp() throws Exception
    {
        when(this.contextProvider.get()).thenReturn(this.xcontext);
        when(this.xcontext.getWikiId()).thenReturn("xwiki");
        when(this.wikiDescriptorManager.exists(WIKI)).thenReturn(true);
        when(this.catalog.getCategories(false)).thenReturn(List.of(new Category("dev", "Development <tools>", 1,
            false), new Category("ops", "Operations", 2, false)));
    }

    @Test
    void getActiveCategoriesOfRequestedWiki()
    {
        when(this.authorization.hasAccess(Right.VIEW, new WikiReference(WIKI))).thenReturn(true);

        assertEquals(List.of(Map.of("id", "dev", "label", "Development <tools>", "order", 1),
            Map.of("id", "ops", "label", "Operations", "order", 2)), this.resource.getCategories(WIKI));
        verify(this.xcontext).setWikiId(WIKI);
        verify(this.xcontext).setWikiId("xwiki");
    }

    @Test
    void viewRightIsRequired()
    {
        WebApplicationException exception =
            assertThrows(WebApplicationException.class, () -> this.resource.getCategories(WIKI));

        assertEquals(403, exception.getResponse().getStatus());
    }
}
