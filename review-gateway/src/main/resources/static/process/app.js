(function () {
    'use strict';

    let beforeZipFile = null;
    let afterZipFile = null;
    let currentResult = null;
    let activeTypeFilter = 'all'; // 'all' | 'added' | 'modified' | 'removed'
    let activeCategory = 'ALL';
    let searchTerm = '';
    let viewMode = 'list'; // 'list' | 'group'
    let collapsedCategories = new Set();

    const elements = {};

    function init() {
        cacheElements();
        bindEvents();
    }

    function cacheElements() {
        elements.beforeDropZone = document.getElementById('beforeDropZone');
        elements.beforeFileInput = document.getElementById('beforeFileInput');
        elements.beforeBrowseBtn = document.getElementById('beforeBrowseBtn');
        elements.beforeFileBadge = document.getElementById('beforeFileBadge');
        elements.beforeFileInfo = document.getElementById('beforeFileInfo');

        elements.afterDropZone = document.getElementById('afterDropZone');
        elements.afterFileInput = document.getElementById('afterFileInput');
        elements.afterBrowseBtn = document.getElementById('afterBrowseBtn');
        elements.afterFileBadge = document.getElementById('afterFileBadge');
        elements.afterFileInfo = document.getElementById('afterFileInfo');

        elements.compareBtn = document.getElementById('compareBtn');
        elements.loadSampleBtn = document.getElementById('loadSampleBtn');
        elements.clearAllBtn = document.getElementById('clearAllBtn');
        elements.exportJsonBtn = document.getElementById('exportJsonBtn');
        elements.exportCsvBtn = document.getElementById('exportCsvBtn');
        elements.statusText = document.getElementById('statusText');

        elements.resultsSection = document.getElementById('resultsSection');
        elements.metricAdded = document.getElementById('metricAdded');
        elements.metricModified = document.getElementById('metricModified');
        elements.metricRemoved = document.getElementById('metricRemoved');
        elements.metricWorksteps = document.getElementById('metricWorksteps');
        elements.metricDecisions = document.getElementById('metricDecisions');
        elements.metricLinks = document.getElementById('metricLinks');
        elements.metricFiles = document.getElementById('metricFiles');
        elements.metricFilesSub = document.getElementById('metricFilesSub');

        // Filters and search controls
        elements.filterPills = document.querySelectorAll('.filter-pill');
        elements.searchInput = document.getElementById('searchInput');
        elements.clearProcessSearchBtn = document.getElementById('clearProcessSearchBtn');
        elements.processCategorySelect = document.getElementById('processCategorySelect');
        elements.processCategoryChips = document.getElementById('processCategoryChips');
        elements.resetProcessFiltersBtn = document.getElementById('resetProcessFiltersBtn');
        elements.processFilterCountText = document.getElementById('processFilterCountText');
        elements.processActiveFilterTags = document.getElementById('processActiveFilterTags');
        elements.processViewModeListBtn = document.getElementById('processViewModeListBtn');
        elements.processViewModeGroupBtn = document.getElementById('processViewModeGroupBtn');
        elements.changesContainer = document.getElementById('changesContainer');
        elements.processGroupedContainer = document.getElementById('processGroupedContainer');

        elements.countAll = document.getElementById('countAll');
        elements.countAdded = document.getElementById('countAdded');
        elements.countModified = document.getElementById('countModified');
        elements.countRemoved = document.getElementById('countRemoved');
    }

    function bindEvents() {
        // Before dropzone
        elements.beforeBrowseBtn.addEventListener('click', () => elements.beforeFileInput.click());
        elements.beforeFileInput.addEventListener('change', (e) => {
            if (e.target.files && e.target.files[0]) {
                handleBeforeFile(e.target.files[0]);
            }
        });
        setupDropZone(elements.beforeDropZone, handleBeforeFile);

        // After dropzone
        elements.afterBrowseBtn.addEventListener('click', () => elements.afterFileInput.click());
        elements.afterFileInput.addEventListener('change', (e) => {
            if (e.target.files && e.target.files[0]) {
                handleAfterFile(e.target.files[0]);
            }
        });
        setupDropZone(elements.afterDropZone, handleAfterFile);

        elements.compareBtn.addEventListener('click', runComparison);
        elements.loadSampleBtn.addEventListener('click', loadSampleZips);
        elements.clearAllBtn.addEventListener('click', clearAll);
        elements.exportJsonBtn.addEventListener('click', exportJson);
        elements.exportCsvBtn.addEventListener('click', exportCsv);

        // Change type pills
        elements.filterPills.forEach(pill => {
            pill.addEventListener('click', () => {
                elements.filterPills.forEach(p => p.classList.remove('active'));
                pill.classList.add('active');
                activeTypeFilter = pill.getAttribute('data-filter');
                renderProcessFilters();
                renderChanges();
            });
        });

        // View mode toggles
        if (elements.processViewModeListBtn) {
            elements.processViewModeListBtn.addEventListener('click', () => {
                viewMode = 'list';
                elements.processViewModeListBtn.classList.add('active');
                elements.processViewModeGroupBtn.classList.remove('active');
                renderChanges();
            });
        }
        if (elements.processViewModeGroupBtn) {
            elements.processViewModeGroupBtn.addEventListener('click', () => {
                viewMode = 'group';
                elements.processViewModeGroupBtn.classList.add('active');
                elements.processViewModeListBtn.classList.remove('active');
                renderChanges();
            });
        }

        // Category dropdown
        if (elements.processCategorySelect) {
            elements.processCategorySelect.addEventListener('change', (e) => {
                activeCategory = e.target.value;
                renderProcessFilters();
                renderChanges();
            });
        }

        // Search clear button
        if (elements.clearProcessSearchBtn) {
            elements.clearProcessSearchBtn.addEventListener('click', () => {
                elements.searchInput.value = '';
                searchTerm = '';
                elements.clearProcessSearchBtn.classList.add('hidden');
                renderChanges();
            });
        }

        // Reset all filters
        if (elements.resetProcessFiltersBtn) {
            elements.resetProcessFiltersBtn.addEventListener('click', resetAllFilters);
        }

        // Search input
        elements.searchInput.addEventListener('input', (e) => {
            searchTerm = (e.target.value || '').trim().toLowerCase();
            if (elements.clearProcessSearchBtn) {
                elements.clearProcessSearchBtn.classList.toggle('hidden', !searchTerm);
            }
            renderChanges();
        });
    }

    function resetAllFilters() {
        activeTypeFilter = 'all';
        activeCategory = 'ALL';
        searchTerm = '';
        if (elements.searchInput) elements.searchInput.value = '';
        if (elements.clearProcessSearchBtn) elements.clearProcessSearchBtn.classList.add('hidden');
        if (elements.processCategorySelect) elements.processCategorySelect.value = 'ALL';
        elements.filterPills.forEach(p => {
            p.classList.toggle('active', p.getAttribute('data-filter') === 'all');
        });
        renderProcessFilters();
        renderChanges();
    }

    function setupDropZone(dropZone, onFileSelected) {
        ['dragenter', 'dragover'].forEach(eventName => {
            dropZone.addEventListener(eventName, (e) => {
                e.preventDefault();
                e.stopPropagation();
                dropZone.classList.add('dragging');
            }, false);
        });

        ['dragleave', 'drop'].forEach(eventName => {
            dropZone.addEventListener(eventName, (e) => {
                e.preventDefault();
                e.stopPropagation();
                dropZone.classList.remove('dragging');
            }, false);
        });

        dropZone.addEventListener('drop', (e) => {
            const files = e.dataTransfer.files;
            if (files && files.length > 0) {
                onFileSelected(files[0]);
            }
        }, false);
    }

    function handleBeforeFile(file) {
        if (!file.name.toLowerCase().endsWith('.zip')) {
            showStatus('Please select a valid .zip archive.', true);
            return;
        }
        beforeZipFile = file;
        elements.beforeDropZone.classList.add('has-file');
        elements.beforeFileBadge.textContent = 'Selected ✓';
        elements.beforeFileInfo.hidden = false;
        elements.beforeFileInfo.querySelector('.file-name-text').textContent = file.name;
        elements.beforeFileInfo.querySelector('.file-size-text').textContent = formatBytes(file.size);
        updateRunState();
    }

    function handleAfterFile(file) {
        if (!file.name.toLowerCase().endsWith('.zip')) {
            showStatus('Please select a valid .zip archive.', true);
            return;
        }
        afterZipFile = file;
        elements.afterDropZone.classList.add('has-file');
        elements.afterFileBadge.textContent = 'Selected ✓';
        elements.afterFileInfo.hidden = false;
        elements.afterFileInfo.querySelector('.file-name-text').textContent = file.name;
        elements.afterFileInfo.querySelector('.file-size-text').textContent = formatBytes(file.size);
        updateRunState();
    }

    function updateRunState() {
        if (beforeZipFile && afterZipFile) {
            elements.compareBtn.disabled = false;
            showStatus('Ready to compare "' + beforeZipFile.name + '" against "' + afterZipFile.name + '". Click Compare to proceed.');
        } else if (beforeZipFile) {
            elements.compareBtn.disabled = true;
            showStatus('Before ZIP selected. Now select the After (Modified) ZIP archive.');
        } else if (afterZipFile) {
            elements.compareBtn.disabled = true;
            showStatus('After ZIP selected. Now select the Before (Backup) ZIP archive.');
        } else {
            elements.compareBtn.disabled = true;
            showStatus('Select or drop both Before and After ZIP archives to run comparison.');
        }
    }

    async function loadSampleZips() {
        showStatus('Loading sample process archives (DummyProcess Before & After with added workstep)...');
        try {
            const [bRes, aRes] = await Promise.all([
                fetch('sample/before-DummyProcess.zip'),
                fetch('sample/after-DummyProcess.zip')
            ]);

            if (!bRes.ok || !aRes.ok) {
                throw new Error('Failed to load sample files from server.');
            }

            const [bBlob, aBlob] = await Promise.all([bRes.blob(), aRes.blob()]);

            handleBeforeFile(new File([bBlob], 'Before_DummyProcess.zip', { type: 'application/zip' }));
            handleAfterFile(new File([aBlob], 'After_DummyProcess_WithChecker.zip', { type: 'application/zip' }));

            runComparison();
        } catch (err) {
            showStatus('Could not load sample files: ' + err.message, true);
        }
    }

    async function runComparison() {
        if (!beforeZipFile || !afterZipFile) return;

        elements.compareBtn.disabled = true;
        showStatus('Extracting XML inventories and running XMLUnit difference engine...');

        const formData = new FormData();
        formData.append('beforeZip', beforeZipFile);
        formData.append('afterZip', afterZipFile);

        try {
            const response = await fetch('../api/v1/process/compare', {
                method: 'POST',
                body: formData
            });

            if (!response.ok) {
                const errText = await response.text();
                throw new Error(errText || `Server returned error ${response.status}`);
            }

            const result = await response.json();
            currentResult = result;
            displayResults(result);
            showStatus(`Comparison completed successfully. Found ${result.businessChanges.length} business change(s) across ${result.summary.filesModified} modified file(s).`, false, true);
        } catch (err) {
            showStatus('Comparison failed: ' + err.message, true);
        } finally {
            elements.compareBtn.disabled = false;
        }
    }

    function displayResults(res) {
        elements.resultsSection.hidden = false;
        elements.exportJsonBtn.disabled = false;
        elements.exportCsvBtn.disabled = false;

        const s = res.summary;
        elements.metricAdded.textContent = s.totalAdded;
        elements.metricModified.textContent = s.totalModified;
        elements.metricRemoved.textContent = s.totalRemoved;
        elements.metricWorksteps.textContent = s.totalWorksteps;
        elements.metricDecisions.textContent = s.totalDecisions;
        elements.metricLinks.textContent = s.totalLinks;
        elements.metricFiles.textContent = `${s.filesModified} / ${s.filesCompared}`;
        elements.metricFilesSub.textContent = `${s.filesUnchanged} unchanged, ${s.filesAdded} added`;

        renderProcessFilters();
        renderChanges();

        elements.resultsSection.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }

    function renderProcessFilters() {
        if (!currentResult || !currentResult.businessChanges) return;
        const changes = currentResult.businessChanges;

        let added = 0, mod = 0, rem = 0;
        const catMap = new Map();

        changes.forEach(c => {
            if (c.changeType === 'ADDED') added++;
            else if (c.changeType === 'MODIFIED') mod++;
            else if (c.changeType === 'REMOVED') rem++;

            const cat = c.category || 'OTHER';
            if (!catMap.has(cat)) {
                catMap.set(cat, 0);
            }
            catMap.set(cat, catMap.get(cat) + 1);
        });

        elements.countAll.textContent = changes.length;
        elements.countAdded.textContent = added;
        elements.countModified.textContent = mod;
        elements.countRemoved.textContent = rem;

        // Populate Category Dropdown
        if (elements.processCategorySelect) {
            elements.processCategorySelect.replaceChildren();
            const allOpt = document.createElement('option');
            allOpt.value = 'ALL';
            allOpt.textContent = `All Object Categories (${changes.length})`;
            elements.processCategorySelect.append(allOpt);

            const sortedCats = Array.from(catMap.entries()).sort((a, b) => b[1] - a[1]);
            sortedCats.forEach(([cat, count]) => {
                const opt = document.createElement('option');
                opt.value = cat;
                opt.textContent = `${getCategoryIcon(cat)} ${formatCategoryName(cat)} (${count})`;
                elements.processCategorySelect.append(opt);
            });
            elements.processCategorySelect.value = activeCategory;
        }

        // Populate Category Chips
        if (elements.processCategoryChips) {
            elements.processCategoryChips.replaceChildren();
            const allChip = document.createElement('button');
            allChip.type = 'button';
            allChip.className = `filter-chip${activeCategory === 'ALL' ? ' active' : ''}`;
            allChip.textContent = `All (${changes.length})`;
            allChip.addEventListener('click', () => {
                activeCategory = 'ALL';
                renderProcessFilters();
                renderChanges();
            });
            elements.processCategoryChips.append(allChip);

            const sortedCats = Array.from(catMap.entries()).sort((a, b) => b[1] - a[1]);
            sortedCats.forEach(([cat, count]) => {
                const chip = document.createElement('button');
                chip.type = 'button';
                chip.className = `filter-chip${activeCategory === cat ? ' active' : ''}`;
                chip.textContent = `${getCategoryIcon(cat)} ${formatCategoryName(cat)} (${count})`;
                chip.addEventListener('click', () => {
                    activeCategory = cat;
                    renderProcessFilters();
                    renderChanges();
                });
                elements.processCategoryChips.append(chip);
            });
        }
    }

    function renderChanges() {
        if (!currentResult || !currentResult.businessChanges) return;

        const filtered = currentResult.businessChanges.filter(c => {
            // Type filter
            if (activeTypeFilter === 'added' && c.changeType !== 'ADDED') return false;
            if (activeTypeFilter === 'modified' && c.changeType !== 'MODIFIED') return false;
            if (activeTypeFilter === 'removed' && c.changeType !== 'REMOVED') return false;

            // Category filter
            if (activeCategory !== 'ALL' && c.category !== activeCategory) return false;

            // Search text filter
            if (searchTerm) {
                const inName = (c.objectName || '').toLowerCase().includes(searchTerm);
                const inId = (c.objectId || '').toLowerCase().includes(searchTerm);
                const inDesc = (c.description || '').toLowerCase().includes(searchTerm);
                const inType = (c.objectType || '').toLowerCase().includes(searchTerm);
                const inCat = (c.category || '').toLowerCase().includes(searchTerm);
                const inXml = (c.xmlFile || '').toLowerCase().includes(searchTerm);
                const inProps = c.propertyChanges && c.propertyChanges.some(p =>
                    (p.propertyName || '').toLowerCase().includes(searchTerm) ||
                    (p.beforeValue || '').toLowerCase().includes(searchTerm) ||
                    (p.afterValue || '').toLowerCase().includes(searchTerm)
                );
                if (!inName && !inId && !inDesc && !inType && !inCat && !inXml && !inProps) return false;
            }

            return true;
        });

        // Filter status text and active tags
        if (elements.processFilterCountText) {
            elements.processFilterCountText.textContent = `Showing ${filtered.length} of ${currentResult.businessChanges.length} changes`;
        }

        const isFiltered = activeTypeFilter !== 'all' || activeCategory !== 'ALL' || searchTerm;
        if (elements.resetProcessFiltersBtn) {
            elements.resetProcessFiltersBtn.classList.toggle('hidden', !isFiltered);
        }

        if (elements.processActiveFilterTags) {
            elements.processActiveFilterTags.replaceChildren();
            if (activeTypeFilter !== 'all') {
                createTag(`Type: ${titleCase(activeTypeFilter)}`, () => {
                    activeTypeFilter = 'all';
                    elements.filterPills.forEach(p => p.classList.toggle('active', p.getAttribute('data-filter') === 'all'));
                    renderChanges();
                });
            }
            if (activeCategory !== 'ALL') {
                createTag(`Category: ${formatCategoryName(activeCategory)}`, () => {
                    activeCategory = 'ALL';
                    renderProcessFilters();
                    renderChanges();
                });
            }
            if (searchTerm) {
                createTag(`Search: "${searchTerm}"`, () => {
                    searchTerm = '';
                    if (elements.searchInput) elements.searchInput.value = '';
                    if (elements.clearProcessSearchBtn) elements.clearProcessSearchBtn.classList.add('hidden');
                    renderChanges();
                });
            }
        }

        if (viewMode === 'group') {
            renderGroupedChanges(filtered);
        } else {
            renderFlatChanges(filtered);
        }
    }

    function createTag(label, onRemove) {
        const tag = document.createElement('span');
        tag.className = 'active-filter-tag';
        tag.innerHTML = `<span>${escapeHtml(label)}</span><span class="tag-remove" role="button" aria-label="Remove filter">×</span>`;
        tag.querySelector('.tag-remove').addEventListener('click', onRemove);
        elements.processActiveFilterTags.append(tag);
    }

    function renderFlatChanges(filtered) {
        if (elements.processGroupedContainer) elements.processGroupedContainer.classList.add('hidden');
        elements.changesContainer.classList.remove('hidden');
        elements.changesContainer.innerHTML = '';

        if (filtered.length === 0) {
            elements.changesContainer.innerHTML = `
                <div class="empty-results">
                    <h3>No matching changes found</h3>
                    <p>Try adjusting your search query or category filter chip selection.</p>
                </div>
            `;
            return;
        }

        filtered.forEach(c => {
            const card = createChangeCard(c);
            elements.changesContainer.appendChild(card);
        });
    }

    function renderGroupedChanges(filtered) {
        elements.changesContainer.classList.add('hidden');
        if (!elements.processGroupedContainer) return;
        elements.processGroupedContainer.classList.remove('hidden');
        elements.processGroupedContainer.innerHTML = '';

        if (filtered.length === 0) {
            elements.processGroupedContainer.innerHTML = `
                <div class="empty-results">
                    <h3>No matching changes found</h3>
                    <p>Try adjusting your search query or category filter selection.</p>
                </div>
            `;
            return;
        }

        // Group changes by category
        const groups = new Map();
        filtered.forEach(c => {
            const cat = c.category || 'OTHER';
            if (!groups.has(cat)) {
                groups.set(cat, []);
            }
            groups.get(cat).push(c);
        });

        groups.forEach((items, cat) => {
            const isCollapsed = collapsedCategories.has(cat);
            const card = document.createElement('article');
            card.className = `cat-group-card ${isCollapsed ? '' : 'open'}`;

            const icon = getCategoryIcon(cat);
            const catTitle = formatCategoryName(cat);

            card.innerHTML = `
                <div class="cat-group-header" role="button" tabindex="0" aria-expanded="${!isCollapsed}">
                    <div class="cat-group-title-group">
                        <span class="cat-group-icon">${icon}</span>
                        <span class="cat-group-title">${catTitle}</span>
                        <span class="cat-group-count">${items.length} change${items.length === 1 ? '' : 's'}</span>
                    </div>
                    <span class="cat-group-chevron">${isCollapsed ? '▼' : '▲'}</span>
                </div>
                <div class="cat-group-body"></div>
            `;

            const body = card.querySelector('.cat-group-body');
            items.forEach(c => {
                const itemCard = createChangeCard(c);
                body.appendChild(itemCard);
            });

            const header = card.querySelector('.cat-group-header');
            header.addEventListener('click', () => {
                if (card.classList.contains('open')) {
                    card.classList.remove('open');
                    collapsedCategories.add(cat);
                    card.querySelector('.cat-group-chevron').textContent = '▼';
                    header.setAttribute('aria-expanded', 'false');
                } else {
                    card.classList.add('open');
                    collapsedCategories.delete(cat);
                    card.querySelector('.cat-group-chevron').textContent = '▲';
                    header.setAttribute('aria-expanded', 'true');
                }
            });

            elements.processGroupedContainer.appendChild(card);
        });
    }

    function createChangeCard(c) {
        const card = document.createElement('article');
        const typeClass = c.changeType === 'ADDED' ? 'type-added' : (c.changeType === 'REMOVED' ? 'type-removed' : 'type-modified');
        card.className = `change-card ${typeClass}`;

        const icon = getCategoryIcon(c.category);

        // Header
        const header = document.createElement('div');
        header.className = 'card-header';
        header.innerHTML = `
            <div class="card-title-group">
                <span class="category-icon clickable-badge" title="Filter by category ${formatCategoryName(c.category)}">${icon}</span>
                <span class="object-name">${escapeHtml(c.objectName)}</span>
                <span class="object-type-badge clickable-badge" title="Filter by category ${formatCategoryName(c.category)}">${escapeHtml(c.objectType)}</span>
                ${c.objectId ? `<span class="object-id-badge">ID: ${escapeHtml(c.objectId)}</span>` : ''}
            </div>
            <span class="badge badge-${c.changeType.toLowerCase()} clickable-badge" title="Filter by ${c.changeType} change type">${c.changeType}</span>
        `;

        // Click-to-filter on badges
        header.querySelector('.object-type-badge').addEventListener('click', () => {
            activeCategory = c.category;
            renderProcessFilters();
            renderChanges();
        });
        header.querySelector('.category-icon').addEventListener('click', () => {
            activeCategory = c.category;
            renderProcessFilters();
            renderChanges();
        });
        header.querySelector('.badge').addEventListener('click', () => {
            activeTypeFilter = c.changeType.toLowerCase();
            elements.filterPills.forEach(p => p.classList.toggle('active', p.getAttribute('data-filter') === activeTypeFilter));
            renderProcessFilters();
            renderChanges();
        });

        card.appendChild(header);

        // Body
        const body = document.createElement('div');
        body.className = 'card-body';

        const desc = document.createElement('p');
        desc.className = 'change-description';
        desc.textContent = c.description;
        body.appendChild(desc);

        // Property Comparison Table
        if (c.propertyChanges && c.propertyChanges.length > 0) {
            const table = document.createElement('table');
            table.className = 'prop-table';
            table.innerHTML = `
                <thead>
                    <tr>
                        <th>Property</th>
                        <th>Before (Baseline)</th>
                        <th></th>
                        <th>After (Modified)</th>
                    </tr>
                </thead>
                <tbody>
                    ${c.propertyChanges.map(p => `
                        <tr>
                            <td class="prop-name">${escapeHtml(p.propertyName)}</td>
                            <td class="prop-val-before">${p.beforeValue != null ? escapeHtml(p.beforeValue) : '<span style="color:var(--muted); font-style:italic;">None</span>'}</td>
                            <td class="prop-arrow">→</td>
                            <td class="prop-val-after">${p.afterValue != null ? escapeHtml(p.afterValue) : '<span style="color:var(--muted); font-style:italic;">None</span>'}</td>
                        </tr>
                    `).join('')}
                </tbody>
            `;
            body.appendChild(table);
        }

        // Technical XML Details Accordion
        if (c.technicalDifferences && c.technicalDifferences.length > 0) {
            const techContainer = document.createElement('div');
            techContainer.className = 'tech-details-container';

            const toggleBtn = document.createElement('button');
            toggleBtn.className = 'tech-toggle-btn';
            toggleBtn.type = 'button';
            toggleBtn.innerHTML = `<span>▶ Technical XML Details (${c.xmlFile || 'XML'})</span>`;

            const techContent = document.createElement('div');
            techContent.className = 'tech-content';

            techContent.innerHTML = `
                <div class="tech-meta-row">
                    <span><strong>File:</strong> <code>${escapeHtml(c.xmlFile)}</code></span>
                    <span><strong>XPath:</strong> <span class="tech-xpath">${escapeHtml(c.xpath || '/')}</span></span>
                </div>
                ${c.technicalDifferences.map(d => `
                    ${d.afterXmlSnippet ? `
                        <div style="margin-top:8px;">
                            <div style="font-size:0.75rem; font-weight:700; color:var(--success); margin-bottom:4px;">XML Content:</div>
                            <pre class="xml-code-block"><code>${escapeHtml(d.afterXmlSnippet)}</code></pre>
                        </div>
                    ` : (d.beforeXmlSnippet ? `
                        <div style="margin-top:8px;">
                            <div style="font-size:0.75rem; font-weight:700; color:var(--critical); margin-bottom:4px;">Previous XML Content:</div>
                            <pre class="xml-code-block"><code>${escapeHtml(d.beforeXmlSnippet)}</code></pre>
                        </div>
                    ` : `
                        <div style="font-size:0.8rem; color:var(--muted);">Diff Type: <code>${escapeHtml(d.comparisonType)}</code> (${escapeHtml(d.beforeValue || 'None')} → ${escapeHtml(d.afterValue || 'None')})</div>
                    `)}
                `).join('')}
            `;

            toggleBtn.addEventListener('click', () => {
                const isOpen = techContent.classList.toggle('open');
                toggleBtn.innerHTML = `<span>${isOpen ? '▼' : '▶'} Technical XML Details (${c.xmlFile || 'XML'})</span>`;
            });

            techContainer.appendChild(toggleBtn);
            techContainer.appendChild(techContent);
            body.appendChild(techContainer);
        }

        card.appendChild(body);
        return card;
    }

    function getCategoryIcon(cat) {
        if (cat === 'WORKSTEP') return '👤';
        if (cat === 'DECISION') return '🔀';
        if (cat === 'ROUTING_LINK') return '🔗';
        if (cat === 'FORM' || cat === 'FORM_FIELD') return '📋';
        if (cat === 'EXT_TABLE' || cat === 'EXT_TABLE_COLUMN') return '🗄️';
        if (cat === 'COMPLEX_VARIABLE' || cat === 'QUEUE_VARIABLE') return '🏷️';
        if (cat === 'DOCUMENT') return '📄';
        if (cat === 'RIGHTS') return '🛡️';
        if (cat === 'FORM_FIELD_MAPPING') return '🔄';
        return '⚙️';
    }

    function formatCategoryName(cat) {
        if (!cat) return 'Other';
        return cat.split('_').map(w => titleCase(w)).join(' ');
    }

    function titleCase(val) {
        if (!val) return '';
        return String(val).charAt(0).toUpperCase() + String(val).slice(1).toLowerCase();
    }

    function exportJson() {
        if (!currentResult) return;
        const jsonStr = JSON.stringify(currentResult, null, 2);
        downloadBlob(jsonStr, 'process-comparison-review.json', 'application/json');
    }

    function exportCsv() {
        if (!currentResult || !currentResult.businessChanges) return;
        const rows = [
            ['Change ID', 'Category', 'Change Type', 'Object Name', 'Object ID', 'Object Type', 'Description', 'XML File', 'XPath', 'Properties Changed']
        ];

        currentResult.businessChanges.forEach(c => {
            const propSummary = (c.propertyChanges || []).map(p => `${p.propertyName}: ${p.beforeValue || 'None'} -> ${p.afterValue || 'None'}`).join('; ');
            rows.push([
                c.id,
                c.category,
                c.changeType,
                c.objectName,
                c.objectId,
                c.objectType,
                c.description,
                c.xmlFile,
                c.xpath,
                propSummary
            ]);
        });

        const csvContent = rows.map(r => r.map(cell => `"${String(cell || '').replace(/"/g, '""')}"`).join(',')).join('\n');
        downloadBlob(csvContent, 'process-comparison-summary.csv', 'text/csv;charset=utf-8;');
    }

    function downloadBlob(content, filename, contentType) {
        const blob = new Blob([content], { type: contentType });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = filename;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
    }

    function clearAll() {
        beforeZipFile = null;
        afterZipFile = null;
        currentResult = null;
        elements.beforeFileInput.value = '';
        elements.afterFileInput.value = '';
        elements.beforeDropZone.classList.remove('has-file');
        elements.afterDropZone.classList.remove('has-file');
        elements.beforeFileBadge.textContent = 'No file selected';
        elements.afterFileBadge.textContent = 'No file selected';
        elements.beforeFileInfo.hidden = true;
        elements.afterFileInfo.hidden = true;
        elements.resultsSection.hidden = true;
        elements.exportJsonBtn.disabled = true;
        elements.exportCsvBtn.disabled = true;
        updateRunState();
    }

    function showStatus(msg, isError = false, isSuccess = false) {
        elements.statusText.textContent = msg;
        elements.statusText.className = 'status-text' + (isError ? ' error' : (isSuccess ? ' success' : ''));
    }

    function formatBytes(bytes) {
        if (bytes === 0) return '0 B';
        const k = 1024;
        const sizes = ['B', 'KB', 'MB', 'GB'];
        const i = Math.floor(Math.log(bytes) / Math.log(k));
        return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i];
    }

    function escapeHtml(str) {
        if (!str) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#039;');
    }

    document.addEventListener('DOMContentLoaded', init);
})();
