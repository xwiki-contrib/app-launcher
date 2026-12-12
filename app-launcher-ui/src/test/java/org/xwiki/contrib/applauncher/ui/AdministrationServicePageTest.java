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
package org.xwiki.contrib.applauncher.ui;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.script.AdministrationScriptService;
import org.xwiki.contrib.applauncher.script.AppLauncherScriptService;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.rendering.syntax.Syntax;
import org.xwiki.script.service.ScriptService;
import org.xwiki.test.page.HTML50ComponentList;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.page.XWikiSyntax21ComponentList;

import com.fasterxml.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Page tests for {@code AppLauncher.Code.AdministrationService}: it returns the result of the administration script
 * service as JSON.
 *
 * @version $Id$
 */
@HTML50ComponentList
@XWikiSyntax21ComponentList
class AdministrationServicePageTest extends PageTest
{
    private static final DocumentReference SERVICE =
        new DocumentReference("xwiki", List.of("AppLauncher", "Code"), "AdministrationService");

    private AdministrationScriptService administrationService;

    @BeforeEach
    void setUp() throws Exception
    {
        AppLauncherScriptService appLauncherService = this.componentManager.registerMockComponent(ScriptService.class,
            "appLauncher", AppLauncherScriptService.class, false);
        this.administrationService = mock(AdministrationScriptService.class);
        when(appLauncherService.getAdministration()).thenReturn(this.administrationService);
        when(this.administrationService.handleAction()).thenReturn(Map.of("success", false, "errors",
            List.of("Invalid <request>."), "values", Map.of()));

        loadPage(SERVICE);
    }

    @Test
    void returnsResultAsJSON() throws Exception
    {
        this.context.setAction("get");
        setOutputSyntax(Syntax.PLAIN_1_0);

        JsonNode result = renderJSONPage(SERVICE);

        assertEquals(false, result.get("success").asBoolean());
        assertEquals("Invalid <request>.", result.get("errors").get(0).asText());
    }

    @Test
    void doesNothingWhenViewed() throws Exception
    {
        this.context.setAction("view");

        assertTrue(renderPage(SERVICE).isBlank());
        verify(this.administrationService, never()).handleAction();
    }
}
