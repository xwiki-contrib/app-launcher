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
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.xwiki.component.annotation.Component;
import org.xwiki.localization.ContextualLocalizationManager;

/**
 * Provides the translated labels used by the scripts of the App Launcher blocks. They are given to the script in a
 * {@code data-app-launcher-l10n} attribute, as a JSON object, and keep their {@code {0}} placeholders for the script to
 * fill.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = ScriptLabels.class)
@Singleton
public class ScriptLabels
{
    private static final String NEW_WINDOW_KEY = "applauncher.shortcut.newWindow";

    private static final List<String> ACTION_KEYS = List.of("actions.information", "actions.add", "actions.remove",
        "actions.mandatory", "actions.url", "actions.description", "actions.category", "actions.new",
        "actions.labels", "user.close", "user.saved", "user.saveError", "user.loadError", "shortcut.newWindow");

    /**
     * Kept in the translations used by the scripts, which fill them.
     */
    private static final Object[] PLACEHOLDERS = {"{0}", "{1}", "{2}"};

    @Inject
    private ContextualLocalizationManager localization;

    /**
     * @param zone the key of the labels of the block in the result, for example {@code user}
     * @param prefix the common prefix of the translation keys of the block labels, for example
     *     {@code applauncher.user.}
     * @param keys the keys of the block labels, without the prefix
     * @return the labels of the block, with the label of the links opening in a new window, as a JSON object:
     *     {@code {"<zone>": {...}}}
     */
    String getLabels(String zone, String prefix, List<String> keys)
    {
        Map<String, String> labels = new LinkedHashMap<>();
        keys.forEach(key -> labels.put(key, translate(prefix + key)));
        labels.put("newWindow", translate(NEW_WINDOW_KEY));
        return '{' + toJSON(zone) + ':' + toJSON(labels) + '}';
    }

    /**
     * @return the labels of the actions of the shortcuts (star and information window), as a flat JSON object whose
     *     keys are the translation keys without the {@code applauncher.} prefix
     */
    String getActionLabels()
    {
        Map<String, String> labels = new LinkedHashMap<>();
        ACTION_KEYS.forEach(key -> labels.put(key, translate("applauncher." + key)));
        return toJSON(labels);
    }

    /**
     * @param key a translation key
     * @return the translation, with the placeholders kept, or the key if there is no translation
     */
    String translate(String key)
    {
        return StringUtils.defaultIfEmpty(this.localization.getTranslationPlain(key, PLACEHOLDERS), key);
    }

    private static String toJSON(Map<String, String> values)
    {
        StringBuilder json = new StringBuilder("{");
        values.forEach((key, value) -> {
            if (json.length() > 1) {
                json.append(',');
            }
            json.append(toJSON(key)).append(':').append(toJSON(value));
        });
        return json.append('}').toString();
    }

    /**
     * @param text a text
     * @return the text as a JSON string
     */
    static String toJSON(String text)
    {
        StringBuilder json = new StringBuilder("\"");
        text.chars().forEach(character -> {
            if (character == '"' || character == '\\') {
                json.append('\\').append((char) character);
            } else if (character < 0x20) {
                json.append(String.format("\\u%04x", character));
            } else {
                json.append((char) character);
            }
        });
        return json.append('"').toString();
    }
}
