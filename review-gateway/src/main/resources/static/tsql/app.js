const elements = {
    sql: document.querySelector('#sqlInput'),
    fileName: document.querySelector('#fileName'),
    fileInput: document.querySelector('#fileInput'),
    dropZone: document.querySelector('#dropZone'),
    analyze: document.querySelector('#analyzeButton'),
    sample: document.querySelector('#sampleButton'),
    clear: document.querySelector('#clearButton'),
    status: document.querySelector('#statusText'),
    results: document.querySelector('#results'),
    issuesList: document.querySelector('#issuesList'),
    groupedIssuesList: document.querySelector('#groupedIssuesList'),
    template: document.querySelector('#issueTemplate'),
    dialog: document.querySelector('#rulesDialog'),
    rulesList: document.querySelector('#rulesList'),
    issuesSearchInput: document.querySelector('#issuesSearchInput'),
    clearSearchBtn: document.querySelector('#clearSearchBtn'),
    ruleSelectFilter: document.querySelector('#ruleSelectFilter'),
    findingsSeverityFilters: document.querySelector('#findingsSeverityFilters'),
    findingsTypeFilters: document.querySelector('#findingsTypeFilters'),
    resetFiltersBtn: document.querySelector('#resetFiltersBtn'),
    filterCountText: document.querySelector('#filterCountText'),
    activeFilterTags: document.querySelector('#activeFilterTags'),
    viewModeListBtn: document.querySelector('#viewModeListBtn'),
    viewModeGroupBtn: document.querySelector('#viewModeGroupBtn')
};

let lastResult = null;
let activeSeverity = 'ALL';
let activeRule = 'ALL';
let activeType = 'ALL';
let searchQuery = '';
let viewMode = 'list';
let collapsedRules = new Set();

elements.fileInput.addEventListener('change', event => readFile(event.target.files[0]));
elements.analyze.addEventListener('click', analyze);
elements.sample.addEventListener('click', loadSample);
elements.clear.addEventListener('click', clearInput);
document.querySelector('#jsonButton').addEventListener('click', downloadJson);
document.querySelector('#csvButton').addEventListener('click', downloadCsv);
document.querySelector('#rulesButton').addEventListener('click', openRules);
document.querySelector('#closeRulesButton').addEventListener('click', () => elements.dialog.close());

if (elements.viewModeListBtn) {
    elements.viewModeListBtn.addEventListener('click', () => {
        viewMode = 'list';
        elements.viewModeListBtn.classList.add('active');
        elements.viewModeGroupBtn.classList.remove('active');
        if (lastResult) renderIssues(lastResult.issues);
    });
}
if (elements.viewModeGroupBtn) {
    elements.viewModeGroupBtn.addEventListener('click', () => {
        viewMode = 'group';
        elements.viewModeGroupBtn.classList.add('active');
        elements.viewModeListBtn.classList.remove('active');
        if (lastResult) renderIssues(lastResult.issues);
    });
}

if (elements.issuesSearchInput) {
    elements.issuesSearchInput.addEventListener('input', (e) => {
        searchQuery = e.target.value.toLowerCase().trim();
        if (elements.clearSearchBtn) {
            elements.clearSearchBtn.classList.toggle('hidden', !searchQuery);
        }
        if (lastResult) renderIssues(lastResult.issues);
    });
}
if (elements.clearSearchBtn) {
    elements.clearSearchBtn.addEventListener('click', () => {
        elements.issuesSearchInput.value = '';
        searchQuery = '';
        elements.clearSearchBtn.classList.add('hidden');
        if (lastResult) renderIssues(lastResult.issues);
    });
}

if (elements.ruleSelectFilter) {
    elements.ruleSelectFilter.addEventListener('change', (e) => {
        activeRule = e.target.value;
        if (lastResult) {
            renderFilters(lastResult);
            renderIssues(lastResult.issues);
        }
    });
}

if (elements.resetFiltersBtn) {
    elements.resetFiltersBtn.addEventListener('click', resetAllFilters);
}

function resetAllFilters() {
    activeSeverity = 'ALL';
    activeRule = 'ALL';
    activeType = 'ALL';
    searchQuery = '';
    if (elements.issuesSearchInput) elements.issuesSearchInput.value = '';
    if (elements.clearSearchBtn) elements.clearSearchBtn.classList.add('hidden');
    if (elements.ruleSelectFilter) elements.ruleSelectFilter.value = 'ALL';
    if (lastResult) {
        renderFilters(lastResult);
        renderIssues(lastResult.issues);
    }
}

for (const eventName of ['dragenter', 'dragover']) {
    elements.dropZone.addEventListener(eventName, event => {
        event.preventDefault();
        elements.dropZone.classList.add('dragging');
    });
}
for (const eventName of ['dragleave', 'drop']) {
    elements.dropZone.addEventListener(eventName, event => {
        event.preventDefault();
        elements.dropZone.classList.remove('dragging');
    });
}
elements.dropZone.addEventListener('drop', event => readFile(event.dataTransfer.files[0]));

async function readFile(file) {
    if (!file) return;
    if (file.size > 1_048_576) {
        setStatus('File exceeds the 1 MB limit.', true);
        return;
    }
    elements.sql.value = await file.text();
    elements.fileName.value = file.name || 'procedure.sql';
    setStatus(`Loaded ${file.name}.`, false);
}

async function loadSample() {
    try {
        const response = await fetch('sample-procedure.sql');
        if (!response.ok) throw new Error('Unable to load sample');
        elements.sql.value = await response.text();
        elements.fileName.value = 'sample-procedure.sql';
        setStatus('Sample procedure loaded.', false);
    } catch (error) {
        setStatus(error.message, true);
    }
}

function clearInput() {
    elements.sql.value = '';
    elements.fileName.value = 'inline.sql';
    elements.results.classList.add('hidden');
    lastResult = null;
    setStatus('Ready to analyze.', false);
    elements.sql.focus();
}

async function analyze() {
    const sql = elements.sql.value;
    if (!sql.trim()) {
        setStatus('Paste SQL or choose a .sql file first.', true);
        elements.sql.focus();
        return;
    }

    elements.analyze.disabled = true;
    setStatus('Analyzing script…', false);
    try {
        const response = await fetch('../api/v1/analysis', {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({fileName: elements.fileName.value, sql})
        });
        const body = await response.json();
        if (!response.ok) throw new Error(body.detail || 'Analysis failed');
        lastResult = body;
        activeSeverity = 'ALL';
        renderResult(body);
        setStatus(`Analysis completed with ${body.summary.totalIssues} issue(s).`, false);
    } catch (error) {
        setStatus(error.message || 'Analysis failed.', true);
    } finally {
        elements.analyze.disabled = false;
    }
}

function renderResult(result) {
    elements.results.classList.remove('hidden');
    document.querySelector('#resultFile').textContent = result.fileName;
    document.querySelector('#totalIssues').textContent = result.summary.totalIssues;
    document.querySelector('#complexityScore').textContent = result.metrics.complexityScore;
	const batches = result.batches || [];
	const type = (result.objectType || 'SCRIPT').replace('_', ' ');
	document.querySelector('#objectType').textContent = titleCase(type);
	document.querySelector('#batchSummary').textContent = `${batches.length} batch${batches.length === 1 ? '' : 'es'}${batches.length ? ` · ${batches.map(batch => `#${batch.number} ${titleCase(batch.objectType)}`).join(', ')}` : ''}`;
    document.querySelector('#complexityRisk').textContent = `${result.metrics.risk} risk`;
    document.querySelector('#sizeMetric').textContent = `${result.metrics.linesOfCode} / ${result.metrics.statementCount}`;
    document.querySelector('#analysisTime').textContent = `Analyzed in ${result.analysisDurationMillis} ms`;
    document.querySelector('#cyclomatic').textContent = result.metrics.cyclomaticComplexity;
    document.querySelector('#nesting').textContent = result.metrics.maximumNestingDepth;
    document.querySelector('#loops').textContent = result.metrics.loopCount;
    document.querySelector('#dynamicSql').textContent = result.metrics.dynamicSqlCount;

    // Execution Estimate & Scalability
    const est = result.executionEstimate;
    if (est) {
        document.querySelector('#execRuntimeEstimate').textContent = `~${formatMs(est.estimatedMs100k)} @100K`;
        document.querySelector('#execRuntimeBreakdown').textContent = `~${formatMs(est.estimatedMs10m)} @10M · ${est.complexityClass}`;

        const scalSection = document.querySelector('#scalabilitySection');
        if (scalSection) {
            scalSection.classList.remove('hidden');
            document.querySelector('#scriptComplexityClass').textContent = est.complexityClass || 'O(log N)';
            document.querySelector('#tierTime10k').textContent = formatMs(est.estimatedMs10k);
            document.querySelector('#tierTime100k').textContent = formatMs(est.estimatedMs100k);
            document.querySelector('#tierTime1m').textContent = formatMs(est.estimatedMs1m);
            document.querySelector('#tierTime10m').textContent = formatMs(est.estimatedMs10m);

            const card100k = document.querySelector('#tierCard100k');
            if (card100k) card100k.className = `tier-card ${est.estimatedMs100k > 100 ? 'tier-moderate' : 'tier-fast'}`;
            const card1m = document.querySelector('#tierCard1m');
            if (card1m) card1m.className = `tier-card ${est.estimatedMs1m > 1000 ? 'tier-slow' : (est.estimatedMs1m > 200 ? 'tier-moderate' : 'tier-fast')}`;
            const card10m = document.querySelector('#tierCard10m');
            if (card10m) card10m.className = `tier-card ${est.estimatedMs10m > 4000 ? 'tier-critical' : (est.estimatedMs10m > 1500 ? 'tier-slow' : 'tier-moderate')}`;

            const bottlenecksBox = document.querySelector('#bottlenecksContainer');
            const bottlenecksList = document.querySelector('#bottlenecksList');
            if (bottlenecksBox && bottlenecksList) {
                if (est.bottlenecks && est.bottlenecks.length > 0) {
                    bottlenecksBox.classList.remove('hidden');
                    bottlenecksList.innerHTML = est.bottlenecks.map(b => `<li>${escapeHtml(b)}</li>`).join('');
                } else {
                    bottlenecksBox.classList.add('hidden');
                }
            }

            const optBox = document.querySelector('#optAdviceBox');
            const optText = document.querySelector('#optAdviceText');
            if (optBox && optText) {
                if (est.optimizationPotential) {
                    optBox.classList.remove('hidden');
                    optText.innerHTML = `<strong>Optimization Potential:</strong> ${escapeHtml(est.optimizationPotential)}`;
                } else {
                    optBox.classList.add('hidden');
                }
            }
        }
    }

    const counts = result.summary.issuesBySeverity;
    document.querySelector('#severitySummary').textContent =
        `${counts.CRITICAL || 0} critical · ${counts.MAJOR || 0} major · ${counts.MINOR || 0} minor`;

    const gateCard = document.querySelector('#gateCard');
    gateCard.classList.toggle('pass', result.qualityGate.passed);
    gateCard.classList.toggle('fail', !result.qualityGate.passed);
    document.querySelector('#gateValue').textContent = result.qualityGate.passed ? 'PASSED' : 'FAILED';
    document.querySelector('#gateReason').textContent = result.qualityGate.passed
        ? 'Configured thresholds are satisfied.'
        : result.qualityGate.reasons.join(' · ');

    renderFilters(result);
    renderIssues(result.issues);
    elements.results.scrollIntoView({behavior: 'smooth', block: 'start'});
}

function formatMs(ms) {
    if (!ms && ms !== 0) return '0 ms';
    if (ms < 1000) return `${ms} ms`;
    return `${(ms / 1000).toFixed(1)} s`;
}

function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

function renderFilters(result) {
    if (!result) return;
    const issues = result.issues || [];

    // 1. Compact panel Severity Filters (#filters)
    const filters = document.querySelector('#filters');
    if (filters) {
        filters.replaceChildren();
        const values = ['ALL', 'CRITICAL', 'MAJOR', 'MINOR', 'INFO'];
        for (const severity of values) {
            const count = severity === 'ALL'
                ? result.summary.totalIssues
                : result.summary.issuesBySeverity[severity] || 0;
            const button = document.createElement('button');
            button.type = 'button';
            button.className = `filter-chip${activeSeverity === severity ? ' active' : ''}`;
            button.textContent = `${titleCase(severity)} ${count}`;
            button.addEventListener('click', () => {
                activeSeverity = severity;
                renderFilters(result);
                renderIssues(result.issues);
            });
            filters.append(button);
        }
    }

    // 2. Findings Severity Chips (#findingsSeverityFilters)
    if (elements.findingsSeverityFilters) {
        elements.findingsSeverityFilters.replaceChildren();
        const values = ['ALL', 'CRITICAL', 'MAJOR', 'MINOR', 'INFO'];
        for (const severity of values) {
            const count = severity === 'ALL'
                ? result.summary.totalIssues
                : result.summary.issuesBySeverity[severity] || 0;
            const button = document.createElement('button');
            button.type = 'button';
            button.className = `filter-chip${activeSeverity === severity ? ' active' : ''}`;
            button.textContent = `${titleCase(severity)} (${count})`;
            button.addEventListener('click', () => {
                activeSeverity = severity;
                renderFilters(result);
                renderIssues(result.issues);
            });
            elements.findingsSeverityFilters.append(button);
        }
    }

    // 3. Findings Type Chips (#findingsTypeFilters)
    if (elements.findingsTypeFilters) {
        elements.findingsTypeFilters.replaceChildren();
        const typeCounts = {};
        issues.forEach(i => {
            typeCounts[i.type] = (typeCounts[i.type] || 0) + 1;
        });

        const types = ['ALL', ...Object.keys(typeCounts)];
        for (const type of types) {
            const count = type === 'ALL' ? issues.length : typeCounts[type] || 0;
            const button = document.createElement('button');
            button.type = 'button';
            button.className = `filter-chip${activeType === type ? ' active' : ''}`;
            button.textContent = `${type === 'ALL' ? 'All' : titleCase(type.replace('_', ' '))} (${count})`;
            button.addEventListener('click', () => {
                activeType = type;
                renderFilters(result);
                renderIssues(result.issues);
            });
            elements.findingsTypeFilters.append(button);
        }
    }

    // 4. Rule Select Dropdown (#ruleSelectFilter)
    if (elements.ruleSelectFilter) {
        const ruleMap = new Map();
        issues.forEach(i => {
            if (!ruleMap.has(i.ruleId)) {
                ruleMap.set(i.ruleId, { ruleId: i.ruleId, title: i.title, count: 0 });
            }
            ruleMap.get(i.ruleId).count++;
        });

        const sortedRules = Array.from(ruleMap.values()).sort((a, b) => b.count - a.count);

        elements.ruleSelectFilter.replaceChildren();
        const allOption = document.createElement('option');
        allOption.value = 'ALL';
        allOption.textContent = `All Rules (${issues.length} total findings)`;
        elements.ruleSelectFilter.append(allOption);

        for (const r of sortedRules) {
            const opt = document.createElement('option');
            opt.value = r.ruleId;
            opt.textContent = `${r.ruleId} · ${r.title} (${r.count})`;
            elements.ruleSelectFilter.append(opt);
        }

        elements.ruleSelectFilter.value = activeRule;
    }
}

function renderIssues(issues) {
    if (!issues) issues = [];

    // Filter issues
    const selected = issues.filter(issue => {
        if (activeSeverity !== 'ALL' && issue.severity !== activeSeverity) return false;
        if (activeRule !== 'ALL' && issue.ruleId !== activeRule) return false;
        if (activeType !== 'ALL' && issue.type !== activeType) return false;
        if (searchQuery) {
            const target = `${issue.ruleId} ${issue.title} ${issue.message} ${issue.recommendation} ${issue.snippet || ''} ${issue.line} ${issue.type}`.toLowerCase();
            if (!target.includes(searchQuery)) return false;
        }
        return true;
    });

    // Update count and active tags
    if (elements.filterCountText) {
        elements.filterCountText.textContent = `Showing ${selected.length} of ${issues.length} finding${issues.length === 1 ? '' : 's'}`;
    }
    document.querySelector('#findingsTitle').textContent = `${selected.length} finding${selected.length === 1 ? '' : 's'}`;

    const isFiltered = activeSeverity !== 'ALL' || activeRule !== 'ALL' || activeType !== 'ALL' || searchQuery;
    if (elements.resetFiltersBtn) {
        elements.resetFiltersBtn.classList.toggle('hidden', !isFiltered);
    }

    if (elements.activeFilterTags) {
        elements.activeFilterTags.replaceChildren();
        if (activeRule !== 'ALL') {
            createFilterTag(`Rule: ${activeRule}`, () => {
                activeRule = 'ALL';
                renderFilters(lastResult);
                renderIssues(lastResult.issues);
            });
        }
        if (activeSeverity !== 'ALL') {
            createFilterTag(`Severity: ${activeSeverity}`, () => {
                activeSeverity = 'ALL';
                renderFilters(lastResult);
                renderIssues(lastResult.issues);
            });
        }
        if (activeType !== 'ALL') {
            createFilterTag(`Type: ${activeType.replace('_', ' ')}`, () => {
                activeType = 'ALL';
                renderFilters(lastResult);
                renderIssues(lastResult.issues);
            });
        }
        if (searchQuery) {
            createFilterTag(`Search: "${searchQuery}"`, () => {
                searchQuery = '';
                if (elements.issuesSearchInput) elements.issuesSearchInput.value = '';
                if (elements.clearSearchBtn) elements.clearSearchBtn.classList.add('hidden');
                renderIssues(lastResult.issues);
            });
        }
    }

    if (viewMode === 'group') {
        renderGroupedIssues(selected);
    } else {
        renderFlatIssues(selected);
    }
}

function createFilterTag(label, onRemove) {
    const tag = document.createElement('span');
    tag.className = 'active-filter-tag';
    tag.innerHTML = `<span>${escapeHtml(label)}</span><span class="tag-remove" role="button" aria-label="Remove filter">×</span>`;
    tag.querySelector('.tag-remove').addEventListener('click', onRemove);
    elements.activeFilterTags.append(tag);
}

function renderFlatIssues(selected) {
    if (elements.groupedIssuesList) elements.groupedIssuesList.classList.add('hidden');
    elements.issuesList.classList.remove('hidden');
    elements.issuesList.replaceChildren();

    if (!selected.length) {
        const empty = document.createElement('div');
        empty.className = 'empty-state';
        empty.textContent = lastResult && lastResult.issues && lastResult.issues.length > 0
            ? 'No findings match the current filter criteria.'
            : 'No issues were detected by the enabled static rules.';
        elements.issuesList.append(empty);
        return;
    }

    for (const issue of selected) {
        const node = elements.template.content.cloneNode(true);
        const article = node.querySelector('.issue');
        article.dataset.severity = issue.severity;

        const sevBadge = node.querySelector('.severity-badge');
        sevBadge.textContent = issue.severity;
        sevBadge.classList.add('clickable-badge');
        sevBadge.title = `Filter by ${issue.severity} severity`;
        sevBadge.addEventListener('click', () => {
            activeSeverity = issue.severity;
            renderFilters(lastResult);
            renderIssues(lastResult.issues);
        });

        const typeBadge = node.querySelector('.type-badge');
        typeBadge.textContent = issue.type.replace('_', ' ');
        typeBadge.dataset.type = issue.type;
        typeBadge.classList.add('clickable-badge');
        typeBadge.title = `Filter by ${issue.type} type`;
        typeBadge.addEventListener('click', () => {
            activeType = issue.type;
            renderFilters(lastResult);
            renderIssues(lastResult.issues);
        });

        node.querySelector('.location').textContent = `Line ${issue.line}:${issue.column}`;

        const ruleIdElem = node.querySelector('.rule-id');
        ruleIdElem.textContent = issue.ruleId;
        ruleIdElem.classList.add('clickable-badge');
        ruleIdElem.title = `Filter by rule ${issue.ruleId}`;
        ruleIdElem.addEventListener('click', () => {
            activeRule = issue.ruleId;
            renderFilters(lastResult);
            renderIssues(lastResult.issues);
        });

        node.querySelector('.issue-title').textContent = issue.title;
        node.querySelector('.issue-message').textContent = issue.message;
        node.querySelector('.snippet code').textContent = issue.snippet || '(source line unavailable)';
        node.querySelector('.recommendation p').textContent = issue.recommendation;
        elements.issuesList.append(node);
    }
}

function renderGroupedIssues(selected) {
    elements.issuesList.classList.add('hidden');
    if (!elements.groupedIssuesList) return;
    elements.groupedIssuesList.classList.remove('hidden');
    elements.groupedIssuesList.replaceChildren();

    if (!selected.length) {
        const empty = document.createElement('div');
        empty.className = 'empty-state';
        empty.textContent = lastResult && lastResult.issues && lastResult.issues.length > 0
            ? 'No findings match the current filter criteria.'
            : 'No issues were detected by the enabled static rules.';
        elements.groupedIssuesList.append(empty);
        return;
    }

    // Group issues by ruleId
    const groups = new Map();
    selected.forEach(issue => {
        if (!groups.has(issue.ruleId)) {
            groups.set(issue.ruleId, {
                ruleId: issue.ruleId,
                title: issue.title,
                severity: issue.severity,
                type: issue.type,
                recommendation: issue.recommendation,
                items: []
            });
        }
        groups.get(issue.ruleId).items.push(issue);
    });

    groups.forEach((group, ruleId) => {
        const isCollapsed = collapsedRules.has(ruleId);
        const card = document.createElement('article');
        card.className = `rule-group-card ${isCollapsed ? '' : 'open'}`;
        card.dataset.severity = group.severity;

        card.innerHTML = `
            <div class="rule-group-header" role="button" tabindex="0" aria-expanded="${!isCollapsed}">
                <div class="rule-group-title-group">
                    <span class="severity-badge">${group.severity}</span>
                    <span class="type-badge">${group.type.replace('_', ' ')}</span>
                    <code class="rule-group-rule-id">${escapeHtml(group.ruleId)}</code>
                    <span class="rule-group-title">${escapeHtml(group.title)}</span>
                    <span class="rule-group-count">${group.items.length} finding${group.items.length === 1 ? '' : 's'}</span>
                </div>
                <span class="rule-group-chevron">${isCollapsed ? '▼' : '▲'}</span>
            </div>
            <div class="rule-group-body">
                <div class="rule-group-recommendation">
                    <strong>Recommended Change</strong>
                    <p style="margin:0;">${escapeHtml(group.recommendation)}</p>
                </div>
                <div class="rule-occurrences-list">
                    ${group.items.map(item => `
                        <div class="rule-occurrence-item">
                            <div class="occurrence-meta">
                                <span class="location">Line ${item.line}:${item.column}</span>
                                <span style="color:var(--ink); font-weight:600;">${escapeHtml(item.message)}</span>
                            </div>
                            <pre class="snippet" style="margin-bottom:0;"><code>${escapeHtml(item.snippet || '(source line unavailable)')}</code></pre>
                        </div>
                    `).join('')}
                </div>
            </div>
        `;

        const header = card.querySelector('.rule-group-header');
        header.addEventListener('click', () => {
            if (card.classList.contains('open')) {
                card.classList.remove('open');
                collapsedRules.add(ruleId);
                card.querySelector('.rule-group-chevron').textContent = '▼';
                header.setAttribute('aria-expanded', 'false');
            } else {
                card.classList.add('open');
                collapsedRules.delete(ruleId);
                card.querySelector('.rule-group-chevron').textContent = '▲';
                header.setAttribute('aria-expanded', 'true');
            }
        });

        elements.groupedIssuesList.append(card);
    });
}

async function openRules() {
    elements.dialog.showModal();
    if (elements.rulesList.dataset.loaded === 'true') return;
    try {
        const response = await fetch('../api/v1/rules');
        if (!response.ok) throw new Error('Unable to load rule catalog');
        const rules = await response.json();
        elements.rulesList.replaceChildren();
        for (const rule of rules) {
            const item = document.createElement('article');
            item.className = 'rule';
            const head = document.createElement('div');
            head.className = 'rule-head';
            const title = document.createElement('strong');
            title.textContent = rule.title;
            const id = document.createElement('code');
            id.textContent = `${rule.id} · ${rule.defaultSeverity}`;
            const description = document.createElement('p');
            description.textContent = rule.description;
            head.append(title, id);
            item.append(head, description);
            elements.rulesList.append(item);
        }
        elements.rulesList.dataset.loaded = 'true';
    } catch (error) {
        elements.rulesList.textContent = error.message;
    }
}

function downloadJson() {
    if (!lastResult) return;
    download(`${baseFileName(lastResult.fileName)}-analysis.json`,
        JSON.stringify(lastResult, null, 2), 'application/json');
}

function downloadCsv() {
    if (!lastResult) return;
    const rows = [['Rule', 'Severity', 'Type', 'Line', 'Column', 'Title', 'Message', 'Recommendation', 'Snippet']];
    for (const issue of lastResult.issues) {
        rows.push([issue.ruleId, issue.severity, issue.type, issue.line, issue.column,
            issue.title, issue.message, issue.recommendation, issue.snippet]);
    }
    const csv = rows.map(row => row.map(csvCell).join(',')).join('\r\n');
    download(`${baseFileName(lastResult.fileName)}-analysis.csv`, csv, 'text/csv;charset=utf-8');
}

function csvCell(value) {
    const text = String(value ?? '');
    return `"${text.replaceAll('"', '""')}"`;
}

function download(fileName, content, type) {
    const link = document.createElement('a');
    link.href = URL.createObjectURL(new Blob([content], {type}));
    link.download = fileName;
    link.click();
    URL.revokeObjectURL(link.href);
}

function baseFileName(fileName) {
    return (fileName || 'procedure').replace(/\.sql$/i, '').replace(/[^A-Za-z0-9._-]/g, '_');
}

function titleCase(value) {
    return value.charAt(0) + value.slice(1).toLowerCase();
}

function setStatus(message, isError) {
    elements.status.textContent = message;
    elements.status.classList.toggle('error', isError);
}
