// Sitenin tüm sayfalarında kullanılan ortak yardımcılar.
// Token tarayıcının localStorage'ında tutulur ve her istekte gönderilir.

const Api = {
    tokenKey: "dfc_token",
    userKey: "dfc_user",

    getToken() {
        try { return localStorage.getItem(this.tokenKey); } catch (e) { return null; }
    },

    getUsername() {
        try { return localStorage.getItem(this.userKey); } catch (e) { return null; }
    },

    saveSession(data) {
        try {
            localStorage.setItem(this.tokenKey, data.token);
            localStorage.setItem(this.userKey, data.username);
        } catch (e) { /* tarayıcı izin vermediyse oturum sadece bu sayfada kalır */ }
    },

    clearSession() {
        try {
            localStorage.removeItem(this.tokenKey);
            localStorage.removeItem(this.userKey);
        } catch (e) { }
    },

    async request(method, path, body) {
        const headers = { "Accept": "application/json" };
        const token = this.getToken();
        if (token) headers["Authorization"] = "Bearer " + token;
        if (body !== undefined) headers["Content-Type"] = "application/json";

        const res = await fetch(path, {
            method,
            headers,
            body: body !== undefined ? JSON.stringify(body) : undefined
        });

        if (res.status === 401 && path !== "/api/auth/login") {
            this.clearSession();
        }
        const text = await res.text();
        const data = text ? JSON.parse(text) : null;
        if (!res.ok) {
            throw new Error((data && data.error) || ("Hata: " + res.status));
        }
        return data;
    }
};

function formatBytes(bytes) {
    if (bytes < 1024) return bytes + " B";
    const units = ["KB", "MB", "GB", "TB"];
    let value = bytes, i = -1;
    while (value >= 1024 && i < units.length - 1) { value /= 1024; i++; }
    return value.toFixed(1).replace(".", ",") + " " + units[i];
}

function formatDate(iso) {
    return new Date(iso).toLocaleString("tr-TR", {
        day: "numeric", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit"
    });
}

function formatNumber(n) {
    return Number(n).toLocaleString("tr-TR");
}

function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

// Menüdeki giriş/panel bağlantılarını oturuma göre göster
function renderNav() {
    const el = document.getElementById("nav-links");
    if (!el) return;
    if (Api.getToken()) {
        el.innerHTML = '<a href="/#indir" class="hide-sm">İndir</a>'
            + '<a href="/dashboard.html" class="nav-cta">Panelim</a>';
    } else {
        el.innerHTML = '<a href="/#indir" class="hide-sm">İndir</a><a href="/login.html">Giriş yap</a>'
            + '<a href="/register.html" class="nav-cta">Kayıt ol</a>';
    }
}

document.addEventListener("DOMContentLoaded", renderNav);
