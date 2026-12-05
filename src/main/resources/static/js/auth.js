// auth.js — who is logged in, page guards, navigation bar and footer.

const APP_NAME = 'NovaCare Hospitals';

function saveSession(loginResponse) {
    localStorage.setItem(TOKEN_KEY, loginResponse.accessToken);
    localStorage.setItem(USER_KEY, JSON.stringify({
        userId: loginResponse.userId,
        email: loginResponse.email,
        role: loginResponse.role
    }));
}

function getUser() {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
}

function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
}

function logout() {
    clearSession();
    window.location.href = '/login.html';
}

function homeFor(role) {
    if (role === 'PATIENT') return '/patient/appointments.html';
    if (role === 'DOCTOR') return '/doctor/appointments.html';
    if (role === 'ADMIN') return '/admin/dashboard.html';
    return '/';
}

// Use at the top of a protected page. It only improves the experience —
// the SERVER still checks the token and role on every API call.
function requireRole(role) {
    const user = getUser();
    if (!user) {
        window.location.href = '/login.html?next=' + encodeURIComponent(window.location.pathname + window.location.search);
        return null;
    }
    if (role && user.role !== role) {
        window.location.href = homeFor(user.role);
        return null;
    }
    return user;
}

function renderNav() {
    const nav = document.getElementById('nav');
    if (!nav) return;
    const user = getUser();
    const links = [['/', 'Home'], ['/doctors.html', 'Find doctors']];
    if (user && user.role === 'PATIENT') {
        links.push(['/patient/appointments.html', 'My appointments'], ['/notifications.html', 'Notifications']);
    } else if (user && user.role === 'DOCTOR') {
        links.push(['/doctor/appointments.html', 'My appointments'], ['/doctor/schedule.html', 'My schedule'],
                   ['/notifications.html', 'Notifications']);
    } else if (user && user.role === 'ADMIN') {
        links.push(['/admin/dashboard.html', 'Reports'], ['/admin/doctors.html', 'Doctors'],
                   ['/notifications.html', 'Notifications']);
    }

    const current = window.location.pathname;
    let html = '<a class="brand" href="/"><span class="logo">✚</span>' + APP_NAME + '</a>';
    html += links.map(([href, label]) =>
        '<a class="nav-link' + (href === current ? ' active' : '') + '" href="' + href + '">' + label + '</a>'
    ).join('');
    html += '<span class="spacer"></span>';
    if (user) {
        html += '<span class="nav-user">' + escapeHtml(user.email) + ' · ' + user.role.toLowerCase() + '</span>';
        html += '<button type="button" class="secondary" onclick="logout()">Log out</button>';
    } else {
        html += '<a class="nav-link" href="/login.html">Log in</a>';
        html += '<a href="/register.html"><button type="button">Register</button></a>';
    }
    nav.innerHTML = html;
}

function renderFooter() {
    const footer = document.createElement('footer');
    footer.className = 'footer';
    footer.innerHTML =
        '<div><strong><span class="logo">✚</span>' + APP_NAME + '</strong>' +
        '<p class="muted">Book appointments with trusted specialists — online, in minutes.</p></div>' +
        '<div class="muted">Emergency: 108 · Helpline: 1800-000-0000<br>' +
        'A fictional hospital built as a student project (Java Full Stack).</div>';
    document.body.appendChild(footer);
}

document.addEventListener('DOMContentLoaded', function () {
    renderNav();
    renderFooter();
});