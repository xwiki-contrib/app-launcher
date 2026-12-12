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
/*
 * Shortcut picker: the catalog as an accordion of categories, with a filter ignoring accents and case, checkboxes,
 * and the ordered selection, which can be reordered by drag and drop or with the move up / move down buttons.
 *
 * The 'xwiki-app-launcher-picker' module only builds the interface and reports the selection through a callback: it is
 * shared by the WYSIWYG macro editor (bound below to the hidden field of the 'apps' parameter) and by the windows
 * of the view mode. Data is always inserted as text (textContent, setAttribute), never as markup.
 */
define('xwiki-app-launcher-picker', [], function() {
  'use strict';

  const ID_PATTERN = /^[a-z0-9-]{1,50}$/;
  // Must match CardsShortcutLayout.INITIAL_COLOR_COUNT and app-launcher.css.
  const INITIAL_COLOR_COUNT = 8;
  let pickerCount = 0;

  /**
   * @param value the identifiers, as an array or a comma separated string
   * @return the valid identifiers, without duplicates, in order
   */
  function parseIds(value) {
    const ids = Array.isArray(value) ? value : String(value || '').split(',');
    return [...new Set(ids.map(id => String(id).trim()).filter(id => ID_PATTERN.test(id)))];
  }

  function normalize(text) {
    return String(text || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
  }

  function format(template, ...parameters) {
    return String(template || '').replace(/\{(\d+)\}/g,
      (match, index) => parameters[index] === undefined ? match : String(parameters[index]));
  }

  // Same as Java's String#hashCode(), so that an initial has the same color as in the App Launcher blocks.
  function hashCode(text) {
    let hash = 0;
    for (let i = 0; i < text.length; i++) {
      hash = (Math.imul(31, hash) + text.charCodeAt(i)) | 0;
    }
    return hash;
  }

  function createElement(tagName, attributes, text) {
    const element = document.createElement(tagName);
    Object.entries(attributes || {}).forEach(([name, value]) => element.setAttribute(name, value));
    if (text !== undefined) {
      element.textContent = text;
    }
    return element;
  }

  function createIcon(shortcut) {
    if (shortcut && shortcut.iconUrl) {
      return createElement('img', {'class': 'app-launcher-picker-icon', src: shortcut.iconUrl, alt: ''});
    }
    const name = shortcut ? (shortcut.name.trim() || shortcut.id) : '?';
    const colorIndex = shortcut ? ((hashCode(shortcut.id) % INITIAL_COLOR_COUNT) + INITIAL_COLOR_COUNT)
      % INITIAL_COLOR_COUNT : INITIAL_COLOR_COUNT - 1;
    return createElement('span', {
      'class': 'app-launcher-picker-icon app-launcher-initial app-launcher-initial-' + colorIndex,
      'aria-hidden': 'true'
    }, String.fromCodePoint(name.codePointAt(0)).toUpperCase());
  }

  function fetchJSON(url) {
    return fetch(url, {headers: {'Accept': 'application/json'}, credentials: 'same-origin'}).then(response => {
      if (!response.ok) {
        throw new Error('Unexpected response status: ' + response.status);
      }
      return response.json();
    });
  }

  class Picker {
    /**
     * @param container the element in which the picker is built
     * @param options {restURL: base URL of the App Launcher REST resources of the wiki, l10n: translated labels,
     *   selection: initial identifiers, onChange: called with the new identifiers after each change,
     *   lockDefaults: whether the default shortcuts of the catalog cannot be removed from the selection}
     */
    constructor(container, options) {
      this.container = container;
      this.restURL = options.restURL;
      this.l10n = options.l10n || {};
      this.selection = parseIds(options.selection);
      this.onChange = options.onChange || function() {};
      this.lockDefaults = options.lockDefaults === true;
      this.catalog = null;
      this.idPrefix = 'app-launcher-picker-' + (++pickerCount);
      this.build();
      this.load();
    }

    translate(key, ...parameters) {
      return format(this.l10n[key] === undefined ? key : this.l10n[key], ...parameters);
    }

    build() {
      this.status = createElement('p', {'class': 'app-launcher-picker-status', role: 'status', 'aria-live': 'polite'});

      const selectionHeadingId = this.idPrefix + '-selection';
      const selectionHeading = createElement('p', {'class': 'app-launcher-picker-heading', id: selectionHeadingId},
        this.translate('selection'));
      this.lockedHint = createElement('p', {'class': 'app-launcher-picker-hint', hidden: 'hidden'},
        this.translate('lockedHint'));
      this.selectionList = createElement('ol', {
        'class': 'app-launcher-picker-selection',
        'aria-labelledby': selectionHeadingId
      });
      this.bindDragAndDrop();

      const filterId = this.idPrefix + '-filter';
      const filterLabel = createElement('label', {'class': 'app-launcher-picker-heading', 'for': filterId},
        this.translate('filter'));
      // No name: only the hidden field of the macro parameter must be submitted with the macro editor form.
      this.filter = createElement('input', {
        type: 'search',
        id: filterId,
        'class': 'app-launcher-picker-filter',
        placeholder: this.translate('filter.placeholder'),
        autocomplete: 'off'
      });
      this.filter.addEventListener('input', () => this.applyFilter());

      // Explicit type: a button submits the macro editor form by default.
      this.toggleAll = createElement('button', {type: 'button',
        'class': 'btn btn-default btn-xs app-launcher-picker-toggle-all'}, this.translate('expandAll'));
      this.toggleAll.addEventListener('click', () => {
        const open = this.getVisibleGroups().some(group => !group.open);
        this.getVisibleGroups().forEach(group => {
          group.open = open;
        });
        this.updateToggleAll();
      });
      this.filter.addEventListener('keydown', event => {
        // Don't submit the macro editor when pressing Enter in the filter.
        if (event.key === 'Enter') {
          event.preventDefault();
        }
      });

      this.catalogContainer = createElement('div', {
        'class': 'app-launcher-picker-catalog',
        role: 'group',
        'aria-label': this.translate('catalog')
      });
      this.noMatch = createElement('p', {'class': 'app-launcher-picker-empty', hidden: 'hidden'},
        this.translate('filter.noMatch'));

      this.container.replaceChildren(this.status, selectionHeading, this.lockedHint, this.selectionList, filterLabel, this.filter,
        this.toggleAll, this.catalogContainer, this.noMatch);
    }

    load() {
      this.status.textContent = this.translate('loading');
      Promise.all([fetchJSON(this.restURL + '/categories'), fetchJSON(this.restURL + '/shortcuts')])
        .then(([categories, shortcuts]) => {
          this.categories = categories;
          this.catalog = new Map(shortcuts.map(shortcut => [shortcut.id, shortcut]));
          this.status.textContent = shortcuts.length ? '' : this.translate('emptyCatalog');
          this.renderCatalog();
          this.renderSelection();
        }).catch(() => {
          this.catalogFailed = true;
          this.status.textContent = this.translate('loadError');
          this.renderSelection();
        });
    }

    /**
     * @return the selected identifiers, in order
     */
    getSelection() {
      return this.selection.slice();
    }

    /**
     * Replaces the selection, without calling the change callback.
     *
     * @param ids the identifiers, as an array or a comma separated string
     */
    setSelection(ids) {
      this.selection = parseIds(ids);
      if (this.catalog || this.catalogFailed) {
        this.renderSelection();
      }
    }

    /**
     * @return whether the shortcut cannot be removed from the selection
     */
    isLocked(id) {
      const shortcut = this.catalog && this.catalog.get(id);
      return this.lockDefaults && !!shortcut && shortcut.byDefault === true;
    }

    renderCatalog() {
      this.checkboxes = new Map();
      const categoryLabels = new Map(this.categories.map(category => [category.id, category.label]));
      // The recommended shortcuts that are not selected yet are grouped first. The group is computed once, so that a
      // shortcut doesn't move when it is checked.
      const recommended = [...this.catalog.values()].filter(shortcut => shortcut.recommended === true
        && !this.selection.includes(shortcut.id) && categoryLabels.has(shortcut.category));
      const recommendedIds = new Set(recommended.map(shortcut => shortcut.id));
      const groups = [];
      if (recommended.length) {
        groups.push(this.createGroup(this.translate('recommended'), recommended, categoryLabels,
          'app-launcher-picker-recommended'));
      }
      this.categories.forEach(category => {
        const shortcuts = [...this.catalog.values()].filter(shortcut => shortcut.category === category.id
          && !recommendedIds.has(shortcut.id));
        if (shortcuts.length) {
          groups.push(this.createGroup(category.label, shortcuts, categoryLabels));
        }
      });
      this.catalogContainer.replaceChildren(...groups);
      this.applyFilter();
    }

    // A category of the accordion; the recommended group is the only one open at first.
    createGroup(title, shortcuts, categoryLabels, extraClass) {
      const group = createElement('details', {
        'class': 'app-launcher-picker-category' + (extraClass ? ' ' + extraClass : '')
      });
      group.open = !!extraClass;
      const summary = createElement('summary');
      summary.append(createElement('span', {'class': 'app-launcher-picker-category-name'}, title),
        ' (' + shortcuts.length + ')', createElement('span', {'class': 'app-launcher-picker-category-count'}));
      group.append(summary);
      group.addEventListener('toggle', () => this.updateToggleAll());
      const list = createElement('ul', {'class': 'app-launcher-picker-shortcuts'});
      shortcuts.forEach(shortcut => list.append(this.createCatalogItem(shortcut,
        categoryLabels.get(shortcut.category))));
      group.append(list);
      return group;
    }

    createCatalogItem(shortcut, categoryLabel) {
      const item = createElement('li', {'class': 'app-launcher-picker-shortcut'});
      item.dataset.appLauncherSearch = normalize([shortcut.name, shortcut.description, categoryLabel].join(' '));
      const label = createElement('label');
      const checkbox = createElement('input', {type: 'checkbox'});
      checkbox.dataset.appLauncherId = shortcut.id;
      checkbox.addEventListener('change', () => this.toggle(shortcut.id, checkbox.checked));
      this.checkboxes.set(shortcut.id, checkbox);
      const text = createElement('span', {'class': 'app-launcher-picker-text'});
      const name = createElement('span', {'class': 'app-launcher-picker-name'}, shortcut.name);
      if (shortcut.recommended === true) {
        name.append(' ', createElement('span', {'class': 'app-launcher-badge'}, this.translate('recommendedBadge')));
      }
      if (shortcut.isNew === true) {
        name.append(' ', createElement('span', {'class': 'app-launcher-badge app-launcher-badge-new'}, this.translate('newBadge')));
      } else if (shortcut.label) {
        // The label chosen by the administrator; it has no effect on the selection.
        name.append(' ', createElement('span', {'class': 'app-launcher-badge app-launcher-badge-label'}, shortcut.label));
      }
      text.append(name);
      if (shortcut.description) {
        text.append(createElement('span', {'class': 'app-launcher-picker-description'}, shortcut.description));
      }
      label.append(checkbox, createIcon(shortcut), text);
      item.append(label);
      return item;
    }

    getVisibleGroups() {
      return Array.from(this.catalogContainer.querySelectorAll('.app-launcher-picker-category'))
        .filter(group => !group.hidden);
    }

    updateToggleAll() {
      const groups = this.getVisibleGroups();
      this.toggleAll.hidden = !groups.length;
      this.toggleAll.textContent = this.translate(groups.some(group => !group.open) ? 'expandAll' : 'collapseAll');
    }

    // The number of selected applications of each category, readable when it is closed.
    updateCounts() {
      this.catalogContainer.querySelectorAll('.app-launcher-picker-category').forEach(group => {
        const count = group.querySelectorAll('input[type="checkbox"]:checked').length;
        group.querySelector('.app-launcher-picker-category-count').textContent =
          count ? ' \u2013 ' + this.translate('selectedCount', count) : '';
      });
    }

    applyFilter() {
      const query = normalize(this.filter.value.trim());
      // A search opens the categories which have a result; clearing it puts them back as they were.
      this.catalogContainer.querySelectorAll('.app-launcher-picker-category').forEach(group => {
        if (query && group.dataset.appLauncherOpen === undefined) {
          group.dataset.appLauncherOpen = group.open;
        }
        if (query) {
          group.open = true;
        } else if (group.dataset.appLauncherOpen !== undefined) {
          group.open = group.dataset.appLauncherOpen === 'true';
          delete group.dataset.appLauncherOpen;
        }
      });
      let visibleCount = 0;
      this.catalogContainer.querySelectorAll('.app-launcher-picker-category').forEach(group => {
        let groupVisibleCount = 0;
        group.querySelectorAll('.app-launcher-picker-shortcut').forEach(item => {
          const visible = item.dataset.appLauncherSearch.includes(query);
          item.hidden = !visible;
          groupVisibleCount += visible ? 1 : 0;
        });
        group.hidden = groupVisibleCount === 0;
        visibleCount += groupVisibleCount;
      });
      this.noMatch.hidden = !this.catalog || visibleCount > 0 || this.catalog.size === 0;
      this.updateToggleAll();
    }

    getName(id) {
      const shortcut = this.catalog && this.catalog.get(id);
      if (shortcut) {
        return shortcut.name;
      }
      return this.catalogFailed ? id : this.translate('unavailable', id);
    }

    renderSelection() {
      if (!this.selection.length) {
        this.selectionList.replaceChildren(createElement('li', {'class': 'app-launcher-picker-empty'},
          this.translate('selection.empty')));
      } else {
        this.selectionList.replaceChildren(...this.selection.map((id, index) => this.createSelectionItem(id, index)));
      }
      (this.checkboxes || new Map()).forEach((checkbox, id) => {
        checkbox.checked = this.selection.includes(id);
        checkbox.disabled = this.isLocked(id);
      });
      this.lockedHint.hidden = !this.selection.some(id => this.isLocked(id));
      this.updateCounts();
    }

    createSelectionItem(id, index) {
      const name = this.getName(id);
      const shortcut = this.catalog && this.catalog.get(id);
      const item = createElement('li', {'class': 'app-launcher-picker-item', draggable: 'true'});
      item.dataset.appLauncherIndex = index;
      if (!shortcut) {
        item.classList.add('app-launcher-picker-unavailable');
      }
      item.append(createElement('span', {'class': 'app-launcher-picker-handle', 'aria-hidden': 'true'}, '\u2807'),
        createIcon(shortcut), createElement('span', {'class': 'app-launcher-picker-name'}, name));

      const actions = createElement('span', {'class': 'app-launcher-picker-actions'});
      actions.append(
        this.createButton('moveUp', '\u2191', name, index === 0, () => this.move(index, index - 1, 'moveUp')),
        this.createButton('moveDown', '\u2193', name, index === this.selection.length - 1,
          () => this.move(index, index + 1, 'moveDown')),
        this.createButton('remove', '\u00d7', name, this.isLocked(id), () => this.remove(index)));
      item.append(actions);
      return item;
    }

    createButton(action, symbol, name, disabled, handler) {
      // A locked shortcut explains why it cannot be removed.
      const label = action === 'remove' && disabled ? this.translate('locked', name) : this.translate(action, name);
      // Explicit type: a button submits the macro editor form by default.
      const button = createElement('button', {
        type: 'button',
        'class': 'btn btn-default btn-xs app-launcher-picker-' + action,
        'aria-label': label,
        title: label
      }, symbol);
      button.dataset.appLauncherAction = action;
      button.disabled = disabled;
      button.addEventListener('click', handler);
      return button;
    }

    move(from, to, action) {
      if (from === to || to < 0 || to >= this.selection.length) {
        return;
      }
      const [id] = this.selection.splice(from, 1);
      this.selection.splice(to, 0, id);
      this.changed();
      this.status.textContent = this.translate('moved', this.getName(id), to + 1, this.selection.length);
      if (action) {
        // Keep the keyboard focus on the moved item, on the same button if it's still enabled.
        const item = this.selectionList.children[to];
        const button = item.querySelector('[data-app-launcher-action="' + action + '"]:not(:disabled)')
          || item.querySelector('button:not(:disabled)');
        button.focus();
      }
    }

    remove(index) {
      if (this.isLocked(this.selection[index])) {
        return;
      }
      this.selection.splice(index, 1);
      this.changed();
      const next = this.selectionList.querySelector('.app-launcher-picker-item:nth-child(' + (index + 1) + ') button')
        || this.selectionList.querySelector('.app-launcher-picker-item:last-child button');
      (next || this.filter).focus();
    }

    toggle(id, checked) {
      if (this.isLocked(id)) {
        return;
      }
      this.selection = this.selection.filter(selectedId => selectedId !== id);
      if (checked) {
        this.selection.push(id);
      }
      this.changed();
    }

    changed() {
      this.renderSelection();
      this.onChange(this.getSelection());
    }

    bindDragAndDrop() {
      let dragIndex = null;
      const clearMarkers = () => this.selectionList.querySelectorAll('.app-launcher-picker-item').forEach(item => {
        item.classList.remove('app-launcher-picker-dragging', 'app-launcher-picker-drop-before',
          'app-launcher-picker-drop-after');
      });
      // Returns the target item and whether the drop happens after it.
      const getTarget = event => {
        const item = event.target.closest && event.target.closest('.app-launcher-picker-item');
        if (!item) {
          return null;
        }
        const box = item.getBoundingClientRect();
        return {item: item, after: event.clientY > box.top + box.height / 2};
      };

      this.selectionList.addEventListener('dragstart', event => {
        const item = event.target.closest && event.target.closest('.app-launcher-picker-item');
        if (!item) {
          return;
        }
        dragIndex = Number(item.dataset.appLauncherIndex);
        item.classList.add('app-launcher-picker-dragging');
        event.dataTransfer.effectAllowed = 'move';
        // Some browsers don't start the drag without data.
        event.dataTransfer.setData('text/plain', this.selection[dragIndex]);
      });
      this.selectionList.addEventListener('dragover', event => {
        const target = dragIndex === null ? null : getTarget(event);
        if (!target) {
          return;
        }
        event.preventDefault();
        event.dataTransfer.dropEffect = 'move';
        this.selectionList.querySelectorAll('.app-launcher-picker-item').forEach(item => {
          item.classList.toggle('app-launcher-picker-drop-before', item === target.item && !target.after);
          item.classList.toggle('app-launcher-picker-drop-after', item === target.item && target.after);
        });
      });
      this.selectionList.addEventListener('drop', event => {
        const target = dragIndex === null ? null : getTarget(event);
        if (!target) {
          return;
        }
        event.preventDefault();
        const targetIndex = Number(target.item.dataset.appLauncherIndex);
        let to = target.after ? targetIndex + 1 : targetIndex;
        if (dragIndex < to) {
          to--;
        }
        const from = dragIndex;
        dragIndex = null;
        clearMarkers();
        this.move(from, to);
      });
      this.selectionList.addEventListener('dragend', () => {
        dragIndex = null;
        clearMarkers();
      });
    }
  }

  return {
    parseIds: parseIds,
    normalize: normalize,
    /**
     * Builds a picker in the given element.
     *
     * @param container the element in which the picker is built (its content is replaced)
     * @param options see the Picker constructor
     * @return the picker, with getSelection() and setSelection(ids)
     */
    create: function(container, options) {
      return new Picker(container, options);
    }
  };
});

/*
 * Binding with the WYSIWYG macro editor: the editor sets the current parameter value on the hidden field (without
 * 'change' event), then triggers 'xwiki:dom:updated', and finally submits the named form fields. This script may be
 * loaded after that event: pickers are therefore initialized both on load and on the event, and an existing picker
 * reads the hidden field again on the event.
 */
require(['jquery', 'xwiki-app-launcher-picker'], function($, appLauncherPicker) {
  'use strict';

  const pickers = new WeakMap();

  // The list of applications is only offered with the selection source, and the limit with the favorites ones.
  function bindSource(field) {
    const editor = field.closest('.macro-editor');
    const source = editor && editor.querySelector('select[name="source"]');
    if (!source) {
      return;
    }
    const update = () => {
      const value = source.value.toUpperCase();
      const apps = field.closest('.macro-parameter');
      const limit = editor.querySelector('.macro-parameter[data-id="limit"]');
      if (apps) {
        apps.hidden = value !== 'SELECTION';
      }
      if (limit) {
        limit.hidden = value === 'SELECTION' || value === 'DEFAULT';
      }
    };
    if (!source.dataset.appLauncherBound) {
      source.dataset.appLauncherBound = 'true';
      $(source).on('change', update);
    }
    update();
  }

  function initField(field) {
    const input = field.querySelector('input.app-launcher-picker-value');
    if (!input) {
      return;
    }
    bindSource(field);
    if (pickers.has(field)) {
      pickers.get(field).setSelection(input.value);
      return;
    }
    let l10n = {};
    try {
      l10n = JSON.parse(field.dataset.appLauncherL10n || '{}');
    } catch (e) {
      // Untranslated labels are displayed as their keys.
    }
    pickers.set(field, appLauncherPicker.create(field.querySelector('.app-launcher-picker-ui'), {
      restURL: field.dataset.appLauncherRestUrl,
      l10n: l10n,
      selection: input.value,
      // Default shortcuts are only mandatory in the user favorites, never in a page block.
      lockDefaults: false,
      onChange: ids => {
        input.value = ids.join(',');
      }
    }));
  }

  function initFields(root) {
    const element = root && root.jquery ? root[0] : root;
    if (element && element.querySelectorAll) {
      if (element.matches && element.matches('.app-launcher-picker')) {
        initField(element);
      }
      element.querySelectorAll('.app-launcher-picker').forEach(initField);
    }
  }

  $(document).on('xwiki:dom:updated', function(event, data) {
    (data && data.elements ? Array.from(data.elements) : [document]).forEach(initFields);
  });
  $(function() {
    initFields(document);
  });
});
