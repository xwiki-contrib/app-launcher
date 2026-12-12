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

import java.util.Map;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;
import javax.ws.rs.Consumes;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;

import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.ApplicationSuggester;
import org.xwiki.contrib.applauncher.ApplicationSuggestion;
import org.xwiki.security.authorization.Right;

/**
 * Receives the application suggested by the current user: {@code POST /wikis/{wikiName}/app-launcher/suggestions}.
 * The suggestion is forwarded to the administrators and not stored. The request needs a valid CSRF token in the
 * {@code XWiki-Form-Token} header; a guest is refused by the suggester.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Named("org.xwiki.contrib.applauncher.internal.rest.SuggestionsResource")
@Singleton
@Path(AbstractAppLauncherResource.ROOT_PATH + "/suggestions")
public class SuggestionsResource extends AbstractAppLauncherResource
{
    @Inject
    private ApplicationSuggester suggester;

    /**
     * @param wikiName the wiki of the catalog
     * @param formToken the CSRF token
     * @param body the suggestion, with the properties {@code name}, {@code url}, {@code description},
     *     {@code category} and {@code comment}; only the name and the URL are mandatory
     * @return the status 204 once the suggestion is sent
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response suggest(@PathParam(WIKI_NAME) String wikiName, @HeaderParam(FORM_TOKEN_HEADER) String formToken,
        Map<String, Object> body)
    {
        checkFormToken(formToken);
        inWiki(wikiName, Right.VIEW, () -> {
            this.suggester.suggest(new ApplicationSuggestion(text(body, "name"), text(body, "url"),
                text(body, "description"), text(body, "category"), text(body, "comment")));
            return null;
        });
        return Response.status(Status.NO_CONTENT).build();
    }

    private static String text(Map<String, Object> body, String key)
    {
        return body != null && body.get(key) instanceof String value ? value : "";
    }
}
