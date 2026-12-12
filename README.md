# App Launcher

An XWiki extension to manage a catalog of shortcuts to the web applications approved by your organization, and to
display them where users need them.

* Project Lead: [Christophe Neria](https://www.xwiki.org/xwiki/bin/view/XWiki/Christophe_cn)
* Documentation & Downloads: [Documentation & Download](https://extensions.xwiki.org/xwiki/bin/view/Extension/App%20Launcher/)
* [Issue Tracker](https://jira.xwiki.org/browse/APPLAUNCH)
* Communication: [Forum](https://forum.xwiki.org/), [Chat](https://dev.xwiki.org/xwiki/bin/view/Community/Chat)
* [Development Practices](https://dev.xwiki.org)
* Minimal XWiki version supported: XWiki 17.10.2
* License: LGPL 2.1
* Translations: English, French
* Sonar Dashboard: [![Status](https://sonarcloud.io/api/project_badges/measure?project=org.xwiki.contrib.applauncher:app-launcher&metric=alert_status)](https://sonarcloud.io/dashboard?id=org.xwiki.contrib.applauncher:app-launcher)
* Continuous Integration Status: [![Build Status](https://ci.xwiki.org/job/XWiki%20Contrib/job/app-launcher/job/master/badge/icon)](https://ci.xwiki.org/job/XWiki%20Contrib/job/app-launcher/job/master/)

* **Administrators** maintain the catalog: shortcuts (name, description, logo, URL) grouped in categories. Shortcuts
  can be marked as mandatory (always shown to every user), recommended or archived.
* **Users** star their favorite shortcuts and reorder them on the *Applications* page.
* **Contributors** insert the `app-launcher` macro in any page to display the reader's favorites, the mandatory
  shortcuts, or a selection picked visually in the WYSIWYG macro editor.

* **Everyone** browses the whole catalog on the *Applications* page, filtered by category, and **logged-in users** can
  suggest an application to the administrators.

![The Applications page](docs/images/applications.png)

## Installation

Once released, the extension will be installable from the Extension Manager (search for *App Launcher*). Until then,
build it (see below), copy the JARs of the modules into `WEB-INF/lib`, restart XWiki, then import the `app-launcher-ui`
XAR from *Administration > Content > Import*. The extension needs no programming right to be used.

## Usage

### Managing the catalog

Administrators open *Administration > Content > App Launcher* to create categories, labels and shortcuts. A
shortcut has a name, an identifier, a description, a category, a URL (`http` or `https`), an optional logo and an
optional label such as *Beta* or *Maintenance*.

![The shortcut form of the administration](docs/images/admin-shortcut-form.png)

### Displaying shortcuts with the macro

Insert the `app-launcher` macro in a page, from the macro editor or directly in the source:

```
{{app-launcher/}}
{{app-launcher source="selection" apps="ci,git,monitoring" display="bar" title="Quick links"/}}
```

| Parameter | Values | Default | Meaning |
|---|---|---|---|
| `source` | `favorites`, `personal`, `default`, `selection` | `favorites` | Mandatory shortcuts and the reader's favorites, the favorites only, the mandatory shortcuts only, or the shortcuts listed in `apps` |
| `apps` | identifiers separated by commas | | Shortcuts to display, in order (with `source="selection"`) |
| `display` | `cards`, `bar`, `icons` | `cards` | Tiles with the logo above the name, horizontal cards, or small logos only |
| `title` | text | | Title displayed above the shortcuts |
| `limit` | number | | Maximum number of favorites displayed |

![Cards](docs/images/macro-cards.png)

![Bar](docs/images/macro-bar.png)

![Icons](docs/images/macro-icons.png)

In the WYSIWYG editor, the shortcuts of a selection are picked visually from the catalog, grouped in categories that
can be opened or closed, and reordered with the mouse or the arrow buttons:

![The macro editor](docs/images/macro-editor.png)

### Suggesting an application

A logged-in user clicks *Suggest an application* on the Applications page. The administrators receive a
notification and, if they have an e-mail address, an e-mail (the wiki must have a mail server configured).

![Suggesting an application](docs/images/suggest.png)

## Compatibility

| | |
|---|---|
| XWiki | 17.10.2 (LTS) and later |
| Java | 17 and later |

## Modules

| Module | Content |
|---|---|
| `app-launcher-api` | Public model and interfaces |
| `app-launcher-default` | Default implementations (catalog, favorites, validation, cache) |
| `app-launcher-picker` | Macro parameter picker for the WYSIWYG macro editor |
| `app-launcher-macro` | `app-launcher` macro and its display layouts |
| `app-launcher-rest` | REST resources |
| `app-launcher-script` | `$services.appLauncher` script service |
| `app-launcher-ui` | XAR: XWiki classes, sheets, administration and translations |
| `app-launcher-test` | Functional tests (Docker) |

## Building

XWiki artifacts are published on the [XWiki Nexus repository](https://nexus.xwiki.org/nexus/content/groups/public/);
see [Building XWiki](https://dev.xwiki.org/xwiki/bin/view/Community/Building/) to configure Maven.
Build with JDK 17 or 21.

```bash
mvn clean install              # build and unit tests
mvn clean install -Pquality    # with quality checks (coverage, API compatibility, checkstyle)
```

## License

[GNU Lesser General Public License, version 2.1](LICENSE) or later.
