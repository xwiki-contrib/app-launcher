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
package org.xwiki.contrib.applauncher.script;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.slf4j.Logger;
import org.xwiki.attachment.validation.AttachmentValidationException;
import org.xwiki.component.annotation.Component;
import org.xwiki.container.Container;
import org.xwiki.container.Request;
import org.xwiki.container.servlet.ServletRequest;
import org.xwiki.contrib.applauncher.internal.AdministrationResult;
import org.xwiki.contrib.applauncher.internal.AppLauncherModel;
import org.xwiki.contrib.applauncher.internal.CatalogAdministration;
import org.xwiki.contrib.applauncher.internal.CatalogEntryType;
import org.xwiki.contrib.applauncher.internal.CatalogError;
import org.xwiki.contrib.applauncher.internal.CatalogValidator;
import org.xwiki.contrib.applauncher.internal.CategoryInput;
import org.xwiki.contrib.applauncher.internal.LabelInput;
import org.xwiki.contrib.applauncher.internal.LogoInput;
import org.xwiki.contrib.applauncher.internal.ShortcutInput;
import org.xwiki.csrf.CSRFToken;
import org.xwiki.script.service.ScriptService;
import org.xwiki.security.authorization.AccessDeniedException;
import org.xwiki.stability.Unstable;

import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.plugin.fileupload.FileUploadPlugin;

/**
 * Administration of the App Launcher catalog from the administration section ({@code
 * $services.appLauncher.administration}).
 * <p>
 * The modifications read their values from the current request, require a {@code POST} request with a valid CSRF
 * token ({@code form_token}), and are delegated to {@link CatalogAdministration}, which checks the administration
 * right. Every method returns a map ready to be displayed or serialized as JSON:
 * <ul>
 * <li>{@code success}: whether the operation succeeded;</li>
 * <li>{@code errors}: the translated error messages;</li>
 * <li>{@code values}: the submitted values, to fill the form again after an error;</li>
 * <li>{@code id}: the proposed identifier, for the {@code proposeId} action.</li>
 * </ul>
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Unstable
@Named(AdministrationScriptService.ROLE_HINT)
@Singleton
public class AdministrationScriptService implements ScriptService
{
    /**
     * The hint of this script service.
     */
    public static final String ROLE_HINT = "appLauncher.administration";

    private static final String ID = "id";

    private static final String NAME = "name";

    private static final String DESCRIPTION = "description";

    private static final String CATEGORY = "category";

    private static final String URL = "url";

    private static final String BY_DEFAULT = "byDefault";

    private static final String RECOMMENDED = "recommended";

    private static final String LABEL = "label";

    private static final String TEXT = "text";

    private static final String ORDER = "order";

    private static final String ARCHIVED = "archived";

    private static final String NEW_DURATION = "newDuration";

    private static final String TOKEN = "form_token";

    private static final String LOGO = "logo";

    private static final String TRUE = "true";

    private static final String ERROR_METHOD = "applauncher.administration.error.method";

    private static final String ERROR_CSRF = "applauncher.administration.error.csrf";

    private static final String ERROR_FORBIDDEN = "applauncher.administration.error.forbidden";

    private static final String ERROR_SAVE = "applauncher.administration.error.save";

    private static final String ERROR_REQUEST = "applauncher.administration.error.request";

    @Inject
    private Provider<XWikiContext> contextProvider;

    @Inject
    private Container container;

    @Inject
    private CatalogAdministration administration;

    @Inject
    private CatalogValidator validator;

    @Inject
    private CSRFToken csrfToken;

    @Inject
    private Logger logger;

    /**
     * @return whether the current user can administrate the catalog of the current wiki
     */
    public boolean hasAccess()
    {
        return this.administration.hasAccess();
    }

    /**
     * @return the number of days during which a new shortcut is announced as new, or the default duration if the
     *     current user cannot administrate the catalog
     */
    public int getNewDuration()
    {
        try {
            return this.administration.getNewDuration();
        } catch (AccessDeniedException e) {
            return AppLauncherModel.DEFAULT_NEW_DURATION;
        }
    }

    /**
     * Sets the duration of the announcement of new shortcuts from a request with the parameters {@code newDuration}
     * (a number of days, 0 to never announce) and the CSRF token.
     *
     * @return the result of the operation
     */
    public Map<String, Object> saveSettings()
    {
        String duration = StringUtils.trimToEmpty(getParameter(NEW_DURATION));
        Map<String, Object> values = Map.of(NEW_DURATION, duration);
        Optional<String> error = checkWriteRequest();
        if (error.isPresent()) {
            return failure(error.get(), values);
        }
        if (!StringUtils.isNumeric(duration) || duration.length() > 4) {
            return failure(ERROR_REQUEST, values);
        }
        try {
            return toMap(this.administration.saveSettings(Integer.parseInt(duration)), values);
        } catch (AccessDeniedException e) {
            return failure(ERROR_FORBIDDEN, Map.of());
        } catch (XWikiException e) {
            this.logger.error("Failed to save the App Launcher settings.", e);
            return failure(ERROR_SAVE, values);
        }
    }

    /**
     * Creates or updates a shortcut from a {@code multipart/form-data} request with the fields {@code id},
     * {@code name}, {@code description}, {@code category}, {@code url}, {@code byDefault}, {@code recommended},
     * {@code label}, {@code archived}, {@code removeLogo}, the file {@code logo} and the CSRF token.
     *
     * @param creation {@code true} to create a new shortcut, {@code false} to update an existing one
     * @return the result of the operation
     */
    public Map<String, Object> saveShortcut(boolean creation)
    {
        if (!isPost()) {
            return failure(ERROR_METHOD, Map.of());
        }
        XWikiContext xcontext = this.contextProvider.get();
        // The file upload plugin is the way XWiki 18 parses multipart requests (see UploadAction).
        FileUploadPlugin upload = (FileUploadPlugin) xcontext.getWiki().getPlugin("fileupload", xcontext);
        Map<String, Object> values = Map.of();
        try {
            upload.loadFileList(xcontext);
            ShortcutInput input = new ShortcutInput(upload.getFileItemAsString(ID, xcontext),
                upload.getFileItemAsString(NAME, xcontext), upload.getFileItemAsString(DESCRIPTION, xcontext),
                upload.getFileItemAsString(CATEGORY, xcontext), upload.getFileItemAsString(URL, xcontext),
                TRUE.equals(upload.getFileItemAsString(BY_DEFAULT, xcontext)),
                TRUE.equals(upload.getFileItemAsString(ARCHIVED, xcontext)),
                TRUE.equals(upload.getFileItemAsString(RECOMMENDED, xcontext)),
                upload.getFileItemAsString(LABEL, xcontext));
            values = toMap(input);
            if (!this.csrfToken.isTokenValid(upload.getFileItemAsString(TOKEN, xcontext))) {
                return failure(ERROR_CSRF, values);
            }
            return toMap(this.administration.saveShortcut(input, creation, readLogo(upload, xcontext),
                TRUE.equals(upload.getFileItemAsString("removeLogo", xcontext))), values);
        } catch (AccessDeniedException e) {
            return failure(ERROR_FORBIDDEN, Map.of());
        } catch (XWikiException | AttachmentValidationException | IOException e) {
            this.logger.error("Failed to save the App Launcher shortcut.", e);
            return failure(ERROR_SAVE, values);
        }
    }

    /**
     * Creates or updates a category from a request with the parameters {@code id}, {@code label}, {@code order},
     * {@code archived} and the CSRF token.
     *
     * @param creation {@code true} to create a new category, {@code false} to update an existing one
     * @return the result of the operation
     */
    public Map<String, Object> saveCategory(boolean creation)
    {
        CategoryInput input = new CategoryInput(getParameter(ID), getParameter(LABEL),
            NumberUtils.toInt(StringUtils.trim(getParameter(ORDER))), TRUE.equals(getParameter(ARCHIVED)));
        Map<String, Object> values = new LinkedHashMap<>();
        values.put(ID, input.id());
        values.put(LABEL, input.label());
        values.put(ORDER, input.order());
        values.put(ARCHIVED, input.archived());
        Optional<String> error = checkWriteRequest();
        if (error.isPresent()) {
            return failure(error.get(), values);
        }
        try {
            return toMap(this.administration.saveCategory(input, creation), values);
        } catch (AccessDeniedException e) {
            return failure(ERROR_FORBIDDEN, Map.of());
        } catch (XWikiException e) {
            this.logger.error("Failed to save the App Launcher category [{}].", input.id(), e);
            return failure(ERROR_SAVE, values);
        }
    }

    /**
     * Creates or updates a label from a request with the parameters {@code id}, {@code text}, {@code archived} and
     * the CSRF token.
     *
     * @param creation {@code true} to create a new label, {@code false} to update an existing one
     * @return the result of the operation
     */
    public Map<String, Object> saveLabel(boolean creation)
    {
        LabelInput input = new LabelInput(getParameter(ID), getParameter(TEXT), TRUE.equals(getParameter(ARCHIVED)));
        Map<String, Object> values = new LinkedHashMap<>();
        values.put(ID, input.id());
        values.put(TEXT, input.text());
        values.put(ARCHIVED, input.archived());
        Optional<String> error = checkWriteRequest();
        if (error.isPresent()) {
            return failure(error.get(), values);
        }
        try {
            return toMap(this.administration.saveLabel(input, creation), values);
        } catch (AccessDeniedException e) {
            return failure(ERROR_FORBIDDEN, Map.of());
        } catch (XWikiException e) {
            this.logger.error("Failed to save the App Launcher label [{}].", input.id(), e);
            return failure(ERROR_SAVE, values);
        }
    }

    /**
     * Handles the actions of the administration tables, from the request parameters {@code action}, {@code type}
     * ({@code shortcut}, {@code category} or {@code label}) and {@code id}:
     * <ul>
     * <li>{@code proposeId}: proposes an identifier from the {@code name} parameter;</li>
     * <li>{@code archive}, {@code restore}, {@code delete}: modify the entry ({@code POST} with CSRF token).</li>
     * </ul>
     *
     * @return the result of the action
     */
    public Map<String, Object> handleAction()
    {
        String action = StringUtils.defaultString(getParameter("action"));
        Optional<CatalogEntryType> type = CatalogEntryType.fromName(getParameter("type"));
        Map<String, Object> result;
        try {
            if (type.isEmpty()) {
                result = failure(ERROR_REQUEST, Map.of());
            } else if ("proposeId".equals(action)) {
                result = toMap(AdministrationResult.SUCCESS, Map.of());
                result.put(ID, this.administration.proposeId(type.get(), getParameter(NAME)));
            } else {
                Optional<String> error = checkWriteRequest();
                result = error.isPresent() ? failure(error.get(), Map.of()) : modify(action, type.get());
            }
        } catch (AccessDeniedException e) {
            result = failure(ERROR_FORBIDDEN, Map.of());
        } catch (XWikiException e) {
            this.logger.error("Failed to perform the App Launcher action [{}].", action, e);
            result = failure(ERROR_SAVE, Map.of());
        }
        return result;
    }

    private Map<String, Object> modify(String action, CatalogEntryType type)
        throws AccessDeniedException, XWikiException
    {
        String id = getParameter(ID);
        return switch (action) {
            case "archive" -> toMap(this.administration.setArchived(type, id, true), Map.of());
            case "restore" -> toMap(this.administration.setArchived(type, id, false), Map.of());
            case "delete" -> toMap(this.administration.delete(type, id), Map.of());
            default -> failure(ERROR_REQUEST, Map.of());
        };
    }

    /**
     * @return the translation key of the error if the request is not a {@code POST} with a valid CSRF token
     */
    private Optional<String> checkWriteRequest()
    {
        if (!isPost()) {
            return Optional.of(ERROR_METHOD);
        }
        if (!this.csrfToken.isTokenValid(getParameter(TOKEN))) {
            return Optional.of(ERROR_CSRF);
        }
        return Optional.empty();
    }

    private boolean isPost()
    {
        Request request = this.container.getRequest();
        return request instanceof ServletRequest servletRequest
            && "POST".equalsIgnoreCase(servletRequest.getRequest().getMethod());
    }

    private String getParameter(String name)
    {
        Request request = this.container.getRequest();
        Object value = request != null ? request.getParameter(name) : null;
        return value != null ? String.valueOf(value) : null;
    }

    private Optional<LogoInput> readLogo(FileUploadPlugin upload, XWikiContext xcontext) throws IOException
    {
        String fileName = upload.getFileName(LOGO, xcontext);
        if (StringUtils.isBlank(fileName)) {
            return Optional.empty();
        }
        // Read one byte more than allowed so that a too large logo is reported by the validation.
        try (InputStream content = upload.getFileItemInputStream(LOGO, xcontext)) {
            return Optional.of(new LogoInput(fileName, content.readNBytes(CatalogValidator.MAX_LOGO_SIZE + 1)));
        }
    }

    private Map<String, Object> toMap(ShortcutInput input)
    {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put(ID, input.id());
        values.put(NAME, input.name());
        values.put(DESCRIPTION, input.description());
        values.put(CATEGORY, input.categoryId());
        values.put(URL, input.url());
        values.put(BY_DEFAULT, input.byDefault());
        values.put(RECOMMENDED, input.recommended());
        values.put(LABEL, input.labelId());
        values.put(ARCHIVED, input.archived());
        return values;
    }

    private Map<String, Object> toMap(AdministrationResult result, Map<String, Object> values)
    {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("success", result.isSuccess());
        map.put("errors", result.errors().stream().map(this.validator::getMessage).toList());
        map.put("values", values);
        return map;
    }

    private Map<String, Object> failure(String translationKey, Map<String, Object> values)
    {
        return toMap(new AdministrationResult(List.of(CatalogError.of(translationKey))), values);
    }
}
