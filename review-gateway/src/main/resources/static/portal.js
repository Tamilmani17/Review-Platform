const tabs = Array.from(document.querySelectorAll('.tab'));
const panels = Array.from(document.querySelectorAll('.module'));

tabs.forEach(tab => tab.addEventListener('click', () => {
    const module = tab.dataset.module;
    tabs.forEach(item => item.classList.toggle('active', item === tab));
    panels.forEach(panel => {
        const active = panel.dataset.panel === module;
        panel.hidden = !active;
        panel.classList.toggle('active', active);
    });
}));
