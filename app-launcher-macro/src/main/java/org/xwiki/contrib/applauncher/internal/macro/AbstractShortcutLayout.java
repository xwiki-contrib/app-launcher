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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.inject.Inject;

import org.apache.commons.lang3.StringUtils;
import org.xwiki.contrib.applauncher.LayoutContext;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutLayout;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.rendering.block.Block;
import org.xwiki.rendering.block.BulletedListBlock;
import org.xwiki.rendering.block.FormatBlock;
import org.xwiki.rendering.block.ImageBlock;
import org.xwiki.rendering.block.LinkBlock;
import org.xwiki.rendering.block.ListItemBlock;
import org.xwiki.rendering.block.WordBlock;
import org.xwiki.rendering.listener.Format;
import org.xwiki.rendering.listener.reference.ResourceReference;
import org.xwiki.rendering.listener.reference.ResourceType;

/**
 * Common markup of the layouts: a list of links, each with the logo and the name of a shortcut. The display modes
 * differ by their style sheet and by the tooltip of the links. The actions of each shortcut are added by
 * {@code favorites.js}.
 *
 * @version $Id$
 */
public abstract class AbstractShortcutLayout implements ShortcutLayout
{
    /**
     * The number of background colors used for the initials, see {@code app-launcher.css}.
     */
    static final int INITIAL_COLOR_COUNT = 8;

    private static final String CLASS_PARAMETER = "class";

    private static final String NEW_WINDOW_KEY = "applauncher.shortcut.newWindow";

    @Inject
    private ContextualLocalizationManager localization;

    @Override
    public List<Block> render(LayoutContext context)
    {
        if (context.shortcuts().isEmpty()) {
            return List.of();
        }
        String newWindow =
            StringUtils.defaultIfEmpty(this.localization.getTranslationPlain(NEW_WINDOW_KEY), NEW_WINDOW_KEY);
        List<Block> cards = new ArrayList<>(context.shortcuts().size());
        for (Shortcut shortcut : context.shortcuts()) {
            Map<String, String> parameters = new LinkedHashMap<>();
            parameters.put(CLASS_PARAMETER, "app-launcher-card");
            parameters.put("data-app-launcher-id", shortcut.id());
            cards.add(new ListItemBlock(List.of(createLink(shortcut, newWindow)), parameters));
        }
        return List.of(new BulletedListBlock(cards, classParameter("app-launcher-cards")));
    }

    /**
     * @param shortcut a displayed shortcut
     * @return the tooltip of its link, ignored when blank
     */
    protected abstract String getTooltip(Shortcut shortcut);

    private Block createLink(Shortcut shortcut, String newWindow)
    {
        List<Block> content = new ArrayList<>();
        content.add(createIcon(shortcut));
        content.add(createText(shortcut.name(), "app-launcher-card-name"));
        content.add(createText(newWindow, "sr-only"));

        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put(CLASS_PARAMETER, "app-launcher-card-link");
        parameters.put("target", "_blank");
        parameters.put("rel", "noopener noreferrer");
        String tooltip = getTooltip(shortcut);
        if (StringUtils.isNotBlank(tooltip)) {
            parameters.put("title", tooltip);
        }
        return new LinkBlock(content, new ResourceReference(shortcut.url().toString(), ResourceType.URL), false,
            parameters);
    }

    private Block createIcon(Shortcut shortcut)
    {
        if (shortcut.iconUrl().isPresent()) {
            Map<String, String> parameters = new LinkedHashMap<>();
            parameters.put(CLASS_PARAMETER, "app-launcher-card-icon");
            // The name follows the logo: the logo is decorative.
            parameters.put("alt", "");
            return new ImageBlock(new ResourceReference(shortcut.iconUrl().get(), ResourceType.URL), false,
                parameters);
        }
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put(CLASS_PARAMETER, "app-launcher-card-icon app-launcher-initial app-launcher-initial-"
            + Math.floorMod(shortcut.id().hashCode(), INITIAL_COLOR_COUNT));
        parameters.put("aria-hidden", "true");
        return new FormatBlock(List.of(new WordBlock(getInitial(shortcut))), Format.NONE, parameters);
    }

    private static String getInitial(Shortcut shortcut)
    {
        String name = StringUtils.defaultIfBlank(shortcut.name().trim(), shortcut.id());
        return new String(Character.toChars(name.codePointAt(0))).toUpperCase(Locale.ROOT);
    }

    private static Block createText(String text, String cssClass)
    {
        return new FormatBlock(List.of(new WordBlock(text)), Format.NONE, classParameter(cssClass));
    }

    private static Map<String, String> classParameter(String cssClass)
    {
        return Map.of(CLASS_PARAMETER, cssClass);
    }
}
