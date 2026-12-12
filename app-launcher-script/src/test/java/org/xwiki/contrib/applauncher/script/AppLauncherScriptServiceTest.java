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
package org.xwiki.contrib.applauncher.script;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.script.service.ScriptService;
import org.xwiki.test.annotation.BeforeComponent;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectComponentManager;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;
import org.xwiki.test.mockito.MockitoComponentManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AppLauncherScriptService}.
 *
 * @version $Id$
 */
@ComponentTest
class AppLauncherScriptServiceTest
{
    private static final Category DEV = new Category("dev", "Development", 1, false);

    private static final Category OLD = new Category("old", "Legacy", 2, true);

    private static final Shortcut CI = new Shortcut("ci", "CI", "", "dev", URI.create("https://ci.example.org"),
        Optional.empty(), false, false);

    @InjectComponentManager
    private MockitoComponentManager componentManager;

    @InjectMockComponents(role = ScriptService.class)
    private AppLauncherScriptService service;

    @MockComponent
    private ShortcutCatalog catalog;

    private final AdministrationScriptService administration = mock(AdministrationScriptService.class);

    @BeforeComponent
    void registerAdministration() throws Exception
    {
        this.componentManager.registerComponent(ScriptService.class, AdministrationScriptService.ROLE_HINT,
            this.administration);
    }

    @Test
    void readCatalog()
    {
        when(this.catalog.getCategories(true)).thenReturn(List.of(DEV, OLD));
        when(this.catalog.getCategories(false)).thenReturn(List.of(DEV));
        when(this.catalog.getShortcuts(false)).thenReturn(List.of(CI));
        when(this.catalog.getShortcut("ci")).thenReturn(Optional.of(CI));

        assertEquals(List.of(DEV), this.service.getCategories(false));
        assertEquals(List.of(CI), this.service.getShortcuts(false));
        assertEquals(CI, this.service.getShortcut("ci"));
        assertNull(this.service.getShortcut("git"));
        assertEquals(OLD, this.service.getCategory("old"));
        assertNull(this.service.getCategory("missing"));
    }

    @Test
    void readLabels()
    {
        Label beta = new Label("beta", "Beta", false);
        when(this.catalog.getLabels(false)).thenReturn(List.of(beta));
        when(this.catalog.getLabel("beta")).thenReturn(Optional.of(beta));
        when(this.catalog.getLabel("missing")).thenReturn(Optional.empty());

        assertEquals(List.of(beta), this.service.getLabels(false));
        assertEquals(beta, this.service.getLabel("beta"));
        assertNull(this.service.getLabel("missing"));
    }

    @Test
    void getAdministration()
    {
        assertSame(this.administration, this.service.getAdministration());
    }

    @Test
    void isNew()
    {
        when(this.catalog.isNew(CI)).thenReturn(true);

        assertEquals(true, this.service.isNew(CI));
    }
}
