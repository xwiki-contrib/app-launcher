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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

import org.xwiki.bridge.DocumentAccessBridge;
import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.DisplayMode;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutListSource;
import org.xwiki.contrib.applauncher.UserFavoritesManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.rendering.block.Block;
import org.xwiki.rendering.macro.MacroExecutionException;
import org.xwiki.skinx.SkinExtension;

/**
 * Builds the block of the {@code favorites} and {@code personal} sources of the {@link AppLauncherMacro}: the favorites
 * of the user viewing the page, with the "Manage my applications" link for authenticated users.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = FavoritesBlockRenderer.class)
@Singleton
public class FavoritesBlockRenderer
{
    private static final String EMPTY = "empty";

    private static final String USER_PREFIX = "applauncher.user.";

    private static final List<String> USER_KEYS =
        List.of("manage", EMPTY);

    @Inject
    private UserFavoritesManager favoritesManager;

    @Inject
    private AppLauncherBlockRenderer blockRenderer;

    @Inject
    private DocumentAccessBridge documentAccessBridge;

    @Inject
    private ScriptLabels labels;

    @Inject
    @Named("jsrx")
    private SkinExtension javaScripts;

    /**
     * @param source {@link ShortcutListSource#FAVORITES} or {@link ShortcutListSource#PERSONAL}
     * @param parameters the parameters of the macro
     * @return the App Launcher block, or an empty list if there is nothing to show
     * @throws MacroExecutionException if the limit is invalid or no layout implements the display mode
     */
    List<Block> render(ShortcutListSource source, AppLauncherMacroParameters parameters) throws MacroExecutionException
    {
        Integer limit = parameters.getLimit();
        if (limit != null && limit < 1) {
            throw new MacroExecutionException(
                String.format("The [limit] parameter must be at least 1, got [%s].", limit));
        }
        DocumentReference user = this.documentAccessBridge.getCurrentUserReference();
        if (user == null && source == ShortcutListSource.PERSONAL) {
            return List.of();
        }
        List<Shortcut> shortcuts = getShortcuts(source, user, limit);
        if (user == null) {
            return this.blockRenderer.render(source.getHint(), parameters.getDisplay(), parameters.getTitle(),
                shortcuts, List.of());
        }

        List<Block> messages = shortcuts.isEmpty()
            ? List.of(this.blockRenderer.createMessage("infomessage", USER_PREFIX + EMPTY)) : List.of();
        Map<String, String> attributes = new LinkedHashMap<>();
        attributes.put("data-app-launcher-manage", "true");
        if (limit != null) {
            attributes.put("data-app-launcher-limit", String.valueOf(limit));
        }
        attributes.put("data-app-launcher-l10n", this.labels.getLabels("user", USER_PREFIX, USER_KEYS));
        List<Block> result = this.blockRenderer.render(source.getHint(), parameters.getDisplay(),
            parameters.getTitle(), shortcuts, messages, attributes);
        // It adds the link to the Applications page. The other display modes already load it for the actions.
        if (parameters.getDisplay() == DisplayMode.ICONS) {
            this.javaScripts.use(AppLauncherMacro.FAVORITES_SCRIPT);
        }
        return result;
    }

    private List<Shortcut> getShortcuts(ShortcutListSource source, DocumentReference user, Integer limit)
    {
        List<Shortcut> shortcuts = this.favoritesManager.getDisplayedFavorites(user);
        if (source == ShortcutListSource.PERSONAL) {
            shortcuts = shortcuts.stream().filter(shortcut -> !shortcut.byDefault()).toList();
        }
        return limit != null && shortcuts.size() > limit ? shortcuts.subList(0, limit) : shortcuts;
    }
}
