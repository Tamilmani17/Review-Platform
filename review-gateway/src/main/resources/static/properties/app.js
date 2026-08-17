(function () {
    'use strict';

    let currentResult = null;
    let activeFilter = 'all';
    let activeMapFilter = 'all';
    let activeHtmlFilter = 'all';
    let activeRule = 'ALL';
    let activeSeverity = 'ALL';
    let activeType = 'ALL';
    let searchTerm = '';
    let viewMode = 'queries'; // 'queries' | 'rules'
    let collapsedRules = new Set();

    const elements = {
        fileName: document.getElementById('fileName'),
        propertiesInput: document.getElementById('propertiesInput'),
        fileInput: document.getElementById('fileInput'),
        dropZone: document.getElementById('dropZone'),

        // HTML Template inputs
        htmlFileName: document.getElementById('htmlFileName'),
        htmlInput: document.getElementById('htmlInput'),
        htmlFileInput: document.getElementById('htmlFileInput'),
        htmlDropZone: document.getElementById('htmlDropZone'),
        htmlReqBadge: document.getElementById('htmlReqBadge'),
        modeIndicator: document.getElementById('modeIndicator'),

        sampleButton: document.getElementById('sampleButton'),
        sampleTemplateOnlyButton: document.getElementById('sampleTemplateOnlyButton'),
        sampleDossierButton: document.getElementById('sampleDossierButton'),
        clearButton: document.getElementById('clearButton'),
        analyzeButton: document.getElementById('analyzeButton'),
        statusText: document.getElementById('statusText'),
        results: document.getElementById('results'),
        resultFile: document.getElementById('resultFile'),

        // HTML Cross Check Traceability Card
        htmlTraceabilityCard: document.getElementById('htmlTraceabilityCard'),
        htmlOverallBadge: document.getElementById('htmlOverallBadge'),
        htmlOverallIcon: document.getElementById('htmlOverallIcon'),
        htmlOverallText: document.getElementById('htmlOverallText'),
        htmlCrossSub: document.getElementById('htmlCrossSub'),
        htmlTotalCount: document.getElementById('htmlTotalCount'),
        htmlMatchedCount: document.getElementById('htmlMatchedCount'),
        htmlMissingCount: document.getElementById('htmlMissingCount'),
        htmlUnmappedCount: document.getElementById('htmlUnmappedCount'),
        countHtmlAll: document.getElementById('countHtmlAll'),
        countHtmlDiscrepancies: document.getElementById('countHtmlDiscrepancies'),
        countHtmlMissing: document.getElementById('countHtmlMissing'),
        countHtmlUnmapped: document.getElementById('countHtmlUnmapped'),
        countHtmlMatched: document.getElementById('countHtmlMatched'),
        htmlCrossTableBody: document.getElementById('htmlCrossTableBody'),
        htmlFilterPills: document.querySelectorAll('[data-htmlfilter]'),

        // Template Integrity Card
        templateIntegrityCard: document.getElementById('templateIntegrityCard'),
        templateOverallBadge: document.getElementById('templateOverallBadge'),
        templateOverallIcon: document.getElementById('templateOverallIcon'),
        templateOverallText: document.getElementById('templateOverallText'),
        templateStatusSub: document.getElementById('templateStatusSub'),
        rulesListGrid: document.getElementById('rulesListGrid'),
        mappingTableBody: document.getElementById('mappingTableBody'),
        countMapAll: document.getElementById('countMapAll'),
        countMapFailed: document.getElementById('countMapFailed'),
        countMapMatched: document.getElementById('countMapMatched'),
        mapPills: document.querySelectorAll('.map-pill'),

        // Standard summary cards
        gateCard: document.getElementById('gateCard'),
        gateValue: document.getElementById('gateValue'),
        gateReason: document.getElementById('gateReason'),
        totalProperties: document.getElementById('totalProperties'),
        propertiesSplit: document.getElementById('propertiesSplit'),
        sqlQueriesCount: document.getElementById('sqlQueriesCount'),
        sqlHealthSummary: document.getElementById('sqlHealthSummary'),
        totalIssues: document.getElementById('totalIssues'),
        severitySummary: document.getElementById('severitySummary'),
        durationTime: document.getElementById('durationTime'),
        timestampText: document.getElementById('timestampText'),
        batchRuntimeEstimate: document.getElementById('batchRuntimeEstimate'),
        batchRuntimeBreakdown: document.getElementById('batchRuntimeBreakdown'),

        // Filters and search
        filterPills: document.querySelectorAll('.filter-pill'),
        searchKey: document.getElementById('searchKey'),
        clearPropSearchBtn: document.getElementById('clearPropSearchBtn'),
        propRuleSelectFilter: document.getElementById('propRuleSelectFilter'),
        propSeverityFilters: document.getElementById('propSeverityFilters'),
        propTypeFilters: document.getElementById('propTypeFilters'),
        resetPropFiltersBtn: document.getElementById('resetPropFiltersBtn'),
        propFilterCountText: document.getElementById('propFilterCountText'),
        propActiveFilterTags: document.getElementById('propActiveFilterTags'),
        propViewModeQueriesBtn: document.getElementById('propViewModeQueriesBtn'),
        propViewModeRulesBtn: document.getElementById('propViewModeRulesBtn'),
        countPropAll: document.getElementById('countPropAll'),
        countPropIssues: document.getElementById('countPropIssues'),
        countPropClean: document.getElementById('countPropClean'),
        entriesContainer: document.getElementById('entriesContainer'),
        propGroupedRulesContainer: document.getElementById('propGroupedRulesContainer'),
        jsonButton: document.getElementById('jsonButton'),
        csvButton: document.getElementById('csvButton'),
        rulesButton: document.getElementById('rulesButton')
    };

    function init() {
        elements.analyzeButton.addEventListener('click', runAnalysis);
        elements.sampleButton.addEventListener('click', loadSample);
        if (elements.sampleTemplateOnlyButton) {
            elements.sampleTemplateOnlyButton.addEventListener('click', loadTemplateOnlySample);
        }
        if (elements.sampleDossierButton) {
            elements.sampleDossierButton.addEventListener('click', loadDossierSamplePair);
        }
        elements.clearButton.addEventListener('click', clearAll);
        elements.fileInput.addEventListener('change', handlePropertiesFileSelect);
        if (elements.htmlFileInput) {
            elements.htmlFileInput.addEventListener('change', handleHtmlFileSelect);
        }
        elements.jsonButton.addEventListener('click', exportJson);
        elements.csvButton.addEventListener('click', exportCsv);
        elements.rulesButton.addEventListener('click', openRules);

        elements.propertiesInput.addEventListener('input', updateModeIndicator);
        if (elements.htmlInput) {
            elements.htmlInput.addEventListener('input', updateModeIndicator);
        }

        elements.filterPills.forEach(pill => {
            pill.addEventListener('click', () => {
                elements.filterPills.forEach(p => p.classList.remove('active'));
                pill.classList.add('active');
                activeFilter = pill.getAttribute('data-filter');
                renderEntries();
            });
        });

        if (elements.propViewModeQueriesBtn) {
            elements.propViewModeQueriesBtn.addEventListener('click', () => {
                viewMode = 'queries';
                elements.propViewModeQueriesBtn.classList.add('active');
                elements.propViewModeRulesBtn.classList.remove('active');
                renderEntries();
            });
        }
        if (elements.propViewModeRulesBtn) {
            elements.propViewModeRulesBtn.addEventListener('click', () => {
                viewMode = 'rules';
                elements.propViewModeRulesBtn.classList.add('active');
                elements.propViewModeQueriesBtn.classList.remove('active');
                renderEntries();
            });
        }

        if (elements.propRuleSelectFilter) {
            elements.propRuleSelectFilter.addEventListener('change', (e) => {
                activeRule = e.target.value;
                if (currentResult) {
                    renderPropertyFilters(currentResult);
                    renderEntries();
                }
            });
        }

        if (elements.clearPropSearchBtn) {
            elements.clearPropSearchBtn.addEventListener('click', () => {
                elements.searchKey.value = '';
                searchTerm = '';
                elements.clearPropSearchBtn.classList.add('hidden');
                renderEntries();
            });
        }

        if (elements.resetPropFiltersBtn) {
            elements.resetPropFiltersBtn.addEventListener('click', resetAllPropFilters);
        }

        elements.mapPills.forEach(pill => {
            pill.addEventListener('click', () => {
                elements.mapPills.forEach(p => p.classList.remove('active'));
                pill.classList.add('active');
                activeMapFilter = pill.getAttribute('data-mapfilter');
                if (currentResult && currentResult.templateValidation) {
                    renderMappingMatrix(currentResult.templateValidation.columnMappings);
                }
            });
        });

        elements.htmlFilterPills.forEach(pill => {
            pill.addEventListener('click', () => {
                elements.htmlFilterPills.forEach(p => p.classList.remove('active'));
                pill.classList.add('active');
                activeHtmlFilter = pill.getAttribute('data-htmlfilter');
                if (currentResult && currentResult.templateValidation && currentResult.templateValidation.htmlCrossCheck) {
                    renderHtmlCrossCheckTable(currentResult.templateValidation.htmlCrossCheck.items);
                }
            });
        });

        elements.searchKey.addEventListener('input', (e) => {
            searchTerm = e.target.value.toLowerCase().trim();
            if (elements.clearPropSearchBtn) {
                elements.clearPropSearchBtn.classList.toggle('hidden', !searchTerm);
            }
            renderEntries();
        });

        setupDragAndDrop();
    }

    function resetAllPropFilters() {
        activeFilter = 'all';
        activeRule = 'ALL';
        activeSeverity = 'ALL';
        activeType = 'ALL';
        searchTerm = '';
        if (elements.searchKey) elements.searchKey.value = '';
        if (elements.clearPropSearchBtn) elements.clearPropSearchBtn.classList.add('hidden');
        if (elements.propRuleSelectFilter) elements.propRuleSelectFilter.value = 'ALL';
        elements.filterPills.forEach(p => {
            p.classList.toggle('active', p.getAttribute('data-filter') === 'all');
        });
        if (currentResult) {
            renderPropertyFilters(currentResult);
            renderEntries();
        }
    }

    function updateModeIndicator() {
        const val = elements.propertiesInput.value || '';
        const isTemplate = val.includes('[TemplateDetails]') || val.includes('[TableNames]') || val.includes('[Grids]');
        const hasHtml = elements.htmlInput && elements.htmlInput.value.trim().length > 0;

        if (isTemplate) {
            elements.modeIndicator.className = 'mode-pill mode-template';
            elements.modeIndicator.textContent = hasHtml
                ? '📑 TemplateGen Configuration + HTML Template'
                : '📑 TemplateGen Configuration (Template Only)';
            if (elements.htmlReqBadge) {
                elements.htmlReqBadge.className = 'pane-badge active-template-badge';
                elements.htmlReqBadge.textContent = hasHtml
                    ? 'Active HTML Cross-Check'
                    : 'Optional (Add .html for HTML ↔ Property Sync)';
            }
        } else {
            elements.modeIndicator.className = 'mode-pill mode-standard';
            elements.modeIndicator.textContent = '🗄️ Standard SQL Query Catalog (Normal DB)';
            if (elements.htmlReqBadge) {
                elements.htmlReqBadge.className = 'pane-badge optional-badge';
                elements.htmlReqBadge.textContent = 'Not Required for Normal DB';
            }
        }
    }

    function setupDragAndDrop() {
        // Properties Dropzone
        ['dragenter', 'dragover'].forEach(eventName => {
            elements.dropZone.addEventListener(eventName, (e) => {
                e.preventDefault();
                elements.dropZone.classList.add('dragging');
            });
        });
        ['dragleave', 'drop'].forEach(eventName => {
            elements.dropZone.addEventListener(eventName, (e) => {
                e.preventDefault();
                elements.dropZone.classList.remove('dragging');
            });
        });
        elements.dropZone.addEventListener('drop', (e) => {
            const files = e.dataTransfer.files;
            if (files.length > 0) {
                loadPropertiesFile(files[0]);
            }
        });

        // HTML Dropzone
        if (elements.htmlDropZone) {
            ['dragenter', 'dragover'].forEach(eventName => {
                elements.htmlDropZone.addEventListener(eventName, (e) => {
                    e.preventDefault();
                    elements.htmlDropZone.classList.add('dragging');
                });
            });
            ['dragleave', 'drop'].forEach(eventName => {
                elements.htmlDropZone.addEventListener(eventName, (e) => {
                    e.preventDefault();
                    elements.htmlDropZone.classList.remove('dragging');
                });
            });
            elements.htmlDropZone.addEventListener('drop', (e) => {
                const files = e.dataTransfer.files;
                if (files.length > 0) {
                    loadHtmlFile(files[0]);
                }
            });
        }
    }

    function handlePropertiesFileSelect(e) {
        if (e.target.files.length > 0) {
            loadPropertiesFile(e.target.files[0]);
        }
    }

    function handleHtmlFileSelect(e) {
        if (e.target.files.length > 0) {
            loadHtmlFile(e.target.files[0]);
        }
    }

    function loadPropertiesFile(file) {
        elements.fileName.value = file.name;
        const reader = new FileReader();
        reader.onload = (evt) => {
            elements.propertiesInput.value = evt.target.result;
            elements.statusText.textContent = `Loaded properties ${file.name} (${file.size} bytes).`;
            updateModeIndicator();
        };
        reader.onerror = () => {
            elements.statusText.textContent = `Error reading file ${file.name}.`;
        };
        reader.readAsText(file);
    }

    function loadHtmlFile(file) {
        elements.htmlFileName.value = file.name;
        const reader = new FileReader();
        reader.onload = (evt) => {
            elements.htmlInput.value = evt.target.result;
            elements.statusText.textContent = `Loaded HTML template ${file.name} (${file.size} bytes).`;
            updateModeIndicator();
        };
        reader.onerror = () => {
            elements.statusText.textContent = `Error reading HTML file ${file.name}.`;
        };
        reader.readAsText(file);
    }

    async function loadSample() {
        try {
            elements.statusText.textContent = 'Loading sample queries properties...';
            const response = await fetch('sample-queries.properties');
            if (!response.ok) throw new Error('Sample file not found');
            const text = await response.text();
            elements.fileName.value = 'sample-queries.properties';
            elements.propertiesInput.value = text;
            elements.htmlFileName.value = '';
            elements.htmlInput.value = '';
            updateModeIndicator();
            elements.statusText.textContent = 'Loaded standard DB queries. Click "Analyze configuration & HTML" to run review.';
        } catch (err) {
            elements.statusText.textContent = 'Failed to load sample: ' + err.message;
        }
    }

    async function loadTemplateOnlySample() {
        try {
            elements.statusText.textContent = 'Loading Template properties only (without HTML)...';
            const response = await fetch('dossier-template.properties');
            if (!response.ok) throw new Error('Template sample file not found');
            const text = await response.text();
            elements.fileName.value = 'dossier-template.properties';
            elements.propertiesInput.value = text;
            elements.htmlFileName.value = '';
            elements.htmlInput.value = '';
            updateModeIndicator();
            elements.statusText.textContent = 'Loaded TemplateGen properties (Template mode without HTML). Click "Analyze configuration & HTML" to run review.';
        } catch (err) {
            elements.statusText.textContent = 'Failed to load template sample: ' + err.message;
        }
    }

    async function loadDossierSamplePair() {
        try {
            elements.statusText.textContent = 'Loading TemplateGen sample pair (properties + HTML)...';
            const [propResp, htmlResp] = await Promise.all([
                fetch('dossier-template.properties'),
                fetch('dossier-template.html')
            ]);
            if (!propResp.ok) throw new Error('Properties sample file not found');
            if (!htmlResp.ok) throw new Error('HTML sample file not found');

            const propText = await propResp.text();
            const htmlText = await htmlResp.text();

            elements.fileName.value = 'dossier-template.properties';
            elements.propertiesInput.value = propText;
            elements.htmlFileName.value = 'dossier-template.html';
            elements.htmlInput.value = htmlText;
            updateModeIndicator();
            elements.statusText.textContent = 'Loaded TemplateGen sample pair! Click "Analyze configuration & HTML" to validate all rules and cross-check placeholders.';
        } catch (err) {
            elements.statusText.textContent = 'Failed to load TemplateGen pair: ' + err.message;
        }
    }

    function clearAll() {
        elements.fileName.value = 'application.properties';
        elements.propertiesInput.value = '';
        elements.htmlFileName.value = '';
        elements.htmlInput.value = '';
        elements.statusText.textContent = 'Cleared input.';
        elements.results.classList.add('hidden');
        if (elements.templateIntegrityCard) {
            elements.templateIntegrityCard.classList.add('hidden');
        }
        if (elements.htmlTraceabilityCard) {
            elements.htmlTraceabilityCard.classList.add('hidden');
        }
        updateModeIndicator();
        currentResult = null;
    }

    async function runAnalysis() {
        const content = elements.propertiesInput.value;
        const fileName = elements.fileName.value || 'application.properties';
        const htmlFileName = elements.htmlFileName.value || null;
        const htmlContent = elements.htmlInput.value || null;

        if (!content || !content.trim()) {
            elements.statusText.textContent = 'Please paste properties content or upload a file first.';
            return;
        }

        elements.analyzeButton.disabled = true;
        elements.statusText.textContent = 'Analyzing properties and cross-checking template integrity...';

        try {
            const response = await fetch('../api/v1/properties/analysis', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ fileName, content, htmlFileName, htmlContent })
            });

            if (!response.ok) {
                const errData = await response.json().catch(() => ({}));
                throw new Error(errData.message || `Server returned ${response.status}`);
            }

            const data = await response.json();
            currentResult = data;
            displayResults(data);
            elements.statusText.textContent = `Analysis complete in ${data.durationMillis} ms.`;
        } catch (err) {
            elements.statusText.textContent = `Analysis failed: ${err.message}`;
        } finally {
            elements.analyzeButton.disabled = false;
        }
    }

    function displayResults(data) {
        elements.results.classList.remove('hidden');
        elements.resultFile.textContent = `${data.fileName} — Review Report`;

        const isTemplate = Boolean(data.templateValidation && data.templateValidation.templateConfig);
        const hasHtml = Boolean(
            data.templateValidation &&
            data.templateValidation.htmlCrossCheck &&
            data.templateValidation.htmlCrossCheck.htmlProvided &&
            data.templateValidation.htmlCrossCheck.totalElementsCount > 0
        );

        // 1. Render HTML Traceability Card ONLY if HTML template was provided and has items
        if (hasHtml && elements.htmlTraceabilityCard) {
            elements.htmlTraceabilityCard.classList.remove('hidden');
            renderHtmlTraceability(data.templateValidation.htmlCrossCheck);
        } else if (elements.htmlTraceabilityCard) {
            elements.htmlTraceabilityCard.classList.add('hidden');
        }

        // 2. Render Template Validation Card ONLY if this is a template configuration
        if (isTemplate && elements.templateIntegrityCard) {
            elements.templateIntegrityCard.classList.remove('hidden');
            renderTemplateValidation(data.templateValidation);
        } else if (elements.templateIntegrityCard) {
            elements.templateIntegrityCard.classList.add('hidden');
        }

        // Quality gate
        const passed = data.qualityGate && data.qualityGate.passed;
        elements.gateCard.className = `metric-card gate-card ${passed ? 'passed' : 'failed'}`;
        elements.gateValue.textContent = passed ? 'PASSED' : 'FAILED';
        elements.gateReason.textContent = passed
            ? 'Meets all quality thresholds'
            : (data.qualityGate.reasons && data.qualityGate.reasons.length > 0
                ? data.qualityGate.reasons.join(', ')
                : 'Quality gate threshold violated');

        // Total properties
        elements.totalProperties.textContent = data.sqlPropertiesCount;
        elements.propertiesSplit.textContent = `${data.sqlPropertiesCount} SQL Queries Analyzed (${data.nonSqlPropertiesCount} non-SQL skipped)`;

        // SQL queries detected
        elements.sqlQueriesCount.textContent = data.sqlPropertiesCount;
        elements.sqlHealthSummary.textContent = `${data.cleanSqlCount} Clean / ${data.sqlWithIssuesCount} With Issues`;

        // Total SQL issues
        elements.totalIssues.textContent = data.summary.totalIssues;
        const severities = data.summary.severityCounts || {};
        elements.severitySummary.textContent = `Critical: ${severities.CRITICAL || 0} · Major: ${severities.MAJOR || 0} · Minor: ${severities.MINOR || 0}`;

        // Timing
        elements.durationTime.textContent = `${data.durationMillis} ms`;
        elements.timestampText.textContent = new Date(data.analysisTimestamp).toLocaleTimeString();

        // Batch Runtime Estimate
        let batch100k = 0;
        let batch10m = 0;
        if (data.entries) {
            data.entries.forEach(e => {
                if (e.sqlAnalysis && e.sqlAnalysis.executionEstimate) {
                    batch100k += (e.sqlAnalysis.executionEstimate.estimatedMs100k || 0);
                    batch10m += (e.sqlAnalysis.executionEstimate.estimatedMs10m || 0);
                }
            });
        }
        if (elements.batchRuntimeEstimate) {
            elements.batchRuntimeEstimate.textContent = batch100k > 0 ? `~${formatMs(batch100k)} @100K | ~${formatMs(batch10m)} @10M` : '—';
        }

        renderPropertyFilters(data);
        renderEntries();
    }

    function renderPropertyFilters(data) {
        if (!data) return;
        const entries = data.entries || [];

        // 1. Status Counts
        const withIssues = entries.filter(e => e.issues && e.issues.length > 0).length;
        const clean = entries.filter(e => !e.issues || e.issues.length === 0).length;
        if (elements.countPropAll) elements.countPropAll.textContent = entries.length;
        if (elements.countPropIssues) elements.countPropIssues.textContent = withIssues;
        if (elements.countPropClean) elements.countPropClean.textContent = clean;

        // Collect all issues across all queries
        const allIssues = [];
        entries.forEach(e => {
            if (e.issues) {
                e.issues.forEach(i => allIssues.push({ ...i, entryKey: e.key, entrySection: e.section }));
            }
        });

        // 2. Rule Select Dropdown
        if (elements.propRuleSelectFilter) {
            const ruleMap = new Map();
            allIssues.forEach(i => {
                if (!ruleMap.has(i.ruleId)) {
                    ruleMap.set(i.ruleId, { ruleId: i.ruleId, title: i.title, count: 0, queryCount: new Set() });
                }
                const rec = ruleMap.get(i.ruleId);
                rec.count++;
                rec.queryCount.add(i.entryKey);
            });

            const sortedRules = Array.from(ruleMap.values()).sort((a, b) => b.count - a.count);
            elements.propRuleSelectFilter.replaceChildren();

            const allOpt = document.createElement('option');
            allOpt.value = 'ALL';
            allOpt.textContent = `All SQL Rules (${allIssues.length} findings across ${withIssues} queries)`;
            elements.propRuleSelectFilter.append(allOpt);

            for (const r of sortedRules) {
                const opt = document.createElement('option');
                opt.value = r.ruleId;
                opt.textContent = `${r.ruleId} · ${r.title} (${r.count} in ${r.queryCount.size} ${r.queryCount.size === 1 ? 'query' : 'queries'})`;
                elements.propRuleSelectFilter.append(opt);
            }

            elements.propRuleSelectFilter.value = activeRule;
        }

        // 3. Severity Filters
        if (elements.propSeverityFilters) {
            elements.propSeverityFilters.replaceChildren();
            const severities = ['ALL', 'CRITICAL', 'MAJOR', 'MINOR'];
            const sevCounts = data.summary && data.summary.severityCounts ? data.summary.severityCounts : {};

            severities.forEach(sev => {
                const count = sev === 'ALL' ? allIssues.length : sevCounts[sev] || 0;
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = `filter-chip${activeSeverity === sev ? ' active' : ''}`;
                btn.textContent = `${sev === 'ALL' ? 'All' : titleCase(sev)} (${count})`;
                btn.addEventListener('click', () => {
                    activeSeverity = sev;
                    renderPropertyFilters(currentResult);
                    renderEntries();
                });
                elements.propSeverityFilters.append(btn);
            });
        }

        // 4. Type Filters
        if (elements.propTypeFilters) {
            elements.propTypeFilters.replaceChildren();
            const typeCounts = {};
            allIssues.forEach(i => {
                const t = i.type || 'CODE_SMELL';
                typeCounts[t] = (typeCounts[t] || 0) + 1;
            });

            const types = ['ALL', ...Object.keys(typeCounts)];
            types.forEach(t => {
                const count = t === 'ALL' ? allIssues.length : typeCounts[t] || 0;
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = `filter-chip${activeType === t ? ' active' : ''}`;
                btn.textContent = `${t === 'ALL' ? 'All' : titleCase(t.replace('_', ' '))} (${count})`;
                btn.addEventListener('click', () => {
                    activeType = t;
                    renderPropertyFilters(currentResult);
                    renderEntries();
                });
                elements.propTypeFilters.append(btn);
            });
        }
    }

    function renderEntries() {
        if (!elements.entriesContainer) return;

        if (!currentResult || !currentResult.entries || currentResult.entries.length === 0) {
            elements.entriesContainer.innerHTML = `
                <div class="empty-results">
                    <h3>No SQL queries detected</h3>
                    <p>The analyzed property file does not contain recognized SQL queries.</p>
                </div>
            `;
            return;
        }

        // Filter entries
        const filtered = currentResult.entries.filter(entry => {
            // Status filter
            if (activeFilter === 'sql-issues' && entry.issues.length === 0) return false;
            if (activeFilter === 'sql-clean' && entry.issues.length > 0) return false;

            // Rule ID filter
            if (activeRule !== 'ALL') {
                const hasRule = entry.issues && entry.issues.some(i => i.ruleId === activeRule);
                if (!hasRule) return false;
            }

            // Severity filter
            if (activeSeverity !== 'ALL') {
                const hasSev = entry.issues && entry.issues.some(i => i.severity === activeSeverity);
                if (!hasSev) return false;
            }

            // Type filter
            if (activeType !== 'ALL') {
                const hasType = entry.issues && entry.issues.some(i => i.type === activeType);
                if (!hasType) return false;
            }

            // Search filter
            if (searchTerm) {
                const inKey = (entry.key || '').toLowerCase().includes(searchTerm);
                const inSec = entry.section && entry.section.toLowerCase().includes(searchTerm);
                const inVal = (entry.sqlText || entry.rawValue || '').toLowerCase().includes(searchTerm);
                const inIssues = entry.issues && entry.issues.some(i =>
                    (i.ruleId || '').toLowerCase().includes(searchTerm) ||
                    (i.title || '').toLowerCase().includes(searchTerm) ||
                    (i.message || '').toLowerCase().includes(searchTerm) ||
                    (i.recommendation || '').toLowerCase().includes(searchTerm) ||
                    String(i.propertiesFileLine || '').includes(searchTerm)
                );
                if (!inKey && !inSec && !inVal && !inIssues) return false;
            }

            return true;
        });

        // Update count & active tags
        const totalMatches = filtered.length;
        let totalMatchedFindings = 0;
        filtered.forEach(e => totalMatchedFindings += (e.issues ? e.issues.length : 0));

        if (elements.propFilterCountText) {
            elements.propFilterCountText.textContent = `Showing ${totalMatches} of ${currentResult.entries.length} queries (${totalMatchedFindings} findings)`;
        }

        const isFiltered = activeFilter !== 'all' || activeRule !== 'ALL' || activeSeverity !== 'ALL' || activeType !== 'ALL' || searchTerm;
        if (elements.resetPropFiltersBtn) {
            elements.resetPropFiltersBtn.classList.toggle('hidden', !isFiltered);
        }

        if (elements.propActiveFilterTags) {
            elements.propActiveFilterTags.replaceChildren();
            if (activeFilter !== 'all') {
                createPropTag(`Status: ${activeFilter === 'sql-issues' ? 'With Issues' : 'Clean'}`, () => {
                    activeFilter = 'all';
                    elements.filterPills.forEach(p => p.classList.toggle('active', p.getAttribute('data-filter') === 'all'));
                    renderEntries();
                });
            }
            if (activeRule !== 'ALL') {
                createPropTag(`Rule: ${activeRule}`, () => {
                    activeRule = 'ALL';
                    renderPropertyFilters(currentResult);
                    renderEntries();
                });
            }
            if (activeSeverity !== 'ALL') {
                createPropTag(`Severity: ${activeSeverity}`, () => {
                    activeSeverity = 'ALL';
                    renderPropertyFilters(currentResult);
                    renderEntries();
                });
            }
            if (activeType !== 'ALL') {
                createPropTag(`Type: ${activeType.replace('_', ' ')}`, () => {
                    activeType = 'ALL';
                    renderPropertyFilters(currentResult);
                    renderEntries();
                });
            }
            if (searchTerm) {
                createPropTag(`Search: "${searchTerm}"`, () => {
                    searchTerm = '';
                    if (elements.searchKey) elements.searchKey.value = '';
                    if (elements.clearPropSearchBtn) elements.clearPropSearchBtn.classList.add('hidden');
                    renderEntries();
                });
            }
        }

        if (viewMode === 'rules') {
            renderGroupedPropertyRules(filtered);
        } else {
            renderQueryCards(filtered);
        }
    }

    function createPropTag(label, onRemove) {
        const tag = document.createElement('span');
        tag.className = 'active-filter-tag';
        tag.innerHTML = `<span>${escapeHtml(label)}</span><span class="tag-remove" role="button" aria-label="Remove filter">×</span>`;
        tag.querySelector('.tag-remove').addEventListener('click', onRemove);
        elements.propActiveFilterTags.append(tag);
    }

    function renderQueryCards(filtered) {
        if (elements.propGroupedRulesContainer) elements.propGroupedRulesContainer.classList.add('hidden');
        elements.entriesContainer.classList.remove('hidden');
        elements.entriesContainer.innerHTML = '';

        if (filtered.length === 0) {
            elements.entriesContainer.innerHTML = `
                <div class="empty-results">
                    <h3>No matching queries found</h3>
                    <p>Try adjusting your search query or filter selection.</p>
                </div>
            `;
            return;
        }

        filtered.forEach(entry => {
            const card = createPropertyCard(entry);
            elements.entriesContainer.appendChild(card);
        });
    }

    function renderGroupedPropertyRules(filteredQueries) {
        elements.entriesContainer.classList.add('hidden');
        if (!elements.propGroupedRulesContainer) return;
        elements.propGroupedRulesContainer.classList.remove('hidden');
        elements.propGroupedRulesContainer.innerHTML = '';

        // Aggregate issues from filtered queries
        const groups = new Map();
        filteredQueries.forEach(query => {
            if (query.issues) {
                query.issues.forEach(issue => {
                    if (activeRule !== 'ALL' && issue.ruleId !== activeRule) return;
                    if (activeSeverity !== 'ALL' && issue.severity !== activeSeverity) return;
                    if (activeType !== 'ALL' && issue.type !== activeType) return;

                    if (!groups.has(issue.ruleId)) {
                        groups.set(issue.ruleId, {
                            ruleId: issue.ruleId,
                            title: issue.title,
                            severity: issue.severity,
                            type: issue.type || 'CODE_SMELL',
                            recommendation: issue.recommendation,
                            items: []
                        });
                    }
                    groups.get(issue.ruleId).items.push({
                        ...issue,
                        queryKey: query.key,
                        querySection: query.section,
                        sqlText: query.sqlText || query.rawValue
                    });
                });
            }
        });

        if (groups.size === 0) {
            elements.propGroupedRulesContainer.innerHTML = `
                <div class="empty-results">
                    <h3>No SQL rule violations found</h3>
                    <p>All filtered queries are clean or no findings match the current filter selection.</p>
                </div>
            `;
            return;
        }

        groups.forEach((group, ruleId) => {
            const isCollapsed = collapsedRules.has(ruleId);
            const card = document.createElement('article');
            card.className = `rule-group-card ${isCollapsed ? '' : 'open'}`;
            card.dataset.severity = group.severity;

            card.innerHTML = `
                <div class="rule-group-header" role="button" tabindex="0" aria-expanded="${!isCollapsed}">
                    <div class="rule-group-title-group">
                        <span class="badge severity-${group.severity.toLowerCase()}">${group.severity}</span>
                        <span class="line-badge">${escapeHtml(group.type.replace('_', ' '))}</span>
                        <code class="rule-group-rule-id">${escapeHtml(group.ruleId)}</code>
                        <span class="rule-group-title">${escapeHtml(group.title)}</span>
                        <span class="rule-group-count">${group.items.length} occurrence${group.items.length === 1 ? '' : 's'} across ${new Set(group.items.map(i => i.queryKey)).size} queries</span>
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
                                <div class="occurrence-meta" style="justify-content:space-between; flex-wrap:wrap;">
                                    <div>
                                        ${item.querySection ? `<span class="line-badge">${escapeHtml(item.querySection)}</span>` : ''}
                                        <strong style="color:var(--ink); font-family:monospace;">${escapeHtml(item.queryKey)}</strong>
                                        <span class="line-badge">Line ${item.propertiesFileLine}</span>
                                    </div>
                                    <span style="color:var(--ink); font-weight:600; font-size:0.83rem;">${escapeHtml(item.message)}</span>
                                </div>
                                <pre class="snippet" style="margin-top:6px; margin-bottom:0;"><code>${escapeHtml(item.sqlText || '')}</code></pre>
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

            elements.propGroupedRulesContainer.append(card);
        });
    }

    function createPropertyCard(entry) {
        const card = document.createElement('article');
        const hasIssues = entry.issues.length > 0;
        const hasCritical = entry.issues.some(i => i.severity === 'CRITICAL');

        card.className = `property-card ${hasCritical ? 'has-critical' : (hasIssues ? 'has-issues' : 'clean-sql')}`;

        // Header
        const header = document.createElement('div');
        header.className = 'card-header';

        const titleGroup = document.createElement('div');
        titleGroup.className = 'card-title-group';

        if (entry.section) {
            const secSpan = document.createElement('span');
            secSpan.className = 'line-badge';
            secSpan.textContent = entry.section;
            titleGroup.appendChild(secSpan);
        }

        const keySpan = document.createElement('span');
        keySpan.className = 'property-key';
        keySpan.textContent = entry.key;
        titleGroup.appendChild(keySpan);

        const lineSpan = document.createElement('span');
        lineSpan.className = 'line-badge';
        lineSpan.textContent = entry.startLine === entry.endLine ? `Line ${entry.startLine}` : `Lines ${entry.startLine}-${entry.endLine}`;
        titleGroup.appendChild(lineSpan);

        // Header Latency Badge
        if (entry.sqlAnalysis && entry.sqlAnalysis.executionEstimate) {
            const est = entry.sqlAnalysis.executionEstimate;
            const latencyBadge = document.createElement('span');
            latencyBadge.className = `latency-badge latency-${est.latencyTier ? est.latencyTier.toLowerCase() : 'fast'}`;
            latencyBadge.title = `Estimated execution latency across volumes: ~${formatMs(est.estimatedMs10k)} (<10K), ~${formatMs(est.estimatedMs100k)} (100K), ~${formatMs(est.estimatedMs1m)} (1M), ~${formatMs(est.estimatedMs10m)} (10M)`;
            latencyBadge.innerHTML = `⏱️ ~${formatMs(est.estimatedMs100k)} @100K | ~${formatMs(est.estimatedMs1m)} @1M | <span style="font-weight:800;">${est.latencyTier === 'CRITICAL_RISK' ? '⚠️' : '⚡'} ${formatMs(est.estimatedMs10m)} @10M</span>`;
            titleGroup.appendChild(latencyBadge);
        }

        const badgeGroup = document.createElement('div');
        badgeGroup.className = 'card-title-group';

        if (hasIssues) {
            const issueBadge = document.createElement('span');
            issueBadge.className = 'badge' + (hasCritical ? ' severity-critical' : ' severity-major');
            issueBadge.textContent = `${entry.issues.length} ISSUE${entry.issues.length === 1 ? '' : 'S'}`;
            badgeGroup.appendChild(issueBadge);
        } else {
            const cleanBadge = document.createElement('span');
            cleanBadge.className = 'badge badge-matched';
            cleanBadge.textContent = 'CLEAN SQL';
            badgeGroup.appendChild(cleanBadge);
        }

        header.appendChild(titleGroup);
        header.appendChild(badgeGroup);
        card.appendChild(header);

        // Body
        const body = document.createElement('div');
        body.className = 'card-body';

        // SQL Snippet
        const sqlText = entry.sqlText || entry.rawValue || '';
        const sqlSnippet = document.createElement('pre');
        sqlSnippet.className = 'sql-code-block';
        sqlSnippet.innerHTML = `<code>${escapeHtml(sqlText)}</code>`;
        body.appendChild(sqlSnippet);

        // Execution Time & Scalability Matrix
        if (entry.sqlAnalysis && entry.sqlAnalysis.executionEstimate) {
            const est = entry.sqlAnalysis.executionEstimate;
            const scalPanel = document.createElement('div');
            scalPanel.className = 'scalability-panel';
            scalPanel.innerHTML = `
                <div class="scalability-header">
                    <div>
                        <span class="scalability-title">⏱️ Data Volume Scalability & Execution Cost</span>
                        <p class="scalability-sub">Deterministic runtime projection across volume tiers based on AST analysis and join complexity.</p>
                    </div>
                    <span class="complexity-badge">${escapeHtml(est.complexityClass || 'O(log N)')}</span>
                </div>
                <div class="scalability-grid">
                    <div class="tier-card tier-fast">
                        <span class="tier-label">🟢 Small (< 10K)</span>
                        <span class="tier-time">${formatMs(est.estimatedMs10k)}</span>
                        <span class="tier-sub">Development / Test</span>
                    </div>
                    <div class="tier-card ${est.estimatedMs100k > 100 ? 'tier-moderate' : 'tier-fast'}">
                        <span class="tier-label">🟢 Medium (100K)</span>
                        <span class="tier-time">${formatMs(est.estimatedMs100k)}</span>
                        <span class="tier-sub">Standard Branch Load</span>
                    </div>
                    <div class="tier-card ${est.estimatedMs1m > 1000 ? 'tier-slow' : (est.estimatedMs1m > 200 ? 'tier-moderate' : 'tier-fast')}">
                        <span class="tier-label">🟡 Large (1M Rows)</span>
                        <span class="tier-time">${formatMs(est.estimatedMs1m)}</span>
                        <span class="tier-sub">Production Base</span>
                    </div>
                    <div class="tier-card ${est.estimatedMs10m > 4000 ? 'tier-critical' : (est.estimatedMs10m > 1500 ? 'tier-slow' : 'tier-moderate')}">
                        <span class="tier-label">🔴 Peak (10M+ Rows)</span>
                        <span class="tier-time">${formatMs(est.estimatedMs10m)}</span>
                        <span class="tier-sub">High Volume Peak</span>
                    </div>
                </div>
                ${est.bottlenecks && est.bottlenecks.length > 0 ? `
                    <div class="bottlenecks-box">
                        <strong>⚠️ Performance Bottlenecks & Complexity Drivers:</strong>
                        <ul class="bottlenecks-list">
                            ${est.bottlenecks.map(b => `<li>${escapeHtml(b)}</li>`).join('')}
                        </ul>
                    </div>
                ` : ''}
                ${est.optimizationPotential ? `
                    <div class="opt-advice-box">
                        <span>💡</span>
                        <div><strong>Optimization Potential:</strong> ${escapeHtml(est.optimizationPotential)}</div>
                    </div>
                ` : ''}
            `;
            body.appendChild(scalPanel);
        }

        // Issues Table
        if (entry.issues.length > 0) {
            const table = document.createElement('table');
            table.className = 'issues-table';
            table.innerHTML = `
                <thead>
                    <tr>
                        <th>Severity</th>
                        <th>Location</th>
                        <th>Rule</th>
                        <th>Finding & Actionable Recommendation</th>
                    </tr>
                </thead>
                <tbody>
                    ${entry.issues.map(issue => `
                        <tr>
                            <td><span class="badge severity-${issue.severity.toLowerCase()} clickable-badge" title="Filter by ${issue.severity} severity">${issue.severity}</span></td>
                            <td class="issue-loc">Line ${issue.propertiesFileLine}</td>
                            <td class="issue-rule"><span class="clickable-badge" title="Filter by rule ${issue.ruleId}">${escapeHtml(issue.ruleId)}</span></td>
                            <td>
                                <div class="issue-msg">${escapeHtml(issue.title)}</div>
                                <div class="issue-rec">${escapeHtml(issue.message)} — <em>${escapeHtml(issue.recommendation)}</em></div>
                            </td>
                        </tr>
                    `).join('')}
                </tbody>
            `;

            // Add click-to-filter handlers on table badges
            table.querySelectorAll('.issue-rule span').forEach(span => {
                span.addEventListener('click', () => {
                    activeRule = span.textContent.trim();
                    renderPropertyFilters(currentResult);
                    renderEntries();
                });
            });
            table.querySelectorAll('.badge.clickable-badge').forEach(badge => {
                badge.addEventListener('click', () => {
                    activeSeverity = badge.textContent.trim();
                    renderPropertyFilters(currentResult);
                    renderEntries();
                });
            });

            body.appendChild(table);
        } else {
            const cleanMsg = document.createElement('div');
            cleanMsg.className = 'clean-message';
            cleanMsg.innerHTML = `✓ SQL statement passed all static reliability, security, and performance rules without findings.`;
            body.appendChild(cleanMsg);
        }

        card.appendChild(body);
        return card;
    }

    function titleCase(val) {
        if (!val) return '';
        return String(val).charAt(0).toUpperCase() + String(val).slice(1).toLowerCase();
    }

    function renderHtmlTraceability(hc) {
        if (!elements.htmlTraceabilityCard) return;
        elements.htmlTraceabilityCard.classList.remove('hidden');

        if (hc.allCrossChecksPassed) {
            elements.htmlOverallBadge.className = 'overall-status-badge pass';
            elements.htmlOverallIcon.textContent = '✓';
            elements.htmlOverallText.textContent = 'ALL HTML TOKENS SYNCHRONIZED';
            elements.htmlCrossSub.textContent = `All ${hc.matchedCount} placeholders & grids in '${hc.htmlFileName || 'HTML'}' are 100% matched and bound to SQL query output columns.`;
        } else {
            const discrepancies = hc.missingInHtmlCount + hc.unmappedInPropertyCount + hc.sqlMismatchCount;
            elements.htmlOverallBadge.className = 'overall-status-badge fail';
            elements.htmlOverallIcon.textContent = '✗';
            elements.htmlOverallText.textContent = `${discrepancies} HTML DISCREPANCY/DISCREPANCIES DETECTED`;
            elements.htmlCrossSub.textContent = `Found ${hc.missingInHtmlCount} missing in HTML, ${hc.unmappedInPropertyCount} unmapped tags in HTML, and ${hc.sqlMismatchCount} query column mismatches.`;
        }

        // Metrics
        elements.htmlTotalCount.textContent = hc.totalElementsCount;
        elements.htmlMatchedCount.textContent = hc.matchedCount;
        elements.htmlMissingCount.textContent = hc.missingInHtmlCount;
        elements.htmlUnmappedCount.textContent = hc.unmappedInPropertyCount;

        // Filter Counts
        elements.countHtmlAll.textContent = hc.totalElementsCount;
        elements.countHtmlDiscrepancies.textContent = hc.missingInHtmlCount + hc.unmappedInPropertyCount + hc.sqlMismatchCount;
        elements.countHtmlMissing.textContent = hc.missingInHtmlCount;
        elements.countHtmlUnmapped.textContent = hc.unmappedInPropertyCount;
        elements.countHtmlMatched.textContent = hc.matchedCount;

        renderHtmlCrossCheckTable(hc.items);
    }

    function renderHtmlCrossCheckTable(items) {
        if (!elements.htmlCrossTableBody) return;
        elements.htmlCrossTableBody.innerHTML = '';

        if (!items || items.length === 0) {
            elements.htmlCrossTableBody.innerHTML = `<tr><td colspan="6" style="text-align:center; color:var(--muted); padding:20px;">No HTML elements cross-checked.</td></tr>`;
            return;
        }

        const filtered = items.filter(i => {
            if (activeHtmlFilter === 'discrepancies') return i.status !== 'MATCHED';
            if (activeHtmlFilter === 'missing_in_html') return i.status === 'MISSING_IN_HTML';
            if (activeHtmlFilter === 'unmapped') return i.status === 'UNMAPPED_IN_PROPERTY';
            if (activeHtmlFilter === 'matched') return i.status === 'MATCHED';
            return true;
        });

        if (filtered.length === 0) {
            elements.htmlCrossTableBody.innerHTML = `<tr><td colspan="6" style="text-align:center; color:var(--muted); padding:20px;">No items match this filter.</td></tr>`;
            return;
        }

        filtered.forEach(i => {
            const tr = document.createElement('tr');
            if (i.status !== 'MATCHED') {
                tr.className = 'map-row-fail';
            }

            let badgeClass = 'badge-matched';
            if (i.status === 'MISSING_IN_HTML') badgeClass = 'badge-missing-html';
            else if (i.status === 'UNMAPPED_IN_PROPERTY') badgeClass = 'badge-unmapped';
            else if (i.status === 'SQL_MISMATCH') badgeClass = 'badge-sql-mismatch';

            tr.innerHTML = `
                <td><span class="badge ${badgeClass}">${i.status}</span></td>
                <td><span class="line-badge">${escapeHtml(i.itemType)}</span></td>
                <td><code>${escapeHtml(i.htmlPlaceholder)}</code></td>
                <td>
                    <strong>${escapeHtml(i.propertySection)}</strong>
                    ${i.propertyKey && i.propertyKey !== '-' ? `<br><small style="color:var(--muted);">${escapeHtml(i.propertyKey)}</small>` : ''}
                </td>
                <td><code>${escapeHtml(i.sqlColumn)}</code></td>
                <td style="font-size:0.84rem; color:${i.status === 'MATCHED' ? '#15803d' : '#b91c1c'};">${escapeHtml(i.message)}</td>
            `;
            elements.htmlCrossTableBody.appendChild(tr);
        });
    }

    function renderTemplateValidation(tv) {
        elements.templateIntegrityCard.classList.remove('hidden');

        if (tv.allRulesSatisfied) {
            elements.templateIntegrityCard.className = 'template-panel';
            elements.templateOverallBadge.className = 'overall-status-badge pass';
            elements.templateOverallIcon.textContent = '✓';
            elements.templateOverallText.textContent = `ALL ${tv.rules ? tv.rules.length : 6} RULES SATISFIED`;
            elements.templateStatusSub.textContent = `Successfully verified ${tv.matchedMappingsCount}/${tv.totalMappingsCount} column mappings across all table and grid sections.`;
        } else {
            elements.templateIntegrityCard.className = 'template-panel has-failures';
            elements.templateOverallBadge.className = 'overall-status-badge fail';
            elements.templateOverallIcon.textContent = '✗';
            elements.templateOverallText.textContent = `${tv.failedMappingsCount > 0 ? tv.failedMappingsCount + ' MAPPING ERROR(S)' : 'INTEGRITY ERRORS DETECTED'}`;
            elements.templateStatusSub.textContent = `Detected issues between template configuration, query SELECT statements, and HTML template.`;
        }

        // Render Rule Cards
        elements.rulesListGrid.innerHTML = '';
        if (tv.rules && tv.rules.length > 0) {
            tv.rules.forEach(rule => {
                const card = document.createElement('div');
                const isPass = rule.status === 'PASSED';
                const isFail = rule.status === 'FAILED';
                card.className = `rule-card ${isPass ? 'rule-passed' : (isFail ? 'rule-failed' : 'rule-warning')}`;

                card.innerHTML = `
                    <div class="rule-top">
                        <span class="rule-title">Rule ${rule.ruleNumber} · ${escapeHtml(rule.ruleName)}</span>
                        <span class="rule-status-badge ${isPass ? 'pass' : (isFail ? 'fail' : 'warn')}">${rule.status}</span>
                    </div>
                    <p class="rule-msg">${escapeHtml(rule.message)}</p>
                    ${rule.details && rule.details.length > 0 ? `
                        <ul class="rule-details-list">
                            ${rule.details.map(d => `<li>${escapeHtml(d)}</li>`).join('')}
                        </ul>
                    ` : ''}
                `;
                elements.rulesListGrid.appendChild(card);
            });
        }

        // Counts
        elements.countMapAll.textContent = tv.totalMappingsCount;
        elements.countMapMatched.textContent = tv.matchedMappingsCount;
        elements.countMapFailed.textContent = tv.failedMappingsCount;

        renderMappingMatrix(tv.columnMappings);
    }

    function renderMappingMatrix(mappings) {
        if (!elements.mappingTableBody) return;
        elements.mappingTableBody.innerHTML = '';

        if (!mappings || mappings.length === 0) {
            elements.mappingTableBody.innerHTML = `<tr><td colspan="6" style="text-align:center; color:var(--muted); padding:20px;">No column mappings detected.</td></tr>`;
            return;
        }

        const filtered = mappings.filter(m => {
            if (activeMapFilter === 'failed') return !m.matched;
            if (activeMapFilter === 'matched') return m.matched;
            if (activeMapFilter === 'tables') return m.mappingType === 'TEMP_DB_COL_MAPPING';
            if (activeMapFilter === 'grids') return m.mappingType === 'GRID_COL_LBL';
            return true;
        });

        if (filtered.length === 0) {
            elements.mappingTableBody.innerHTML = `<tr><td colspan="6" style="text-align:center; color:var(--muted); padding:20px;">No mappings match this filter.</td></tr>`;
            return;
        }

        filtered.forEach(m => {
            const tr = document.createElement('tr');
            if (!m.matched) {
                tr.className = 'map-row-fail';
            }

            tr.innerHTML = `
                <td><strong>${escapeHtml(m.sectionName)}</strong></td>
                <td><span class="line-badge">${escapeHtml(m.mappingType)}</span></td>
                <td><code>${escapeHtml(m.tempColName)}</code></td>
                <td><code>${escapeHtml(m.dbColName)}</code></td>
                <td>
                    <span class="badge ${m.matched ? 'badge-matched' : 'badge-missing-html'}">
                        ${m.matched ? 'MATCHED' : 'UNMAPPED'}
                    </span>
                </td>
                <td>
                    <div style="font-size:0.83rem; ${m.matched ? 'color:#15803d;' : 'color:#b91c1c; font-weight:600;'}">${escapeHtml(m.message)}</div>
                    ${m.queryOutputColumns && m.queryOutputColumns.length > 0 ? `
                        <div style="font-size:0.75rem; color:var(--muted); margin-top:3px;">
                            SELECT outputs: [${m.queryOutputColumns.map(c => `<code>${escapeHtml(c)}</code>`).join(', ')}]
                        </div>
                    ` : ''}
                </td>
            `;
            elements.mappingTableBody.appendChild(tr);
        });
        card.appendChild(body);
        return card;
    }

    function formatMs(ms) {
        if (!ms && ms !== 0) return '0 ms';
        if (ms < 1000) return `${ms} ms`;
        return `${(ms / 1000).toFixed(1)} s`;
    }

    function exportJson() {
        if (!currentResult) return;
        const jsonStr = JSON.stringify(currentResult, null, 2);
        downloadBlob(jsonStr, `${currentResult.fileName || 'analysis'}-review.json`, 'application/json');
    }

    function exportCsv() {
        if (!currentResult || !currentResult.entries) return;
        const rows = [
            ['Property Key', 'Start Line', 'End Line', 'Section', 'Detection Confidence', 'Rule ID', 'Severity', 'Issue Line', 'Issue Title', 'Message', 'Recommendation']
        ];

        currentResult.entries.forEach(entry => {
            if (entry.issues.length === 0) {
                rows.push([entry.key, entry.startLine, entry.endLine, entry.section || '', entry.confidence, 'NONE', 'CLEAN', '', 'Clean SQL Query', 'No issues detected', '']);
            } else {
                entry.issues.forEach(issue => {
                    rows.push([
                        entry.key,
                        entry.startLine,
                        entry.endLine,
                        entry.section || '',
                        entry.confidence,
                        issue.ruleId,
                        issue.severity,
                        issue.propertiesFileLine,
                        issue.title,
                        issue.message,
                        issue.recommendation
                    ]);
                });
            }
        });

        const csvContent = rows.map(r => r.map(cell => `"${String(cell || '').replace(/"/g, '""')}"`).join(',')).join('\n');
        downloadBlob(csvContent, `${currentResult.fileName || 'analysis'}-review.csv`, 'text/csv;charset=utf-8;');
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

    function openRules() {
        window.open('../api/v1/rules', '_blank');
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
