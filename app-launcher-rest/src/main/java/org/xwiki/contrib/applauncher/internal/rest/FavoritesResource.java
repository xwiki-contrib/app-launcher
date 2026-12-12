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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response.Status;

import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.AppLauncherException;
import org.xwiki.contrib.applauncher.AppLauncherException.Reason;
import org.xwiki.contrib.applauncher.ShortcutReference;
import org.xwiki.contrib.applauncher.UserFavoritesManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.security.authorization.Right;

/**
 * The favorites of the current user, resolved against the catalog of the wiki named in the path:
 * {@code /wikis/{wikiName}/app-launcher/favorites}.
 * <p>
 * Reading requires the view right on the wiki; a guest gets the default shortcuts. Writing additionally requires a
 * valid CSRF token in the {@code XWiki-Form-Token} header and an authenticated user, and only ever modifies the profile
 * of the current user.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Named("org.xwiki.contrib.applauncher.internal.rest.FavoritesResource")
@Singleton
@Path(AbstractAppLauncherResource.ROOT_PATH + "/favorites")
public class FavoritesResource extends AbstractAppLauncherResource
{
    /**
     * The property of the request body holding the serialized references, in display order.
     */
    static final String SHORTCUTS = "shortcuts";

    private static final String INVALID_BODY =
        "The request body must be a JSON object whose [shortcuts] property is an array of shortcut references.";

    @Inject
    private UserFavoritesManager favoritesManager;

    /**
     * @param wikiName the wiki of the catalog
     * @return the favorites to display to the current user, as JSON objects
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<Map<String, Object>> getFavorites(@PathParam(WIKI_NAME) String wikiName)
    {
        return inWiki(wikiName, Right.VIEW,
            () -> toJSON(this.favoritesManager.getDisplayedFavorites(getCurrentUser())));
    }

    /**
     * Saves the favorites of the current user.
     *
     * @param wikiName the wiki of the catalog
     * @param formToken the CSRF token
     * @param body the request body, for example {@code {"shortcuts": ["app:ci", "app:git"]}}
     * @return the favorites to display to the current user after the save, as JSON objects
     */
    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public List<Map<String, Object>> setFavorites(@PathParam(WIKI_NAME) String wikiName,
        @HeaderParam(FORM_TOKEN_HEADER) String formToken, Map<String, Object> body)
    {
        checkFormToken(formToken);
        return inWiki(wikiName, Right.VIEW, () -> {
            DocumentReference user = getCurrentUser();
            if (user == null) {
                throw new WebApplicationException(Status.UNAUTHORIZED);
            }
            return toJSON(this.favoritesManager.setFavorites(user, parse(body)));
        });
    }

    private static List<ShortcutReference> parse(Map<String, Object> body) throws AppLauncherException
    {
        if (body == null || !(body.get(SHORTCUTS) instanceof List<?> values)) {
            throw new AppLauncherException(Reason.INVALID, INVALID_BODY);
        }
        List<ShortcutReference> references = new ArrayList<>(values.size());
        for (Object value : values) {
            if (!(value instanceof String serialized)) {
                throw new AppLauncherException(Reason.INVALID, INVALID_BODY);
            }
            try {
                references.add(ShortcutReference.parse(serialized));
            } catch (IllegalArgumentException e) {
                throw new AppLauncherException(Reason.INVALID, e.getMessage(), e);
            }
        }
        return references;
    }
}
