(function () {
    'use strict';

    const STORAGE_KEY = 'review_platform_theme';
    const DEFAULT_THEME = 'none';

    const THEMES = {
        'none': {
            name: 'No Theme (Classic)',
            icon: '⚪',
            dotColor: '#64748b',
            preview: ['#ffffff', '#64748b']
        },
        'apple-glass': {
            name: 'Liquid Glass',
            icon: '💧',
            dotColor: '#0071e3',
            preview: ['#f5f5f7', '#0071e3']
        },
        'emerald': {
            name: 'Emerald',
            icon: '💎',
            dotColor: '#005039',
            preview: ['#f3f7f4', '#005039']
        },
        'cyberpunk': {
            name: 'Cyberpunk Neon',
            icon: '⚡',
            dotColor: '#00f2fe',
            preview: ['#080b11', '#00f2fe']
        },
        'dracula': {
            name: 'Dracula Obsidian',
            icon: '🌌',
            dotColor: '#bd93f9',
            preview: ['#191a21', '#bd93f9']
        },
        'nordic': {
            name: 'Nordic Frost',
            icon: '🏔️',
            dotColor: '#0284c7',
            preview: ['#f8fafc', '#0284c7']
        },
        'sunset': {
            name: 'Sunset Amber',
            icon: '🌅',
            dotColor: '#d97706',
            preview: ['#fcf9f2', '#d97706']
        },
        'batman': {
            name: 'Batman (Dark Knight)',
            icon: '🦇',
            dotColor: '#f59e0b',
            preview: ['#090a0f', '#f59e0b']
        }
    };

    function getSavedTheme() {
        try {
            return localStorage.getItem(STORAGE_KEY) || DEFAULT_THEME;
        } catch (e) {
            return DEFAULT_THEME;
        }
    }

    function injectLiquidBackground() {
        if (document.querySelector('.liquid-bg-canvas')) return;
        const bg = document.createElement('div');
        bg.className = 'liquid-bg-canvas';
        bg.setAttribute('aria-hidden', 'true');
        bg.innerHTML = `
            <div class="liquid-orb orb-primary"></div>
            <div class="liquid-orb orb-secondary"></div>
            <div class="liquid-orb orb-tertiary"></div>
            <div class="liquid-mesh-overlay"></div>
        `;
        document.body.prepend(bg);
    }

    function applyTheme(themeKey, notifyChildrenOrParent = true) {
        if (!THEMES[themeKey]) {
            themeKey = DEFAULT_THEME;
        }

        document.documentElement.setAttribute('data-theme', themeKey);
        try {
            localStorage.setItem(STORAGE_KEY, themeKey);
        } catch (e) {}

        updateDropdownTrigger(themeKey);

        if (notifyChildrenOrParent) {
            // 1. Notify child iframes
            const iframes = document.querySelectorAll('iframe');
            iframes.forEach(iframe => {
                try {
                    iframe.contentWindow.postMessage({ type: 'SET_THEME', theme: themeKey }, '*');
                } catch (err) {}
            });

            // 2. Notify parent if inside iframe
            if (window.parent && window.parent !== window) {
                try {
                    window.parent.postMessage({ type: 'SET_THEME', theme: themeKey }, '*');
                } catch (err) {}
            }
        }
    }

    function updateDropdownTrigger(themeKey) {
        const trigger = document.getElementById('currentThemeTrigger');
        if (!trigger) return;

        const info = THEMES[themeKey] || THEMES[DEFAULT_THEME];
        trigger.innerHTML = `
            <span class="swatch-dot" style="background: ${info.dotColor};"></span>
            <span>${info.icon} ${info.name}</span>
            <span class="theme-caret">▾</span>
        `;

        // Update active class in menu
        const optBtns = document.querySelectorAll('.theme-opt-btn');
        optBtns.forEach(btn => {
            const btnTheme = btn.getAttribute('data-theme-key');
            btn.classList.toggle('active-theme', btnTheme === themeKey);
        });
    }

    function mountThemeSelector() {
        const mount = document.getElementById('themeSelectorMount');
        if (!mount) return;

        // If embedded inside an iframe (in main portal), do NOT show duplicate theme dropdown
        if (window.self !== window.top) {
            mount.style.display = 'none';
            return;
        }

        const current = getSavedTheme();

        mount.innerHTML = `
            <div class="theme-selector-container">
                <button id="currentThemeTrigger" class="theme-btn-trigger liquid-press" type="button" aria-haspopup="true" aria-expanded="false" title="Switch UI Theme">
                    <span class="swatch-dot" style="background: ${THEMES[current].dotColor};"></span>
                    <span>${THEMES[current].icon} ${THEMES[current].name}</span>
                    <span class="theme-caret">▾</span>
                </button>
                <div id="themeDropdownMenu" class="theme-dropdown-menu" role="menu">
                    ${Object.keys(THEMES).map(key => {
                        const t = THEMES[key];
                        return `
                            <button class="theme-opt-btn ${key === current ? 'active-theme' : ''}" type="button" data-theme-key="${key}">
                                <span class="theme-opt-name">${t.icon} ${t.name}</span>
                                <div class="theme-opt-preview">
                                    <span class="theme-opt-dot" style="background: ${t.preview[0]}; border: 1px solid rgba(0,0,0,0.15);"></span>
                                    <span class="theme-opt-dot" style="background: ${t.preview[1]};"></span>
                                </div>
                            </button>
                        `;
                    }).join('')}
                </div>
            </div>
        `;

        const trigger = document.getElementById('currentThemeTrigger');
        const menu = document.getElementById('themeDropdownMenu');

        if (trigger && menu) {
            trigger.addEventListener('click', (e) => {
                e.stopPropagation();
                const isExpanded = menu.classList.toggle('show');
                trigger.setAttribute('aria-expanded', isExpanded);
            });

            document.addEventListener('click', (e) => {
                if (!mount.contains(e.target)) {
                    menu.classList.remove('show');
                    trigger.setAttribute('aria-expanded', 'false');
                }
            });

            const optBtns = mount.querySelectorAll('.theme-opt-btn');
            optBtns.forEach(btn => {
                btn.addEventListener('click', (e) => {
                    e.stopPropagation();
                    const chosen = btn.getAttribute('data-theme-key');
                    applyTheme(chosen, true);
                    menu.classList.remove('show');
                    trigger.setAttribute('aria-expanded', 'false');
                });
            });
        }
    }

    // Initialize theme immediately on script execution
    const initialTheme = getSavedTheme();
    document.documentElement.setAttribute('data-theme', initialTheme);

    // Listen to incoming messages from portal/iframes
    window.addEventListener('message', (event) => {
        if (event.data && event.data.type === 'SET_THEME' && event.data.theme) {
            applyTheme(event.data.theme, false);
        }
    });

    document.addEventListener('DOMContentLoaded', () => {
        injectLiquidBackground();
        mountThemeSelector();
    });

    window.ReviewThemeManager = {
        applyTheme: applyTheme,
        getTheme: getSavedTheme,
        THEMES: THEMES
    };
})();
