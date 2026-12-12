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
package org.xwiki.contrib.applauncher.internal.rest;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;

import org.xwiki.contrib.applauncher.AppLauncherException;
import org.xwiki.contrib.applauncher.AppLauncherException.Reason;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.csrf.CSRFToken;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.rest.XWikiRestComponent;
import org.xwiki.security.authorization.ContextualAuthorizationManager;
import org.xwiki.security.authorization.Right;
import org.xwiki.wiki.descriptor.WikiDescriptorManager;
import org.xwiki.wiki.manager.WikiManagerException;

import com.xpn.xwiki.XWikiContext;

/**
 * Base class of the App Launcher REST resources, located under {@code /wikis/{wikiName}/app-launcher}: the catalog read
 * or
 * written is the one of the wiki named in the path.
 *
 * @version $Id$
 * @since 1.0.0
 */
public abstract class AbstractAppLauncherResource implements XWikiRestComponent
{
    /**
     * The root path of the App Launcher resources.
     */
    protected static final String ROOT_PATH = "/wikis/{wikiName}/app-launcher";

    /**
     * The name of the path parameter holding the wiki name.
     */
    protected static final String WIKI_NAME = "wikiName";

    /**
     * The HTTP header holding the CSRF token, required by every write. XWiki itself only checks it for some
     * {@code POST} requests.
     */
    protected static final String FORM_TOKEN_HEADER = "XWiki-Form-Token";

    private static final String APP_SOURCE = "app";

    private static final Map<Reason, Status> STATUSES = new EnumMap<>(Reason.class);

    static {
        STATUSES.put(Reason.INVALID, Status.BAD_REQUEST);
        STATUSES.put(Reason.FORBIDDEN, Status.FORBIDDEN);
        STATUSES.put(Reason.NOT_FOUND, Status.NOT_FOUND);
        STATUSES.put(Reason.CONFLICT, Status.CONFLICT);
        STATUSES.put(Reason.ERROR, Status.INTERNAL_SERVER_ERROR);
    }

    /**
     * An action run by a resource, that may fail with a {@link AppLauncherException}.
     *
     * @param <T> the type of the result
     */
    @FunctionalInterface
    protected interface AppLauncherAction<T>
    {
        /**
         * @return the result of the action
         * @throws AppLauncherException if the action fails
         */
        T run() throws AppLauncherException;
    }

    @Inject
    private ShortcutCatalog catalog;

    @Inject
    private Provider<XWikiContext> contextProvider;

    @Inject
    private WikiDescriptorManager wikiDescriptorManager;

    @Inject
    private ContextualAuthorizationManager authorization;

    @Inject
    private CSRFToken csrfToken;

    /**
     * Runs an action in the given wiki, after checking that the current user has the given right on it.
     *
     * @param <T> the type of the result
     * @param wikiName the wiki named in the path
     * @param right the right the current user must have on the wiki
     * @param action the action to run
     * @return the result of the action
     * @throws WebApplicationException with status 404 if the wiki doesn't exist, 403 if the current user doesn't have
     *     the right, 500 if the wiki can't be checked, or the status matching the {@link AppLauncherException} thrown
     * by
     *     the action
     */
    protected <T> T inWiki(String wikiName, Right right, AppLauncherAction<T> action)
    {
        checkWikiExists(wikiName);
        XWikiContext xcontext = this.contextProvider.get();
        String currentWiki = xcontext.getWikiId();
        try {
            xcontext.setWikiId(wikiName);
            checkRight(right, wikiName);
            return action.run();
        } catch (AppLauncherException e) {
            throw toWebApplicationException(e);
        } finally {
            xcontext.setWikiId(currentWiki);
        }
    }

    /**
     * @param right a right the current user must have on the wiki
     * @param wikiName the wiki
     * @throws WebApplicationException with status 403 if the current user doesn't have the right
     */
    protected void checkRight(Right right, String wikiName)
    {
        if (!this.authorization.hasAccess(right, new WikiReference(wikiName))) {
            throw new WebApplicationException(Status.FORBIDDEN);
        }
    }

    /**
     * Checks the CSRF token of a write request. The header may hold several comma-separated values: the XWiki
     * JavaScript ({@code xwiki.js}) appends the token to every same-origin request, so a caller that also sets it
     * sends it twice, which the browser merges into {@code token, token}. Every value must be a valid token.
     *
     * @param formToken the CSRF token header sent with a write request
     * @throws WebApplicationException with status 403 if the token is missing or invalid
     */
    protected void checkFormToken(String formToken)
    {
        if (formToken == null || !Arrays.stream(formToken.split(",", -1)).map(String::strip)
            .allMatch(token -> !token.isEmpty() && this.csrfToken.isTokenValid(token))) {
            throw new WebApplicationException(
                Response.status(Status.FORBIDDEN).entity("Invalid or missing form token.")
                    .type(MediaType.TEXT_PLAIN_TYPE).build());
        }
    }

    /**
     * @return the current user, {@code null} for a guest
     */
    protected DocumentReference getCurrentUser()
    {
        return this.contextProvider.get().getUserReference();
    }

    /**
     * @return the catalog of the wiki the request is running in
     */
    protected ShortcutCatalog getCatalog()
    {
        return this.catalog;
    }

    /**
     * @param shortcuts shortcuts of the catalog
     * @return the shortcuts, as JSON objects
     */
    protected List<Map<String, Object>> toJSON(List<Shortcut> shortcuts)
    {
        return shortcuts.stream().map(this::toJSON).toList();
    }

    private Map<String, Object> toJSON(Shortcut shortcut)
    {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", shortcut.id());
        json.put("reference", new ShortcutReference(APP_SOURCE, shortcut.id()).serialize());
        json.put("name", shortcut.name());
        json.put("description", shortcut.description());
        json.put("category", shortcut.categoryId());
        json.put("url", shortcut.url().toString());
        json.put("iconUrl", shortcut.iconUrl().orElse(null));
        json.put("byDefault", shortcut.byDefault());
        json.put("recommended", shortcut.recommended());
        // The text of the label, shown on the tile; an archived label is no longer displayed.
        json.put("label", this.catalog.getLabel(shortcut.labelId()).filter(label -> !label.archived())
            .map(Label::text).orElse(null));
        json.put("isNew", this.catalog.isNew(shortcut));
        json.put("archived", shortcut.archived());
        return json;
    }

    private static WebApplicationException toWebApplicationException(AppLauncherException exception)
    {
        Response response = Response.status(STATUSES.get(exception.getReason())).entity(exception.getMessage())
            .type(MediaType.TEXT_PLAIN_TYPE).build();
        return new WebApplicationException(exception, response);
    }

    private void checkWikiExists(String wikiName)
    {
        try {
            if (!this.wikiDescriptorManager.exists(wikiName)) {
                throw new WebApplicationException(Status.NOT_FOUND);
            }
        } catch (WikiManagerException e) {
            throw new WebApplicationException(e, Status.INTERNAL_SERVER_ERROR);
        }
    }
}
