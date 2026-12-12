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
package org.xwiki.contrib.applauncher.picker;

import java.util.List;
import java.util.Map;

import javax.script.ScriptContext;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.rendering.script.RenderingScriptService;
import org.xwiki.rendering.syntax.Syntax;
import org.xwiki.script.ScriptContextManager;
import org.xwiki.script.service.ScriptService;
import org.xwiki.template.TemplateManager;
import org.xwiki.test.page.HTML50ComponentList;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.page.XWikiSyntax21ComponentList;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Page tests for the {@code html_displayer/shortcutlist/edit.vm} template, displaying the shortcut picker in the
 * WYSIWYG macro editor.
 *
 * @version $Id$
 */
@HTML50ComponentList
@XWikiSyntax21ComponentList
class ShortcutListEditTemplateTest extends PageTest
{
    private static final String TEMPLATE = "html_displayer/shortcutlist/edit.vm";

    private TemplateManager templateManager;

    private ScriptContext scriptContext;

    @BeforeEach
    void setUp() throws Exception
    {
        this.templateManager = this.componentManager.getInstance(TemplateManager.class);
        this.scriptContext =
            this.componentManager.<ScriptContextManager>getInstance(ScriptContextManager.class).getScriptContext();
        RenderingScriptService renderingService = this.componentManager.registerMockComponent(ScriptService.class,
            "rendering", RenderingScriptService.class, false);
        when(renderingService.resolveSyntax("plain/1.0")).thenReturn(Syntax.PLAIN_1_0);
        this.context.setWikiId("sub wiki");
        this.stubRequest.setContextPath("/xwiki");
    }

    @Test
    void hiddenFieldCarriesParameterValue() throws Exception
    {
        Element picker = render(List.of("ci", "git"), "apps");

        Element field = picker.selectFirst("input[type=hidden].app-launcher-picker-value");
        assertEquals("apps", field.attr("name"));
        assertEquals("ci,git", field.attr("value"));
        // The controls built by the script must not be submitted: only the hidden field has a name.
        assertEquals(1, picker.select("[name]").size());
        assertEquals(1, picker.select(".app-launcher-picker-ui").size());
    }

    @Test
    void emptyValueWithoutDefault() throws Exception
    {
        Element picker = render(null, "apps");

        assertEquals("", picker.selectFirst("input.app-launcher-picker-value").attr("value"));
    }

    @Test
    void valuesAreEscaped() throws Exception
    {
        Element picker = render(List.of("a\"><script>alert(1)</script>"), "\"><script>alert(2)</script>");

        Element field = picker.selectFirst("input.app-launcher-picker-value");
        assertEquals("\"><script>alert(2)</script>", field.attr("name"));
        assertEquals("a\"><script>alert(1)</script>", field.attr("value"));
        assertTrue(picker.select("script").isEmpty());
    }

    @Test
    void restURLAndLabelsAreGivenToTheScript() throws Exception
    {
        Element picker = render(List.of(), "apps");

        assertEquals("/xwiki/rest/wikis/sub%20wiki/app-launcher", picker.attr("data-app-launcher-rest-url"));
        JsonNode labels = new ObjectMapper().readTree(picker.attr("data-app-launcher-l10n"));
        assertEquals(20, labels.size());
        // The test translations show the key and its parameters: the placeholders are kept for the script.
        assertEquals("applauncher.picker.moveUp [{0}, {1}, {2}]", labels.get("moveUp").asText());
        assertNull(labels.get("unknown"));
    }

    private Element render(List<String> value, String name) throws Exception
    {
        this.scriptContext.setAttribute("displayer",
            value == null ? Map.of("parameters", Map.of("name", name))
                : Map.of("value", value, "parameters", Map.of("name", name)),
            ScriptContext.ENGINE_SCOPE);
        Document document = Jsoup.parse(this.templateManager.render(TEMPLATE));
        return document.selectFirst(".app-launcher-picker");
    }
}
