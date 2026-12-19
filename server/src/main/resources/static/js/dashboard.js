// Panel sayfası: istatistikleri ve geçmişi API'den çekip ekrana basar.

if (!Api.getToken()) {
    location.href = "/login.html";
}

const DEVICE_ICONS = {
    WINDOWS: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M3 5.5 10.5 4.4v7.1H3zM11.5 4.3 21 3v8.5h-9.5zM3 12.5h7.5v7.1L3 18.5zM11.5 12.5H21V21l-9.5-1.3z"/></svg>',
    ANDROID: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="6" y="2" width="12" height="20" rx="2.5"/><path d="M11 18h2"/></svg>',
    OTHER: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8M12 16v4"/></svg>'
};
const PLATFORM_NAMES = { WINDOWS: "Windows", MAC: "Mac", LINUX: "Linux", ANDROID: "Android", OTHER: "Diğer" };

function durationText(ms) {
    const s = Math.round(ms / 1000);
    return s < 60 ? s + " sn" : Math.floor(s / 60) + " dk " + (s % 60) + " sn";
}

function renderStats(stats) {
    document.getElementById("t-freed").textContent = formatBytes(stats.totalFreedBytes);
    document.getElementById("t-deleted").textContent = formatNumber(stats.totalDeletedFiles);
    document.getElementById("t-scans").textContent = formatNumber(stats.totalScans);
    document.getElementById("t-devices").textContent = stats.devices.length;
    document.getElementById("t-freed-sub").textContent = stats.totalScans === 0
        ? "Henüz temizlik yapılmadı."
        : stats.devices.length + " cihazda, " + stats.totalScans + " temizlik sonunda.";

    const el = document.getElementById("devices");
    if (stats.devices.length === 0) {
        el.innerHTML = `
            <div class="empty">
                <h3>İlk taramanı yap</h3>
                <p>Bilgisayar ya da telefon uygulamasını indir, bu hesapla giriş yap ve kopyaları temizle.
                   Sonuç birkaç saniye içinde burada görünür.</p>
                <a class="btn btn-small" href="/#indir">Uygulamayı indir</a>
            </div>`;
        return;
    }
    const max = Math.max(1, ...stats.devices.map(d => d.freedBytes));
    el.innerHTML = stats.devices.map(d => `
        <div class="device">
            <div class="device-icon" aria-hidden="true">${DEVICE_ICONS[d.platform] || DEVICE_ICONS.OTHER}</div>
            <div>
                <div class="device-name">${escapeHtml(d.deviceName)}</div>
                <div class="device-meta">${PLATFORM_NAMES[d.platform] || d.platform}, ${d.scans} tarama, ${formatNumber(d.deletedFiles)} kopya silindi. Son tarama ${formatDate(d.lastScan)}</div>
                <div class="device-bar"><span style="width:${Math.max(3, d.freedBytes / max * 100)}%"></span></div>
            </div>
            <div class="device-amount">${formatBytes(d.freedBytes)}</div>
        </div>`).join("");
}

function renderHistory(reports) {
    const el = document.getElementById("history");
    if (reports.length === 0) {
        el.innerHTML = '<tr><td colspan="6" class="empty"><p>Temizlik yaptıkça her biri burada listelenecek.</p></td></tr>';
        return;
    }
    el.innerHTML = reports.map(r => `
        <tr>
            <td>${formatDate(r.createdAt)}</td>
            <td>${escapeHtml(r.deviceName)}</td>
            <td class="num hide-sm">${formatNumber(r.scannedFiles)}</td>
            <td class="num">${formatNumber(r.deletedFiles)}</td>
            <td class="num hide-sm">${durationText(r.durationMs)}</td>
            <td class="num"><strong>${formatBytes(r.freedBytes)}</strong></td>
        </tr>`).join("");
}

async function load(silent) {
    document.getElementById("title").textContent = "Merhaba " + (Api.getUsername() || "");
    try {
        const [stats, reports] = await Promise.all([
            Api.request("GET", "/api/stats"),
            Api.request("GET", "/api/reports")
        ]);
        renderStats(stats);
        renderHistory(reports);
    } catch (e) {
        if (!Api.getToken()) {
            location.href = "/login.html";
        } else if (!silent) {
            alert(e.message);
        }
    }
}

// Eski hesaplarda e-posta yok: şifre sıfırlanabilsin diye eklemeyi öner
async function checkEmail() {
    try {
        const me = await Api.request("GET", "/api/me");
        document.getElementById("email-box").hidden = !!me.email;
    } catch (e) { /* oturum yoksa load() zaten giriş sayfasına yollar */ }
}

document.getElementById("email-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const err = document.getElementById("email-error");
    const btn = document.getElementById("email-save");
    const email = document.getElementById("email").value.trim();
    err.textContent = "";
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) { err.textContent = "Geçerli bir e-posta adresi yaz."; return; }
    btn.disabled = true;
    try {
        await Api.request("PUT", "/api/me/email", { email });
        document.getElementById("email-box").hidden = true;
    } catch (ex) {
        err.textContent = ex.message;
    } finally {
        btn.disabled = false;
    }
});

document.getElementById("logout").addEventListener("click", async (e) => {
    e.preventDefault();
    try { await Api.request("POST", "/api/auth/logout"); } catch (ex) { /* yine de çık */ }
    Api.clearSession();
    location.href = "/";
});

load(false);
checkEmail();
// Sunumda canlı görünsün: uygulamadan rapor gelince panel 10 saniyede bir kendini yeniler
setInterval(() => load(true), 10000);
