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
package org.xwiki.contrib.applauncher.internal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.applauncher.AppLauncherException;
import org.xwiki.contrib.applauncher.AppLauncherException.Reason;
import org.xwiki.contrib.applauncher.ApplicationSuggester;
import org.xwiki.contrib.applauncher.ApplicationSuggestion;
import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.ShortcutCatalog;
import org.xwiki.localization.ContextualLocalizationManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.DocumentReferenceResolver;
import org.xwiki.model.reference.EntityReferenceSerializer;
import org.xwiki.observation.ObservationManager;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.user.api.XWikiGroupService;

/**
 * Forwards a suggestion to the members of {@code XWiki.XWikiAdminGroup}: a notification, and an e-mail to each member
 * who has an address. The members of a group nested in the group are not warned. Nothing is stored by the extension;
 * what XWiki keeps of the notification and of the e-mail is not under its control.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component
@Singleton
public class DefaultApplicationSuggester implements ApplicationSuggester
{
    /**
     * Suggestions a user can send per period.
     */
    static final int LIMIT = 5;

    /**
     * The period of the limit: one hour.
     */
    static final long PERIOD_MILLIS = 3_600_000L;

    /**
     * Maximum length of the comment.
     */
    static final int MAX_COMMENT_LENGTH = 500;

    private static final int PAGE_SIZE = 100;

    private static final String ADMIN_GROUP = "XWiki.XWikiAdminGroup";

    private static final String USER_CLASS = "XWiki.XWikiUsers";

    private static final String KEY_PREFIX = "applauncher.suggestion.";

    private static final String NAME = "name";

    private static final String URL = "url";

    private static final String DESCRIPTION = "description";

    private static final String CATEGORY = "category";

    private static final String COMMENT = "comment";

    private static final String FAILED = "failed";

    private static final String CONTROL_CHARACTERS = "\\p{Cntrl}";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Inject
    private Provider<XWikiContext> contextProvider;

    @Inject
    private ShortcutCatalog catalog;

    @Inject
    private ObservationManager observation;

    @Inject
    private SuggestionMailer mailer;

    @Inject
    private ContextualLocalizationManager localization;

    @Inject
    @Named("current")
    private DocumentReferenceResolver<String> resolver;

    @Inject
    private EntityReferenceSerializer<String> serializer;

    @Inject
    private Logger logger;

    private SuggestionRateLimiter limiter = new SuggestionRateLimiter(LIMIT, PERIOD_MILLIS, System::currentTimeMillis);

    /**
     * @param limiter the limiter to use, for the tests
     */
    void setLimiter(SuggestionRateLimiter limiter)
    {
        this.limiter = limiter;
    }

    @Override
    public void suggest(ApplicationSuggestion suggestion) throws AppLauncherException
    {
        XWikiContext xcontext = this.contextProvider.get();
        DocumentReference user = xcontext.getUserReference();
        if (user == null) {
            throw new AppLauncherException(Reason.FORBIDDEN, translate("guest"));
        }
        Map<String, String> fields = validate(suggestion);
        if (!this.limiter.tryAcquire(this.serializer.serialize(user))) {
            throw new AppLauncherException(Reason.INVALID, translate("tooMany", LIMIT));
        }
        Map<String, String> addresses = new LinkedHashMap<>();
        Set<String> targets = new TreeSet<>();
        for (String member : getAdministrators(xcontext)) {
            DocumentReference admin = this.resolver.resolve(member);
            targets.add(this.serializer.serialize(admin));
            addAddress(addresses, admin, xcontext);
        }
        if (targets.isEmpty()) {
            throw new AppLauncherException(Reason.ERROR, translate("noAdministrator"));
        }
        boolean notified = notifyAdministrators(targets, fields);
        boolean mailed = sendMails(addresses, fields, this.serializer.serialize(user));
        if (!notified && !mailed) {
            throw new AppLauncherException(Reason.ERROR, translate(FAILED));
        }
    }

    private Map<String, String> validate(ApplicationSuggestion suggestion) throws AppLauncherException
    {
        List<String> errors = new ArrayList<>();
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put(NAME, clean(suggestion.name()));
        fields.put(URL, StringUtils.trimToEmpty(suggestion.url()));
        fields.put(DESCRIPTION, clean(suggestion.description()));
        fields.put(COMMENT, clean(suggestion.comment()));
        String categoryId = StringUtils.trimToEmpty(suggestion.categoryId());
        int nameLength = fields.get(NAME).length();
        if (nameLength < 1 || nameLength > CatalogValidator.MAX_NAME_LENGTH) {
            errors.add(translate("name.length", CatalogValidator.MAX_NAME_LENGTH));
        }
        ShortcutUrls.check(fields.get(URL)).ifPresent(error -> errors
            .add(this.localization.getTranslationPlain(error.translationKey(), error.parameters().toArray())));
        if (fields.get(DESCRIPTION).length() > CatalogValidator.MAX_DESCRIPTION_LENGTH) {
            errors.add(translate("description.length", CatalogValidator.MAX_DESCRIPTION_LENGTH));
        }
        if (fields.get(COMMENT).length() > MAX_COMMENT_LENGTH) {
            errors.add(translate("comment.length", MAX_COMMENT_LENGTH));
        }
        String categoryLabel = "";
        if (!categoryId.isEmpty()) {
            categoryLabel = this.catalog.getCategories(false).stream()
                .filter(category -> category.id().equals(categoryId)).map(Category::label).findFirst().orElse(null);
            if (categoryLabel == null) {
                errors.add(translate("category.unknown", categoryId));
            }
        }
        if (!errors.isEmpty()) {
            throw new AppLauncherException(Reason.INVALID, errors.stream().collect(Collectors.joining(" ")));
        }
        fields.put(CATEGORY, categoryLabel);
        return fields;
    }

    /**
     * @param value a text typed by the user
     * @return the text trimmed, with the control characters other than line breaks removed
     */
    private static String clean(String value)
    {
        return StringUtils.trimToEmpty(value).replaceAll("[\\p{Cntrl}&&[^\n]]", "");
    }

    private List<String> getAdministrators(XWikiContext xcontext) throws AppLauncherException
    {
        List<String> members = new ArrayList<>();
        try {
            XWikiGroupService groups = xcontext.getWiki().getGroupService(xcontext);
            // A limit of 0 returns nothing: the members are read page by page.
            Collection<String> page;
            do {
                page = groups.getAllMembersNamesForGroup(ADMIN_GROUP, PAGE_SIZE, members.size(), xcontext);
                members.addAll(page);
            } while (page.size() == PAGE_SIZE);
        } catch (XWikiException e) {
            throw new AppLauncherException(Reason.ERROR, translate(FAILED), e);
        }
        return members;
    }

    private void addAddress(Map<String, String> addresses, DocumentReference admin, XWikiContext xcontext)
    {
        try {
            XWikiDocument profile = xcontext.getWiki().getDocument(admin, xcontext);
            String address = StringUtils.trimToEmpty(profile.getStringValue(USER_CLASS, "email"));
            if (!address.isEmpty()) {
                addresses.put(this.serializer.serialize(admin), address);
            }
        } catch (XWikiException e) {
            this.logger.warn("Failed to read the e-mail address of [{}]. Root cause: [{}]", admin,
                ExceptionUtils.getRootCauseMessage(e));
        }
    }

    private boolean notifyAdministrators(Set<String> targets, Map<String, String> fields)
    {
        try {
            // The converter of the event stream takes the application as the source and the text as the data.
            this.observation.notify(new ApplicationSuggestedEvent(targets),
                ApplicationSuggestedEventDescriptor.APPLICATION,
                MAPPER.writeValueAsString(fields));
            return true;
        } catch (JsonProcessingException | RuntimeException e) {
            this.logger.warn("Failed to notify the administrators of a suggested application. Root cause: [{}]",
                ExceptionUtils.getRootCauseMessage(e));
            return false;
        }
    }

    private boolean sendMails(Map<String, String> addresses, Map<String, String> fields, String proposer)
    {
        // The subject is a single line: the name typed by the user cannot add headers.
        String subject = translate("mail.subject", fields.get(NAME).replaceAll(CONTROL_CHARACTERS, " "));
        String body = translate("mail.body", proposer, fields.get(NAME), fields.get(URL), fields.get(DESCRIPTION),
            fields.get(CATEGORY), fields.get(COMMENT));
        return this.mailer.send(List.copyOf(addresses.values()), subject, body);
    }

    private String translate(String key, Object... parameters)
    {
        return this.localization.getTranslationPlain(KEY_PREFIX + key, parameters);
    }
}
