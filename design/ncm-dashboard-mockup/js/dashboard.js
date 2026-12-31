// Dashboard behaviour. Mirrors the inline <script> in the Thymeleaf dashboard.html,
// but loads fragment files instead of calling /net/{id}/loadModal and /loadFragment.

function showModal(modal) {
    loadInto('modals', `fragments/dashboard/${modal}Modal.html`)
        .then(() => document.getElementById(modal + 'Modal').showModal())
        .catch(error => console.error('Error loading modal:', error));
}

function loadDataPanelFragment(fragment) {
    loadInto('dataPanels', `fragments/dashboard/${fragment}.html`)
        .then(() => {
            if (fragment === 'stations') {
                setupStationTable();
            } else if (fragment === 'timeline') {
                setupTimelineTable();
            } else if (fragment === 'map') {
                setupMap();
            }
        })
        .catch(error => console.error('Error loading panel:', error));
}

function setupStationTable() {
    let table = new DataTable('#stations');
}

function setupTimelineTable() {
    $('#timeline').DataTable({
        ordering: false,
        pageLength: -1,
        lengthMenu: [25, 50, 100, {label: 'All', value: -1}]
    })
}

function setupMap() {
    const map = L.map('map').setView([39.0997, -94.5786], 12); // Kansas City :)

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; OpenStreetMap contributors'
    }).addTo(map);
}

// The real page syncs with worldtimeapi.org; the mockup just uses this computer's clock.
function startClock() {
    const pad = n => String(n).padStart(2, '0');

    function update() {
        const now = new Date();
        $('#localTime').text(`${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`);
        $('#utcTime').text(`${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`);
    }

    update();
    setInterval(update, 1000);
}

$(document).ready(async function () {
    startClock();
    await loadIncludes();
    setupStationTable();

    // The real page shows this to visitors without a session. Here: dashboard.html?welcome
    if (new URLSearchParams(location.search).has('welcome')) {
        document.getElementById('welcomeModal').showModal();
    }
});
