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

import java.net.URI;
import java.util.List;
import java.util.Optional;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.script.AdministrationScriptService;
import org.xwiki.contrib.applauncher.script.AppLauncherScriptService;
import org.xwiki.csrf.script.CSRFTokenScriptService;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.rendering.internal.macro.message.ErrorMessageMacro;
import org.xwiki.rendering.internal.macro.message.InfoMessageMacro;
import org.xwiki.rendering.internal.macro.message.SuccessMessageMacro;
import org.xwiki.script.service.ScriptService;
import org.xwiki.test.annotation.ComponentList;
import org.xwiki.test.page.HTML50ComponentList;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.page.XWikiSyntax21ComponentList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Page tests for {@code AppLauncher.Code.AdministrationSheet}: the sheet only displays what the script services return,
 * with every value escaped.
 *
 * @version $Id$
 */
@HTML50ComponentList
@XWikiSyntax21ComponentList
@ComponentList({ ErrorMessageMacro.class, InfoMessageMacro.class, SuccessMessageMacro.class })
class AdministrationSheetPageTest extends PageTest
{
    private static final DocumentReference SHEET =
        new DocumentReference("xwiki", List.of("AppLauncher", "Code"), "AdministrationSheet");

    private static final Category DEV = new Category("dev", "Development", 1, false);

    private static final Category OLD = new Category("old", "Legacy", 2, true);

    private static final Label BETA = new Label("beta", "Beta", false);

    private static final Label DEPRECATED = new Label("deprecated", "Deprecated <b>", true);

    private AppLauncherScriptService appLauncherService;

    private AdministrationScriptService administrationService;

    @BeforeEach
    void setUp() throws Exception
    {
        this.appLauncherService = this.componentManager.registerMockComponent(ScriptService.class, "appLauncher",
            AppLauncherScriptService.class, false);
        this.administrationService = mock(AdministrationScriptService.class);
        when(this.appLauncherService.getAdministration()).thenReturn(this.administrationService);
        when(this.administrationService.hasAccess()).thenReturn(true);
        when(this.appLauncherService.getCategories(false)).thenReturn(List.of(DEV));
        when(this.appLauncherService.getCategories(true)).thenReturn(List.of(DEV, OLD));
        when(this.appLauncherService.getLabels(true)).thenReturn(List.of(BETA, DEPRECATED));
        CSRFTokenScriptService csrf = this.componentManager.registerMockComponent(ScriptService.class, "csrf",
            CSRFTokenScriptService.class, false);
        when(csrf.getToken()).thenReturn("secret\"token");

        loadPage(SHEET);
    }

    @Test
    void forbiddenWithoutAdministrationRight() throws Exception
    {
        when(this.administrationService.hasAccess()).thenReturn(false);

        Document document = renderHTMLPage(SHEET);

        assertTrue(document.text().contains("applauncher.administration.forbidden"));
        assertNull(document.selectFirst("form"));
        assertNull(document.getElementById("app-launcher-admin-config"));
    }

    @Test
    void lists() throws Exception
    {
        Document document = renderHTMLPage(SHEET);

        Element config = document.getElementById("app-launcher-admin-config");
        assertNotNull(config);
        assertEquals("secret\"token", config.attr("data-token"));
        assertTrue(config.attr("data-service-url").contains("AdministrationService"));
        assertNotNull(document.getElementById("app-launcher-admin-confirm"));
        assertEquals(3, document.select("a.btn-primary").size());
        assertTrue(document.text().contains("applauncher.administration.shortcuts.title"));
        assertTrue(document.text().contains("applauncher.administration.categories.title"));
        assertTrue(document.text().contains("applauncher.administration.labels.title"));
        assertTrue(document.getElementById("app-launcher-admin-config").hasAttr("data-confirm-delete-label"));
        assertFalse(document.text().contains("applauncher.administration.noCategory"));
        verify(this.administrationService, never()).saveShortcut(true);
    }

    @Test
    void listsWithoutCategory() throws Exception
    {
        when(this.appLauncherService.getCategories(false)).thenReturn(List.of());

        Document document = renderHTMLPage(SHEET);

        assertTrue(document.text().contains("applauncher.administration.noCategory"));
        // Only the buttons creating a category and a label.
        assertEquals(2, document.select("a.btn-primary").size());
    }

    @Test
    void shortcutCreationForm() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "shortcut");

        Document document = renderHTMLPage(SHEET);

        Element form = document.selectFirst("form.app-launcher-admin-form");
        assertNotNull(form);
        assertEquals("true", form.attr("data-app-launcher-creation"));
        assertEquals("multipart/form-data", form.attr("enctype"));
        assertEquals("secret\"token", form.selectFirst("input[name=form_token]").attr("value"));
        Element id = form.selectFirst("#app-launcher-id");
        assertEquals("id", id.attr("name"));
        // The skin does not style the URL fields by itself.
        assertTrue(form.selectFirst("#app-launcher-url").hasClass("form-control"));
        assertFalse(id.hasAttr("readonly"));
        // Archived categories are not proposed for a new shortcut.
        assertEquals(List.of("", "dev"), form.select("#app-launcher-category option").eachAttr("value"));
        assertNull(form.selectFirst("input[name=removeLogo]"));
        // Archived labels are not proposed either, and a label is optional.
        assertEquals(List.of("", "beta"), form.select("#app-launcher-tag option").eachAttr("value"));
        assertEquals("label", form.selectFirst("#app-launcher-tag").attr("name"));
    }

    @Test
    void shortcutEditionFormKeepsItsArchivedLabel() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "shortcut");
        this.stubRequest.put("appLauncherId", "ci");
        when(this.appLauncherService.getShortcut("ci")).thenReturn(new Shortcut("ci", "CI", "", "dev",
            URI.create("https://ci.example.org"), Optional.empty(), false, true, false, "deprecated"));

        Document document = renderHTMLPage(SHEET);

        Element form = document.selectFirst("form.app-launcher-admin-form");
        assertEquals(List.of("", "beta", "deprecated"), form.select("#app-launcher-tag option").eachAttr("value"));
        assertEquals("deprecated", form.selectFirst("#app-launcher-tag option[selected]").attr("value"));
        assertEquals("Deprecated <b>", form.selectFirst("#app-launcher-tag option[selected]").text());
    }

    @Test
    void labelCreationForm() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "label");
        // The identifier submitted by a creation form must not turn it into an edition form.
        this.stubRequest.put("id", "tools");

        Document document = renderHTMLPage(SHEET);

        Element form = document.selectFirst("form.app-launcher-admin-form");
        assertNotNull(form);
        assertEquals("label", form.attr("data-app-launcher-type"));
        assertEquals("true", form.attr("data-app-launcher-creation"));
        assertEquals("20", form.selectFirst("#app-launcher-text").attr("maxlength"));
        assertEquals("text", form.selectFirst("#app-launcher-text").attr("name"));
        assertFalse(form.selectFirst("#app-launcher-id").hasAttr("readonly"));
        assertFalse(document.text().contains("applauncher.administration.label.notFound"));
    }

    @Test
    void labelEditionForm() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "label");
        this.stubRequest.put("appLauncherId", "deprecated");
        when(this.appLauncherService.getLabel("deprecated")).thenReturn(DEPRECATED);

        Document document = renderHTMLPage(SHEET);

        Element form = document.selectFirst("form.app-launcher-admin-form");
        assertEquals("false", form.attr("data-app-launcher-creation"));
        assertNull(document.selectFirst("b"));
        assertEquals("Deprecated <b>", form.selectFirst("#app-launcher-text").attr("value"));
        assertTrue(form.selectFirst("input[name=archived]").hasAttr("checked"));
        assertTrue(form.selectFirst("#app-launcher-id").hasAttr("readonly"));
    }

    @Test
    void missingLabel() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "label");
        this.stubRequest.put("appLauncherId", "missing");

        Document document = renderHTMLPage(SHEET);

        assertNull(document.selectFirst("form.app-launcher-admin-form"));
        assertTrue(document.text().contains("applauncher.administration.label.notFound"));
    }

    /**
     * Regression test: the {@code id} field submitted by a creation form must not turn it into an edition form.
     */
    @Test
    void categoryCreationFormIgnoresSubmittedIdentifier() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "category");
        this.stubRequest.put("id", "tools");

        Document document = renderHTMLPage(SHEET);

        Element form = document.selectFirst("form.app-launcher-admin-form");
        assertNotNull(form);
        assertEquals("true", form.attr("data-app-launcher-creation"));
        assertFalse(form.attr("action").contains("appLauncherId"));
        assertFalse(document.text().contains("applauncher.administration.category.notFound"));
    }

    @Test
    void shortcutEditionFormEscapesValues() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "shortcut");
        this.stubRequest.put("appLauncherId", "ci");
        when(this.appLauncherService.getShortcut("ci")).thenReturn(new Shortcut("ci", "CI <script>alert(1)</script>",
            "Build \"&\" test", "old", URI.create("https://ci.example.org/?a=1&b=2"), Optional.of("/logo/ci.png"),
            true, true));

        Document document = renderHTMLPage(SHEET);

        Element form = document.selectFirst("form.app-launcher-admin-form");
        assertEquals("false", form.attr("data-app-launcher-creation"));
        assertNull(document.selectFirst("script:containsData(alert)"));
        assertEquals("CI <script>alert(1)</script>", form.selectFirst("#app-launcher-name").attr("value"));
        assertEquals("Build \"&\" test", form.selectFirst("#app-launcher-description").text());
        assertEquals("https://ci.example.org/?a=1&b=2", form.selectFirst("#app-launcher-url").attr("value"));
        // The identifier cannot be changed.
        assertTrue(form.selectFirst("#app-launcher-id").hasAttr("readonly"));
        assertEquals("ci", form.selectFirst("input[type=hidden][name=id]").attr("value"));
        // The archived category of the shortcut is kept.
        assertEquals("old", form.selectFirst("#app-launcher-category option[selected]").attr("value"));
        assertTrue(form.selectFirst("input[name=byDefault]").hasAttr("checked"));
        assertTrue(form.selectFirst("input[name=archived]").hasAttr("checked"));
        assertEquals("/logo/ci.png", form.selectFirst("img.app-launcher-admin-current-logo").attr("src"));
        assertNotNull(form.selectFirst("input[name=removeLogo]"));
    }

    @Test
    void missingShortcut() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "shortcut");
        this.stubRequest.put("appLauncherId", "missing");

        Document document = renderHTMLPage(SHEET);

        assertNull(document.selectFirst("form.app-launcher-admin-form"));
        assertTrue(document.text().contains("applauncher.administration.shortcut.notFound"));
    }

    @Test
    void categoryEditionForm() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "category");
        this.stubRequest.put("appLauncherId", "old");
        when(this.appLauncherService.getCategory("old")).thenReturn(OLD);

        Document document = renderHTMLPage(SHEET);

        Element form = document.selectFirst("form.app-launcher-admin-form");
        assertEquals("category", form.attr("data-app-launcher-type"));
        assertEquals("Legacy", form.selectFirst("#app-launcher-label").attr("value"));
        assertEquals("2", form.selectFirst("#app-launcher-order").attr("value"));
        assertTrue(form.selectFirst("input[name=archived]").hasAttr("checked"));
        assertTrue(form.selectFirst("#app-launcher-id").hasAttr("readonly"));
    }

    @Test
    void settingsForm() throws Exception
    {
        when(this.administrationService.getNewDuration()).thenReturn(21);

        Document document = renderHTMLPage(SHEET);

        assertTrue(document.text().contains("applauncher.administration.settings.title"));
        Element input = document.getElementById("app-launcher-new-duration");
        assertEquals("newDuration", input.attr("name"));
        assertEquals("21", input.attr("value"));
        assertEquals("0", input.attr("min"));
        assertEquals("365", input.attr("max"));
        assertEquals("secret\"token", input.closest("form").selectFirst("input[name=form_token]").attr("value"));
        assertTrue(input.closest("form").attr("action").contains("appLauncherForm=settings"));
    }

    /**
     * Regression test: the hint of the duration was displayed with its {@code {0}} placeholder.
     */
    @Test
    void settingsHintGivesTheMaximumDuration() throws Exception
    {
        Document document = renderHTMLPage(SHEET);

        Element input = document.getElementById("app-launcher-new-duration");
        assertEquals("applauncher.administration.settings.newDuration.hint [365]",
            input.closest("dl").selectFirst(".xHint").text());
    }

    @Test
    void settingsFormAfterAnError() throws Exception
    {
        this.stubRequest.put("appLauncherForm", "settings");

        Document document = renderHTMLPage(SHEET);

        assertNotNull(document.getElementById("app-launcher-new-duration"));
        assertTrue(document.text().contains("applauncher.administration.shortcuts.title"));
    }
}
