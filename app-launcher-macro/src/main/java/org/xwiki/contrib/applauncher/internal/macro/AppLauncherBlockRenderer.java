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
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.xwiki.bridge.DocumentAccessBridge;
import org.xwiki.component.annotation.Component;
import org.xwiki.component.manager.ComponentLookupException;
import org.xwiki.component.manager.ComponentManager;
import org.xwiki.contrib.applauncher.DisplayMode;
import org.xwiki.contrib.applauncher.LayoutContext;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutLayout;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.rendering.block.Block;
import org.xwiki.rendering.block.GroupBlock;
import org.xwiki.rendering.block.ParagraphBlock;
import org.xwiki.rendering.block.WordBlock;
import org.xwiki.rendering.macro.MacroExecutionException;
import org.xwiki.skinx.SkinExtension;

/**
 * Builds the block displayed by a App Launcher macro: the title, the messages and the shortcuts displayed by the
 * {@link ShortcutLayout} of the display mode, in a {@code app-launcher-block} element. Loads the style sheet of the
 * App Launcher blocks.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = AppLauncherBlockRenderer.class)
@Singleton
public class AppLauncherBlockRenderer
{
    /**
     * The style sheet of the App Launcher blocks, loaded from the JAR.
     */
    static final String STYLE_SHEET = "app-launcher/app-launcher.css";

    private static final String CLASS_PARAMETER = "class";

    @Inject
    @Named("context")
    private Provider<ComponentManager> componentManagerProvider;

    @Inject
    private ContextualLocalizationManager localization;

    @Inject
    @Named("ssrx")
    private SkinExtension styleSheets;

    @Inject
    @Named("jsrx")
    private SkinExtension javaScripts;

    @Inject
    private DocumentAccessBridge documentAccessBridge;

    @Inject
    private ScriptLabels labels;

    /**
     * @param blockType the type of block, put in the {@code data-app-launcher-block} attribute, for example {@code
     *     page}
     * @param display how the shortcuts are displayed, {@code null} for the default mode
     * @param title the title displayed above the shortcuts, ignored when blank
     * @param shortcuts the shortcuts to display, already resolved
     * @param messages the messages displayed before the shortcuts, see {@link #createMessage(String, String,
     *     Object...)}
     * @return the App Launcher block, or an empty list if there are neither shortcuts nor messages
     * @throws MacroExecutionException if no layout implements the display mode
     */
    public List<Block> render(String blockType, DisplayMode display, String title, List<Shortcut> shortcuts,
        List<Block> messages) throws MacroExecutionException
    {
        return render(blockType, display, title, shortcuts, messages, Map.of());
    }

    /**
     * @param blockType the type of block, put in the {@code data-app-launcher-block} attribute, for example {@code
     *     page}
     * @param display how the shortcuts are displayed, {@code null} for the default mode
     * @param title the title displayed above the shortcuts, ignored when blank
     * @param shortcuts the shortcuts to display, already resolved
     * @param messages the messages displayed before the shortcuts, see {@link #createMessage(String, String,
     *     Object...)}
     * @param attributes additional attributes of the App Launcher block element, for example {@code
     *     data-app-launcher-*}
     *     attributes used by the scripts
     * @return the App Launcher block, or an empty list if there are neither shortcuts nor messages
     * @throws MacroExecutionException if no layout implements the display mode
     */
    public List<Block> render(String blockType, DisplayMode display, String title, List<Shortcut> shortcuts,
        List<Block> messages, Map<String, String> attributes) throws MacroExecutionException
    {
        DisplayMode mode = display == null ? DisplayMode.CARDS : display;
        ShortcutLayout layout = getLayout(mode);

        List<Block> children = new ArrayList<>(messages);
        if (!shortcuts.isEmpty()) {
            children.addAll(layout.render(new LayoutContext(shortcuts)));
        }
        if (children.isEmpty()) {
            return List.of();
        }
        String trimmedTitle = StringUtils.trim(title);
        if (StringUtils.isNotEmpty(trimmedTitle)) {
            children.add(0,
                new ParagraphBlock(List.of(new WordBlock(trimmedTitle)), Map.of(CLASS_PARAMETER,
                    "app-launcher-title")));
        }
        this.styleSheets.use(STYLE_SHEET);

        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put(CLASS_PARAMETER, "app-launcher-block app-launcher-" + mode.getHint());
        parameters.put("data-app-launcher-block", blockType);
        parameters.putAll(attributes);
        if (mode != DisplayMode.ICONS) {
            addActions(parameters);
        }
        return List.of(new GroupBlock(children, parameters));
    }

    /**
     * @param type the type of message, i.e. the CSS class of the XWiki message box: {@code infomessage},
     *     {@code warningmessage}...
     * @param translationKey the key of the message
     * @param parameters the parameters of the message
     * @return the message box
     */
    public Block createMessage(String type, String translationKey, Object... parameters)
    {
        String message = StringUtils.defaultIfEmpty(this.localization.getTranslationPlain(translationKey, parameters),
            translationKey);
        return new GroupBlock(List.of(new WordBlock(message)), Map.of(CLASS_PARAMETER, "box " + type));
    }

    private void addActions(Map<String, String> parameters)
    {
        parameters.put("data-app-launcher-actions", "true");
        if (this.documentAccessBridge.getCurrentUserReference() != null) {
            parameters.put("data-app-launcher-user", Boolean.TRUE.toString());
        }
        parameters.put("data-app-launcher-labels", this.labels.getActionLabels());
        this.javaScripts.use(AppLauncherMacro.FAVORITES_SCRIPT);
    }

    private ShortcutLayout getLayout(DisplayMode display) throws MacroExecutionException
    {
        try {
            return this.componentManagerProvider.get().getInstance(ShortcutLayout.class, display.getHint());
        } catch (ComponentLookupException e) {
            throw new MacroExecutionException(
                String.format("No layout is available for the display mode [%s].", display.getHint()), e);
        }
    }
}
