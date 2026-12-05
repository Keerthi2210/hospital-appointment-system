// api.js — the ONLY place that talks to the backend.
// Pages call api(...) instead of fetch(...), so the token, JSON handling
// and error messages work the same way on every page.

const TOKEN_KEY = 'hams_token';
const USER_KEY = 'hams_user';

async function api(path, options = {}) {
    const method = options.method || 'GET';
    const headers = {};
    let body;
    if (options.body !== undefined) {
        headers['Content-Type'] = 'application/json';
        body = JSON.stringify(options.body);
    }
    const token = localStorage.getItem(TOKEN_KEY);
    if (token) {
        headers['Authorization'] = 'Bearer ' + token;
    }

    const response = await fetch(path, { method, headers, body });

    // Token expired or invalid: forget it and send the user to log in again
    if (response.status === 401 && token) {
        clearSession();
        window.location.href = '/login.html?expired=1';
        throw new Error('Your session has expired. Please log in again.');
    }
    if (response.status === 204) {
        return null;
    }

    const text = await response.text();
    let data = null;
    if (text) {
        try { data = JSON.parse(text); } catch (e) { data = null; }
    }

    if (!response.ok) {
        const error = new Error((data && data.message) || defaultErrorMessage(response.status));
        error.status = response.status;
        error.fieldErrors = (data && data.fieldErrors) || {};
        throw error;
    }
    return data;
}

function defaultErrorMessage(status) {
    if (status === 401) return 'Please log in to continue.';
    if (status === 403) return 'You are not allowed to do this.';
    if (status === 404) return 'Not found.';
    return 'Something went wrong (' + status + '). Please try again.';
}

// Turns an error into readable text, including validation field errors
function errorText(error) {
    const details = Object.values(error.fieldErrors || {});
    return details.length ? details.join(' • ') : error.message;
}

function showMessage(elementId, text, type) {
    const el = document.getElementById(elementId);
    if (!el) return;
    el.textContent = text || '';
    el.className = 'message ' + (type || 'error');
    el.hidden = !text;
}

// Prevents XSS: user-entered text is shown as text, never run as HTML/JS
function escapeHtml(value) {
    return String(value ?? '')
        .replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;').replaceAll("'", '&#39;');
}

function hhmm(time) {
    return time ? String(time).substring(0, 5) : '';
}

// Today's date as YYYY-MM-DD in the user's LOCAL time zone.
// (toISOString() would use UTC — before 5:30 am in India that gives yesterday's date.)
function localIsoDate(date) {
    const d = date || new Date();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return d.getFullYear() + '-' + month + '-' + day;
}

function queryParam(name) {
    return new URLSearchParams(window.location.search).get(name);
}
// "Dr. Meera Iyer" -> "MI"
function initials(name) {
    return String(name || '').replace(/^Dr\.?\s*/i, '').split(/\s+/).filter(Boolean)
        .slice(0, 2).map(word => word[0].toUpperCase()).join('');
}

// "2026-12-14" -> "Mon, 14 Dec"
function niceDate(isoDate) {
    return new Date(isoDate + 'T00:00:00').toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short' });
}

// Turns a /next-available response into a coloured label
function availabilityHtml(next) {
    if (!next || !next.date) {
        return '<span class="availability none">No availability in the next 30 days</span>';
    }
    if (next.today) {
        return '<span class="availability today">● Available today · ' + next.freeSlots + ' slots left</span>';
    }
    return '<span class="availability later">Next available: ' + niceDate(next.date) + '</span>';
}