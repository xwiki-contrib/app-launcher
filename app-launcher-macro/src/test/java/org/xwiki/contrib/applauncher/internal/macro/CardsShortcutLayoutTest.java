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

import java.net.URI;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.xwiki.contrib.applauncher.LayoutContext;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.rendering.block.Block;
import org.xwiki.rendering.block.FormatBlock;
import org.xwiki.rendering.block.WordBlock;
import org.xwiki.rendering.block.match.ClassBlockMatcher;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for {@link CardsShortcutLayout}. The produced HTML is checked by the rendering tests.
 *
 * @version $Id$
 */
@ComponentTest
class CardsShortcutLayoutTest
{
    @InjectMockComponents
    private CardsShortcutLayout layout;

    @MockComponent
    private ContextualLocalizationManager localization;

    @Test
    void nothingToDisplay()
    {
        assertEquals(List.of(), this.layout.render(new LayoutContext(List.of())));
    }

    @Test
    void initialOfBlankNameIsTakenFromIdentifier()
    {
        Shortcut shortcut = new Shortcut("wiki", " ", "", "dev", URI.create("https://wiki.example.org"),
            Optional.empty(), false, false);

        List<Block> result = this.layout.render(new LayoutContext(List.of(shortcut)));

        FormatBlock initial = result.get(0).getFirstBlock(
            block -> block instanceof FormatBlock && String.valueOf(((FormatBlock) block).getParameter("class"))
                .contains("app-launcher-initial"), Block.Axes.DESCENDANT);
        assertEquals("W", ((WordBlock) initial.getChildren().get(0)).getWord());
        // Untranslated label: the key is displayed.
        assertEquals("applauncher.shortcut.newWindow",
            result.get(0).<WordBlock>getBlocks(new ClassBlockMatcher(WordBlock.class), Block.Axes.DESCENDANT)
                .get(2).getWord());
    }
}
