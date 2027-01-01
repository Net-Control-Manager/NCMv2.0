/*
    MOCKUP-ONLY: stands in for Thymeleaf and the Java backend.
    Don't copy this file back into the NCM project.

    Usage:  <div data-include="fragments/whatever.html"></div>
    The placeholder is replaced by the file's contents (like th:replace).
    Includes can be nested, and <script> tags inside fragments will run.
    Paths are always relative to dashboard.html.
*/

async function fetchFragment(path) {
    // no-store: always pick up your latest edits
    const response = await fetch(path, {cache: 'no-store'});
    if (!response.ok) throw new Error(`${path} returned HTTP ${response.status}`);
    return response.text();
}

// Turns an HTML string into nodes, with nested includes already filled in
async function buildFragment(html) {
    const content = document.createRange().createContextualFragment(html);
    await loadIncludes(content);
    return content;
}

async function loadIncludes(root = document) {
    const placeholders = [...root.querySelectorAll('[data-include]')];
    await Promise.all(placeholders.map(async placeholder => {
        const path = placeholder.dataset.include;
        try {
            placeholder.replaceWith(await buildFragment(await fetchFragment(path)));
        } catch (error) {
            console.error('Error loading fragment:', error);
            placeholder.textContent = `Could not load ${path}`;
            placeholder.style.cssText = 'padding: 15px; color: #651313;';
        }
    }));
}

// Replaces everything inside a container with the given fragment file
async function loadInto(containerId, path) {
    const content = await buildFragment(await fetchFragment(path));
    document.getElementById(containerId).replaceChildren(content);
}

if (location.protocol === 'file:') {
    document.addEventListener('DOMContentLoaded', () => {
        document.body.insertAdjacentHTML('afterbegin',
            '<p style="padding: 20px; margin: 0; background: #651313; color: white;">' +
            'Browsers block loading fragments from file:// pages. ' +
            'Double-click start-mockup.bat instead.</p>');
    });
}

// Links to other NCM pages, empty links and form submits would leave or reload the mockup, so ignore them.
document.addEventListener('click', event => {
    const href = event.target.closest('a[href]')?.getAttribute('href');
    if (href === '' || href === '#' || href?.startsWith('/')) event.preventDefault();
});
document.addEventListener('submit', event => event.preventDefault());
