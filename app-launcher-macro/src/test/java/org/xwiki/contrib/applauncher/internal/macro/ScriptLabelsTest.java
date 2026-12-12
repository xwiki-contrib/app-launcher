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
package org.xwiki.contrib.applauncher.internal.macro;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ScriptLabels}.
 *
 * @version $Id$
 */
@ComponentTest
class ScriptLabelsTest
{
    @InjectMockComponents
    private ScriptLabels labels;

    @MockComponent
    private ContextualLocalizationManager localization;

    @Test
    void toJSONEscapesSpecialCharacters()
    {
        assertEquals("\"a \\\"quoted\\\" \\\\ value\\u000a\\u0009</script> é\"",
            ScriptLabels.toJSON("a \"quoted\" \\ value\n\t</script> é"));
    }

    @Test
    void translationKeepsThePlaceholders()
    {
        when(this.localization.getTranslationPlain("applauncher.page.manage", "{0}", "{1}", "{2}"))
            .thenReturn("Manage {0}");

        assertEquals("Manage {0}", this.labels.translate("applauncher.page.manage"));
    }

    @Test
    void missingTranslationIsReplacedByItsKey()
    {
        when(this.localization.getTranslationPlain(any(), any(Object[].class))).thenReturn(null, "");

        assertEquals("applauncher.a", this.labels.translate("applauncher.a"));
        assertEquals("applauncher.b", this.labels.translate("applauncher.b"));
    }

    @Test
    void labelsOfTheBlock()
    {
        when(this.localization.getTranslationPlain(any(), any(Object[].class)))
            .thenAnswer(invocation -> "T:" + invocation.getArgument(0));

        String json = this.labels.getLabels("page", "applauncher.page.", List.of("manage"));

        assertEquals("{\"page\":{\"manage\":\"T:applauncher.page.manage\","
            + "\"newWindow\":\"T:applauncher.shortcut.newWindow\"}}", json);
    }
}
