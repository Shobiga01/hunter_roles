const HunterApp = (() => {
    const TOKEN_KEY = "hunter_token";
    const WS_KEY = "hunter_workspace_id";
    const ICP_KEY = "hunter_icp_id";
    const ACTIVE_ROLE_KEY = "hunter_active_role_id";
    const SIDEBAR_KEY = "hunter_sidebar_collapsed";

    let currentUser = null;

    function getToken() {
        return sessionStorage.getItem(TOKEN_KEY);
    }

    function setToken(token) {
        sessionStorage.setItem(TOKEN_KEY, token);
    }

    function clearSession() {
        sessionStorage.removeItem(TOKEN_KEY);
        sessionStorage.removeItem(WS_KEY);
        sessionStorage.removeItem(ICP_KEY);
        sessionStorage.removeItem(ACTIVE_ROLE_KEY);
    }

    function showToast(message, isError = false) {
        let el = document.getElementById("toast");
        if (!el) {
            el = document.createElement("div");
            el.id = "toast";
            document.body.appendChild(el);
        }
        el.textContent = message;
        el.className = "toast" + (isError ? " error" : "");
        clearTimeout(el._timer);
        el._timer = setTimeout(() => {
            el.className = "toast hidden";
        }, 3200);
    }

    function showAlert(id, message, isOk = false) {
        const box = document.getElementById(id);
        if (!box) return;
        if (!message) {
            box.className = "alert hidden";
            box.textContent = "";
            return;
        }
        box.className = "alert " + (isOk ? "alert-ok" : "alert-error");
        box.textContent = message;
    }

    function setLoading(btn, loading, label) {
        if (!btn) return;
        if (loading) {
            btn.dataset.prevHtml = btn.innerHTML;
            btn.disabled = true;
            btn.innerHTML = `<span class="spinner"></span><span>${escapeHtml(label || "Working...")}</span>`;
        } else {
            btn.disabled = false;
            if (btn.dataset.prevHtml) {
                btn.innerHTML = btn.dataset.prevHtml;
            }
        }
    }

    function initPasswordToggles() {
        document.querySelectorAll("[data-toggle-pw]").forEach((btn) => {
            btn.onclick = () => {
                const input = document.getElementById(btn.dataset.togglePw);
                if (!input) return;
                const show = input.type === "password";
                input.type = show ? "text" : "password";
                btn.innerHTML = show
                    ? `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                           <path d="M17.94 17.94A10.94 10.94 0 0 1 12 19c-7 0-10-7-10-7a18.5 18.5 0 0 1 5.06-5.94"></path>
                           <path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 10 7 10 7a18.5 18.5 0 0 1-2.16 3.19"></path>
                           <line x1="2" y1="2" x2="22" y2="22"></line>
                       </svg>`
                    : `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                           <path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"></path>
                           <circle cx="12" cy="12" r="3"></circle>
                       </svg>`;
            };
        });
    }

    async function api(path, options = {}) {
        const headers = { ...(options.headers || {}) };
        if (options.body && !headers["Content-Type"]) {
            headers["Content-Type"] = "application/json";
        }
        const token = getToken();
        if (token) {
            headers["Authorization"] = "Bearer " + token;
        }
        const activeRoleId = sessionStorage.getItem(ACTIVE_ROLE_KEY);
        if (activeRoleId && !headers["X-Active-Role"]) {
            headers["X-Active-Role"] = activeRoleId;
        }

        const res = await fetch(path, { ...options, headers });
        if (res.status === 204) return null;

        const text = await res.text();
        let data = null;
        try {
            data = text ? JSON.parse(text) : null;
        } catch {
            data = null;
        }

        if (!res.ok) {
            if (res.status === 401 && !path.startsWith("/auth/login") && !path.startsWith("/auth/register")) {
                clearSession();
                window.location.href = "/index.html";
                throw new Error("Session expired");
            }
            const msg = (data && (data.detail || data.message || data.title)) || `Request failed (${res.status})`;
            throw new Error(msg);
        }
        return data;
    }

    function hasPerm(resource, action) {
        if (!currentUser) return false;
        if (currentUser.admin) return true;
        const key = `${resource}:${action}`.toUpperCase();
        return Array.isArray(currentUser.permissions) && currentUser.permissions.includes(key);
    }

    function escapeHtml(str) {
        if (str === null || str === undefined) return "";
        return String(str)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    async function requireAuth(activeNav) {
        if (!getToken()) {
            window.location.href = "/index.html";
            return null;
        }
        try {
            currentUser = await api("/auth/me");
        } catch {
            clearSession();
            window.location.href = "/index.html";
            return null;
        }
        if (sessionStorage.getItem(SIDEBAR_KEY) === "1") {
            document.body.classList.add("sidebar-collapsed");
        }
        renderSidebar(activeNav);
        renderTopbar(activeNav);
        return currentUser;
    }

    function navIcon(id) {
        if (id === "workspaces") {
            return `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7" rx="1"></rect><rect x="14" y="3" width="7" height="7" rx="1"></rect><rect x="14" y="14" width="7" height="7" rx="1"></rect><rect x="3" y="14" width="7" height="7" rx="1"></rect></svg>`;
        }
        if (id === "icps") {
            return `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"></circle><circle cx="12" cy="12" r="4"></circle></svg>`;
        }
        if (id === "prospects") {
            return `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path><circle cx="9" cy="7" r="4"></circle><path d="M22 21v-2a4 4 0 0 0-3-3.87"></path><path d="M16 3.13a4 4 0 0 1 0 7.75"></path></svg>`;
        }
        return `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"></path></svg>`;
    }

    function renderSidebar(activeNav) {
        const host = document.getElementById("sidebar");
        if (!host || !currentUser) return;

        const navItems = [];
        if (currentUser.admin) {
            navItems.push({ id: "workspaces", label: "Workspaces", href: "/workspaces.html" });
        }
        navItems.push({ id: "icps", label: "ICP Directory", href: "/icps.html" });
        navItems.push({ id: "prospects", label: "Prospects", href: "/prospects.html" });
        if (currentUser.admin) {
            navItems.push({ id: "permissions", label: "Permissions", href: "/permissions.html" });
        }

        const linksHtml = navItems
            .map(
                (item) =>
                    `<a class="nav-link ${item.id === activeNav ? "active" : ""}" href="${item.href}" title="${item.label}">
                        ${navIcon(item.id)}
                        <span class="nav-text">${item.label}</span>
                    </a>`
            )
            .join("");

        host.innerHTML = `
            <div class="sidebar-top">
                <div class="sidebar-brand-row">
                    <div class="brand-mark">
                        <span class="brand-badge">
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2">
                                <circle cx="12" cy="12" r="9"></circle>
                                <circle cx="12" cy="12" r="3"></circle>
                            </svg>
                        </span>
                        <span class="brand-text">Hunter</span>
                    </div>
                    <button type="button" class="sidebar-toggle" id="sidebarToggleBtn" aria-label="Toggle sidebar">
                        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <line x1="3" y1="6" x2="21" y2="6"></line>
                            <line x1="3" y1="12" x2="21" y2="12"></line>
                            <line x1="3" y1="18" x2="21" y2="18"></line>
                        </svg>
                    </button>
                </div>
                <nav class="nav-links">${linksHtml}</nav>
            </div>
            <div class="sidebar-foot">
                <span class="sidebar-foot-text">Hunter B2B Workspace</span>
            </div>
        `;

        document.getElementById("sidebarToggleBtn").onclick = () => {
            document.body.classList.toggle("sidebar-collapsed");
            const collapsed = document.body.classList.contains("sidebar-collapsed");
            sessionStorage.setItem(SIDEBAR_KEY, collapsed ? "1" : "0");
        };
    }

    function renderTopbar(activeNav) {
        const host = document.getElementById("topbar");
        if (!host || !currentUser) return;

        const titles = {
            workspaces: "Workspaces Overview",
            icps: "ICP Directory",
            prospects: "Prospects Ledger",
            permissions: "Roles & Permissions"
        };

        host.innerHTML = `
            <div class="topbar-left">
                <span class="topbar-title">${titles[activeNav] || "Hunter"}</span>
            </div>
            <div class="topbar-right">
                <div class="user-chip">
                    <span>${escapeHtml(currentUser.name)}</span>
                    <span class="role-pill ${currentUser.admin ? "admin" : "user"}">${escapeHtml(currentUser.activeRoleName || currentUser.role)}</span>
                </div>
                <button class="btn btn-sm" id="logoutBtn">Sign out</button>
            </div>
        `;
        document.getElementById("logoutBtn").addEventListener("click", () => {
            clearSession();
            window.location.href = "/index.html";
        });
    }

    function getActiveWorkspaceId() {
        const stored = sessionStorage.getItem(WS_KEY);
        if (currentUser && !currentUser.admin) {
            return currentUser.companyId;
        }
        return stored ? Number(stored) : null;
    }

    function formatRoleLabel(name) {
        return String(name || "")
            .toLowerCase()
            .split("_")
            .map((w) => (w ? w[0].toUpperCase() + w.slice(1) : ""))
            .join(" ");
    }

    function showRoleChoice(me) {
        document.getElementById("loginCard").classList.add("hidden");
        const card = document.getElementById("roleChoiceCard");
        const list = document.getElementById("roleChoiceList");
        list.innerHTML = me.roles
            .map(
                (r) =>
                    `<button type="button" class="btn btn-primary btn-full" data-choose-role="${r.id}">Continue as ${escapeHtml(formatRoleLabel(r.name))}</button>`
            )
            .join("");

        list.querySelectorAll("[data-choose-role]").forEach((btn) => {
            btn.onclick = () => {
                sessionStorage.setItem(ACTIVE_ROLE_KEY, btn.dataset.chooseRole);
                window.location.href = "/icps.html";
            };
        });

        document.getElementById("switchAccountLink").onclick = (e) => {
            e.preventDefault();
            clearSession();
            card.classList.add("hidden");
            document.getElementById("loginCard").classList.remove("hidden");
        };

        card.classList.remove("hidden");
    }

    /* ---------- 1. Login Page ---------- */
    function initLogin() {
        initPasswordToggles();
        if (getToken()) {
            api("/auth/me")
                .then((me) => {
                    if (me.admin) {
                        window.location.href = "/workspaces.html";
                    } else if (sessionStorage.getItem(ACTIVE_ROLE_KEY) || !me.roles || me.roles.length <= 1) {
                        window.location.href = "/icps.html";
                    } else {
                        showRoleChoice(me);
                    }
                })
                .catch(() => clearSession());
        }
        const form = document.getElementById("loginForm");
        const submitBtn = document.getElementById("loginSubmitBtn");
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            showAlert("loginAlert", "");
            sessionStorage.removeItem(ACTIVE_ROLE_KEY);
            const email = document.getElementById("email").value.trim();
            const password = document.getElementById("password").value;
            setLoading(submitBtn, true, "Signing in...");
            try {
                const res = await api("/auth/login", {
                    method: "POST",
                    body: JSON.stringify({ email, password })
                });
                setToken(res.accessToken);
                const me = await api("/auth/me");
                if (!me.admin && me.companyId) {
                    sessionStorage.setItem(WS_KEY, String(me.companyId));
                }
                if (me.admin) {
                    window.location.href = "/workspaces.html";
                } else if (me.roles && me.roles.length > 1) {
                    setLoading(submitBtn, false);
                    showRoleChoice(me);
                } else {
                    if (me.activeRoleId) {
                        sessionStorage.setItem(ACTIVE_ROLE_KEY, String(me.activeRoleId));
                    }
                    window.location.href = "/icps.html";
                }
            } catch (err) {
                showAlert("loginAlert", err.message);
                setLoading(submitBtn, false);
            }
        });
    }

    /* ---------- 2. Register Page ---------- */
    function initRegister() {
        initPasswordToggles();
        const form = document.getElementById("registerForm");
        const submitBtn = document.getElementById("registerSubmitBtn");
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            showAlert("registerAlert", "");
            const payload = {
                name: document.getElementById("name").value.trim(),
                email: document.getElementById("email").value.trim(),
                password: document.getElementById("password").value,
                companyName: document.getElementById("companyName").value.trim(),
                companyDomain: document.getElementById("companyDomain").value.trim()
            };
            setLoading(submitBtn, true, "Creating workspace...");
            try {
                await api("/auth/register", {
                    method: "POST",
                    body: JSON.stringify(payload)
                });
                showAlert("registerAlert", "Workspace registered! Redirecting to sign in...", true);
                setTimeout(() => {
                    window.location.href = "/index.html";
                }, 1100);
            } catch (err) {
                showAlert("registerAlert", err.message);
                setLoading(submitBtn, false);
            }
        });
    }

    /* ---------- 3. Admin Workspaces Page ---------- */
    async function initWorkspaces() {
        const me = await requireAuth("workspaces");
        if (!me) return;
        if (!me.admin) {
            window.location.href = "/icps.html";
            return;
        }

        const grid = document.getElementById("wsGrid");
        const stats = document.getElementById("wsStats");
        grid.innerHTML = `<div class="empty-state"><span class="spinner dark"></span> Loading workspaces...</div>`;
        try {
            const list = await api("/workspaces");
            if (stats) {
                stats.innerHTML = `
                    <div class="stat-card"><div class="stat-label">Total Workspaces</div><div class="stat-value">${list.length}</div></div>
                    <div class="stat-card"><div class="stat-label">Active Role</div><div class="stat-value">${escapeHtml(me.role)}</div></div>
                    <div class="stat-card"><div class="stat-label">Access Scope</div><div class="stat-value">All Companies</div></div>
                `;
            }
            if (!list.length) {
                grid.innerHTML = `<div class="empty-state">No workspaces found.</div>`;
                return;
            }
            grid.innerHTML = list
                .map(
                    (ws) => `
                <div class="ws-card">
                    <div>
                        <div class="ws-card-top">
                            <h3>${escapeHtml(ws.name)}</h3>
                            <span class="chip-pill chip-indigo mono">#${ws.id}</span>
                        </div>
                        <div class="ws-domain">${escapeHtml(ws.domain)}</div>
                    </div>
                    <div class="actions-cell">
                        <button class="btn btn-primary btn-sm" onclick="HunterApp.openWorkspace(${ws.id}, 'icps')">Open ICPs</button>
                        <button class="btn btn-sm" onclick="HunterApp.openWorkspace(${ws.id}, 'prospects')">Prospects</button>
                    </div>
                </div>`
                )
                .join("");
        } catch (err) {
            showAlert("wsAlert", err.message);
        }
    }

    function openWorkspace(wsId, target) {
        sessionStorage.setItem(WS_KEY, String(wsId));
        sessionStorage.removeItem(ICP_KEY);
        window.location.href = target === "prospects" ? "/prospects.html" : "/icps.html";
    }

    /* ---------- 4. ICP Page ---------- */
    async function initIcps() {
        const me = await requireAuth("icps");
        if (!me) return;

        let workspaceId = getActiveWorkspaceId();
        if (!workspaceId && me.admin) {
            const list = await api("/workspaces");
            if (list.length) {
                workspaceId = list[0].id;
                sessionStorage.setItem(WS_KEY, String(workspaceId));
            }
        }
        if (!workspaceId) {
            showAlert("icpAlert", "No workspace assigned.");
            return;
        }

        const wsInfo = await api(`/workspaces/${workspaceId}`);
        document.getElementById("wsBadge").textContent = `${wsInfo.name} (#${wsInfo.id})`;

        const newBtn = document.getElementById("newIcpBtn");
        if (hasPerm("ICP", "CREATE")) {
            newBtn.classList.remove("hidden");
            newBtn.onclick = () => openIcpDrawer(workspaceId, null);
        }

        let icps = [];
        let selectedIcp = null;

        async function loadIcps(selectId = null) {
            try {
                icps = await api(`/workspaces/${workspaceId}/icps`);
                renderIcpStats();
                renderIcpList();
                if (icps.length) {
                    const target = icps.find((x) => x.id === selectId) || icps[0];
                    selectIcp(target);
                } else {
                    selectedIcp = null;
                    document.getElementById("icpDetail").innerHTML =
                        `<div class="empty-state">No ICPs in this workspace yet.</div>`;
                }
            } catch (err) {
                showAlert("icpAlert", err.message);
            }
        }

        function renderIcpStats() {
            const stats = document.getElementById("icpStats");
            if (!stats) return;
            const industrySet = new Set();
            const countrySet = new Set();
            icps.forEach((i) => {
                (i.industries || []).forEach((x) => industrySet.add(x));
                (i.hqCountries || []).forEach((x) => countrySet.add(x));
            });
            stats.innerHTML = `
                <div class="stat-card"><div class="stat-label">Total ICPs</div><div class="stat-value">${icps.length}</div></div>
                <div class="stat-card"><div class="stat-label">Target Industries</div><div class="stat-value">${industrySet.size}</div></div>
                <div class="stat-card"><div class="stat-label">Target Countries</div><div class="stat-value">${countrySet.size}</div></div>
                <div class="stat-card"><div class="stat-label">Workspace</div><div class="stat-value">${escapeHtml(wsInfo.name)}</div></div>
            `;
        }

        function renderIcpList() {
            const ul = document.getElementById("icpList");
            if (!icps.length) {
                ul.innerHTML = `<li class="empty-state">Empty</li>`;
                return;
            }
            ul.innerHTML = icps
                .map(
                    (icp) => `
                <li class="icp-item ${selectedIcp && selectedIcp.id === icp.id ? "active" : ""}" data-id="${icp.id}">
                    <div class="icp-item-title">${escapeHtml(icp.name)}</div>
                    <div class="icp-item-meta">${(icp.industries || []).slice(0, 2).join(", ") || "All industries"} · ${icp.minSize ?? 0}–${icp.maxSize ?? "∞"} emp</div>
                </li>`
                )
                .join("");

            ul.querySelectorAll(".icp-item").forEach((li) => {
                li.addEventListener("click", () => {
                    const found = icps.find((x) => x.id === Number(li.dataset.id));
                    if (found) selectIcp(found);
                });
            });
        }

        function selectIcp(icp) {
            selectedIcp = icp;
            sessionStorage.setItem(ICP_KEY, String(icp.id));
            renderIcpList();

            const industries =
                (icp.industries || []).map((t) => `<span class="chip-pill chip-indigo">${escapeHtml(t)}</span>`).join("") ||
                `<span class="chip-pill chip-sky">Any</span>`;
            const countries =
                (icp.hqCountries || []).map((t) => `<span class="chip-pill chip-emerald">${escapeHtml(t)}</span>`).join("") ||
                `<span class="chip-pill chip-sky">Any</span>`;
            const sizeRange = `${icp.minSize ?? 0} – ${icp.maxSize ?? "∞"} employees`;

            const editBtn = hasPerm("ICP", "UPDATE")
                ? `<button class="btn btn-sm" id="editIcpBtn">Edit ICP</button>`
                : "";
            const delBtn = hasPerm("ICP", "DELETE")
                ? `<button class="btn btn-danger btn-sm" id="deleteIcpBtn">Delete</button>`
                : "";
            const prospectsBtn = hasPerm("PROSPECT", "READ")
                ? `<button class="btn btn-primary btn-sm" id="viewProspectsBtn">View Prospects →</button>`
                : "";

            document.getElementById("icpDetail").innerHTML = `
                <div class="detail-body">
                    <div class="detail-title-row">
                        <div>
                            <div class="eyebrow">ICP #${icp.id}</div>
                            <h2>${escapeHtml(icp.name)}</h2>
                        </div>
                        <div class="actions-cell">
                            ${prospectsBtn}
                            ${editBtn}
                            ${delBtn}
                        </div>
                    </div>
                    <p class="detail-desc">${escapeHtml(icp.description || "No description provided.")}</p>
                    <div class="kv-grid">
                        <div>
                            <div class="kv-label">Industries</div>
                            <div class="tag-list">${industries}</div>
                        </div>
                        <div>
                            <div class="kv-label">HQ Countries</div>
                            <div class="tag-list">${countries}</div>
                        </div>
                        <div>
                            <div class="kv-label">Company Size</div>
                            <div class="chip-pill chip-amber mono">${escapeHtml(sizeRange)}</div>
                        </div>
                    </div>
                </div>
            `;

            if (hasPerm("PROSPECT", "READ")) {
                document.getElementById("viewProspectsBtn").onclick = () => {
                    sessionStorage.setItem(ICP_KEY, String(icp.id));
                    window.location.href = "/prospects.html";
                };
            }
            if (hasPerm("ICP", "UPDATE")) {
                document.getElementById("editIcpBtn").onclick = () => openIcpDrawer(workspaceId, icp);
            }
            if (hasPerm("ICP", "DELETE")) {
                document.getElementById("deleteIcpBtn").onclick = async () => {
                    if (!confirm(`Delete ICP "${icp.name}"?`)) return;
                    try {
                        await api(`/workspaces/${workspaceId}/icps/${icp.id}`, { method: "DELETE" });
                        showToast("ICP deleted");
                        await loadIcps();
                    } catch (err) {
                        showToast(err.message, true);
                    }
                };
            }
        }

        function openIcpDrawer(wsId, icp) {
            const backdrop = document.getElementById("drawerBackdrop");
            document.getElementById("drawerTitle").textContent = icp ? "Edit ICP" : "New ICP";
            document.getElementById("icpName").value = icp ? icp.name : "";
            document.getElementById("icpDesc").value = icp ? icp.description || "" : "";
            document.getElementById("icpIndustries").value = icp && icp.industries ? icp.industries.join(", ") : "";
            document.getElementById("icpCountries").value = icp && icp.hqCountries ? icp.hqCountries.join(", ") : "";
            document.getElementById("icpMin").value = icp && icp.minSize != null ? icp.minSize : "";
            document.getElementById("icpMax").value = icp && icp.maxSize != null ? icp.maxSize : "";
            showAlert("drawerAlert", "");
            backdrop.classList.remove("hidden");

            const saveBtn = document.getElementById("saveIcpBtn");
            document.getElementById("icpForm").onsubmit = async (e) => {
                e.preventDefault();
                const splitCsv = (val) =>
                    val
                        .split(",")
                        .map((s) => s.trim())
                        .filter(Boolean);
                const payload = {
                    name: document.getElementById("icpName").value.trim(),
                    description: document.getElementById("icpDesc").value.trim(),
                    industries: splitCsv(document.getElementById("icpIndustries").value),
                    hqCountries: splitCsv(document.getElementById("icpCountries").value),
                    minSize: document.getElementById("icpMin").value ? Number(document.getElementById("icpMin").value) : null,
                    maxSize: document.getElementById("icpMax").value ? Number(document.getElementById("icpMax").value) : null
                };
                setLoading(saveBtn, true, "Saving...");
                try {
                    const saved = icp
                        ? await api(`/workspaces/${wsId}/icps/${icp.id}`, {
                              method: "PATCH",
                              body: JSON.stringify(payload)
                          })
                        : await api(`/workspaces/${wsId}/icps`, {
                              method: "POST",
                              body: JSON.stringify(payload)
                          });
                    backdrop.classList.add("hidden");
                    showToast(icp ? "ICP updated" : "ICP created");
                    await loadIcps(saved.id);
                } catch (err) {
                    showAlert("drawerAlert", err.message);
                } finally {
                    setLoading(saveBtn, false);
                }
            };
        }

        document.getElementById("closeDrawerBtn").onclick = () =>
            document.getElementById("drawerBackdrop").classList.add("hidden");

        await loadIcps();
    }

    /* ---------- 5. Prospect Page ---------- */
    async function initProspects() {
        const me = await requireAuth("prospects");
        if (!me) return;

        let workspaceId = getActiveWorkspaceId();
        if (!workspaceId && me.admin) {
            const list = await api("/workspaces");
            if (list.length) {
                workspaceId = list[0].id;
                sessionStorage.setItem(WS_KEY, String(workspaceId));
            }
        }
        if (!workspaceId) {
            showAlert("prospectAlert", "No workspace assigned.");
            return;
        }

        document.querySelectorAll("[data-prospect-tab]").forEach((btn) => {
            btn.onclick = () => {
                document.querySelectorAll("[data-prospect-tab]").forEach((b) => b.classList.remove("active"));
                btn.classList.add("active");
                const isTable = btn.dataset.prospectTab === "table";
                document.getElementById("prospectTablePanel").classList.toggle("hidden", !isTable);
                document.getElementById("prospectSummaryPanel").classList.toggle("hidden", isTable);
            };
        });

        const icps = await api(`/workspaces/${workspaceId}/icps`);
        const select = document.getElementById("icpSelector");
        if (!icps.length) {
            document.getElementById("prospectTableBody").innerHTML =
                `<tr><td colspan="7" class="empty-state">Create an ICP first to view prospects.</td></tr>`;
            return;
        }

        let currentIcpId = Number(sessionStorage.getItem(ICP_KEY)) || icps[0].id;
        if (!icps.some((i) => i.id === currentIcpId)) {
            currentIcpId = icps[0].id;
        }

        select.innerHTML = icps
            .map((i) => `<option value="${i.id}" ${i.id === currentIcpId ? "selected" : ""}>${escapeHtml(i.name)} (#${i.id})</option>`)
            .join("");

        select.onchange = () => {
            currentIcpId = Number(select.value);
            sessionStorage.setItem(ICP_KEY, String(currentIcpId));
            loadProspects();
        };

        const addBtn = document.getElementById("newProspectBtn");
        if (hasPerm("PROSPECT", "CREATE")) {
            addBtn.classList.remove("hidden");
            addBtn.onclick = () => openProspectDrawer(null);
        }

        const canUpdate = hasPerm("PROSPECT", "UPDATE");
        const canDelete = hasPerm("PROSPECT", "DELETE");
        if (!canUpdate && !canDelete) {
            document.getElementById("prospectActionHeader").classList.add("hidden");
        }

        async function loadProspects() {
            const tbody = document.getElementById("prospectTableBody");
            const summaryBody = document.getElementById("prospectSummaryBody");
            const stats = document.getElementById("prospectStats");
            try {
                const prospects = await api(`/workspaces/${workspaceId}/icps/${currentIcpId}/prospects`);

                if (stats) {
                    const countries = new Set(prospects.map((p) => p.hqCountry).filter(Boolean));
                    const empVals = prospects.map((p) => p.employeeCount).filter((v) => v != null);
                    const avgEmp = empVals.length
                        ? Math.round(empVals.reduce((a, b) => a + b, 0) / empVals.length)
                        : 0;
                    stats.innerHTML = `
                        <div class="stat-card"><div class="stat-label">Linked Prospects</div><div class="stat-value">${prospects.length}</div></div>
                        <div class="stat-card"><div class="stat-label">Countries</div><div class="stat-value">${countries.size}</div></div>
                        <div class="stat-card"><div class="stat-label">Avg Employees</div><div class="stat-value">${avgEmp}</div></div>
                    `;
                }

                if (summaryBody) {
                    const byInd = {};
                    prospects.forEach((p) => {
                        const ind = p.industry || "Uncategorized";
                        if (!byInd[ind]) byInd[ind] = { count: 0, empSum: 0, empCount: 0, countries: new Set() };
                        byInd[ind].count += 1;
                        if (p.employeeCount != null) {
                            byInd[ind].empSum += p.employeeCount;
                            byInd[ind].empCount += 1;
                        }
                        if (p.hqCountry) byInd[ind].countries.add(p.hqCountry);
                    });
                    const rows = Object.entries(byInd);
                    summaryBody.innerHTML = rows.length
                        ? rows
                              .map(
                                  ([ind, info]) => `
                              <tr>
                                  <td><span class="chip-pill chip-indigo">${escapeHtml(ind)}</span></td>
                                  <td class="mono">${info.count}</td>
                                  <td class="mono">${info.empCount ? Math.round(info.empSum / info.empCount) : "—"}</td>
                                  <td>${Array.from(info.countries).map((c) => `<span class="chip-pill chip-sky">${escapeHtml(c)}</span>`).join(" ") || "—"}</td>
                              </tr>`
                              )
                              .join("")
                        : `<tr><td colspan="4" class="empty-state">No data for breakdown.</td></tr>`;
                }

                if (!prospects.length) {
                    tbody.innerHTML = `<tr><td colspan="7" class="empty-state">No prospects linked to this ICP yet.</td></tr>`;
                    return;
                }
                tbody.innerHTML = prospects
                    .map((p) => {
                        const actions =
                            canUpdate || canDelete
                                ? `<td><div class="actions-cell">
                                    ${canUpdate ? `<button class="btn btn-sm" data-edit="${p.id}">Edit</button>` : ""}
                                    ${canDelete ? `<button class="btn btn-danger btn-sm" data-del="${p.id}">Delete</button>` : ""}
                                  </div></td>`
                                : "";
                        return `
                            <tr>
                                <td><strong>${escapeHtml(p.name)}</strong></td>
                                <td class="mono">${escapeHtml(p.domain)}</td>
                                <td>${p.industry ? `<span class="chip-pill chip-indigo">${escapeHtml(p.industry)}</span>` : "—"}</td>
                                <td>${p.hqCountry ? `<span class="chip-pill chip-sky">${escapeHtml(p.hqCountry)}</span>` : "—"}</td>
                                <td class="mono">${p.employeeCount ?? "—"}</td>
                                <td class="mono">${escapeHtml(p.apolloOrgId || "—")}</td>
                                ${actions}
                            </tr>`;
                    })
                    .join("");

                if (canUpdate) {
                    tbody.querySelectorAll("[data-edit]").forEach((btn) => {
                        btn.onclick = () => {
                            const found = prospects.find((x) => x.id === Number(btn.dataset.edit));
                            if (found) openProspectDrawer(found);
                        };
                    });
                }
                if (canDelete) {
                    tbody.querySelectorAll("[data-del]").forEach((btn) => {
                        btn.onclick = async () => {
                            if (!confirm("Delete this prospect?")) return;
                            try {
                                await api(`/workspaces/${workspaceId}/icps/${currentIcpId}/prospects/${btn.dataset.del}`, {
                                    method: "DELETE"
                                });
                                showToast("Prospect deleted");
                                await loadProspects();
                            } catch (err) {
                                showToast(err.message, true);
                            }
                        };
                    });
                }
            } catch (err) {
                showAlert("prospectAlert", err.message);
            }
        }

        function openProspectDrawer(prospect) {
            const backdrop = document.getElementById("drawerBackdrop");
            document.getElementById("drawerTitle").textContent = prospect ? "Edit Prospect" : "Add Prospect";
            document.getElementById("pName").value = prospect ? prospect.name : "";
            document.getElementById("pDomain").value = prospect ? prospect.domain : "";
            document.getElementById("pApollo").value = prospect ? prospect.apolloOrgId || "" : "";
            document.getElementById("pWebsite").value = prospect ? prospect.website || "" : "";
            document.getElementById("pIndustry").value = prospect ? prospect.industry || "" : "";
            document.getElementById("pCountry").value = prospect ? prospect.hqCountry || "" : "";
            document.getElementById("pEmployees").value = prospect && prospect.employeeCount != null ? prospect.employeeCount : "";
            showAlert("drawerAlert", "");
            backdrop.classList.remove("hidden");

            const saveBtn = document.getElementById("saveProspectBtn");
            document.getElementById("prospectForm").onsubmit = async (e) => {
                e.preventDefault();
                const payload = {
                    name: document.getElementById("pName").value.trim(),
                    domain: document.getElementById("pDomain").value.trim(),
                    apolloOrgId: document.getElementById("pApollo").value.trim() || null,
                    website: document.getElementById("pWebsite").value.trim() || null,
                    industry: document.getElementById("pIndustry").value.trim() || null,
                    hqCountry: document.getElementById("pCountry").value.trim() || null,
                    employeeCount: document.getElementById("pEmployees").value
                        ? Number(document.getElementById("pEmployees").value)
                        : null
                };
                setLoading(saveBtn, true, "Saving...");
                try {
                    if (prospect) {
                        await api(`/workspaces/${workspaceId}/icps/${currentIcpId}/prospects/${prospect.id}`, {
                            method: "PATCH",
                            body: JSON.stringify(payload)
                        });
                    } else {
                        await api(`/workspaces/${workspaceId}/icps/${currentIcpId}/prospects`, {
                            method: "POST",
                            body: JSON.stringify(payload)
                        });
                    }
                    backdrop.classList.add("hidden");
                    showToast(prospect ? "Prospect updated" : "Prospect created");
                    await loadProspects();
                } catch (err) {
                    showAlert("drawerAlert", err.message);
                } finally {
                    setLoading(saveBtn, false);
                }
            };
        }

        document.getElementById("closeDrawerBtn").onclick = () =>
            document.getElementById("drawerBackdrop").classList.add("hidden");

        await loadProspects();
    }

    /* ---------- 6. Admin Permissions Page ---------- */
    async function initPermissions() {
        const me = await requireAuth("permissions");
        if (!me) return;
        if (!me.admin) {
            window.location.href = "/icps.html";
            return;
        }

        document.querySelectorAll("[data-rbac-tab]").forEach((btn) => {
            btn.onclick = () => {
                document.querySelectorAll("[data-rbac-tab]").forEach((b) => b.classList.remove("active"));
                btn.classList.add("active");
                const isMatrix = btn.dataset.rbacTab === "matrix";
                document.getElementById("rbacMatrixTab").classList.toggle("hidden", !isMatrix);
                document.getElementById("rbacUsersTab").classList.toggle("hidden", isMatrix);
            };
        });

        let resources = [];
        let actions = [];
        let roles = [];
        let users = [];
        let selectedRoleId = null;

        async function refreshAll() {
            try {
                [resources, actions, roles, users] = await Promise.all([
                    api("/rbac/resources"),
                    api("/rbac/actions"),
                    api("/rbac/roles"),
                    api("/rbac/users")
                ]);
                renderRbacStats();
                renderResourcesAndActions();
                renderRoleSelect();
                renderMatrix();
                renderUsers();
            } catch (err) {
                showAlert("rbacAlert", err.message);
            }
        }

        function renderRbacStats() {
            const stats = document.getElementById("rbacStats");
            if (!stats) return;
            stats.innerHTML = `
                <div class="stat-card"><div class="stat-label">Resources</div><div class="stat-value">${resources.length}</div></div>
                <div class="stat-card"><div class="stat-label">Actions</div><div class="stat-value">${actions.length}</div></div>
                <div class="stat-card"><div class="stat-label">Roles</div><div class="stat-value">${roles.length}</div></div>
                <div class="stat-card"><div class="stat-label">Users</div><div class="stat-value">${users.length}</div></div>
            `;
        }

        function renderResourcesAndActions() {
            document.getElementById("resourceChips").innerHTML = resources
                .map(
                    (r) => `<span class="chip">${escapeHtml(r.name)} <button title="Delete" data-del-res="${r.id}">×</button></span>`
                )
                .join("");

            document.getElementById("actionChips").innerHTML = actions
                .map(
                    (a) => `<span class="chip">${escapeHtml(a.name)} <button title="Delete" data-del-act="${a.id}">×</button></span>`
                )
                .join("");

            document.querySelectorAll("[data-del-res]").forEach((b) => {
                b.onclick = async () => {
                    try {
                        await api(`/rbac/resources/${b.dataset.delRes}`, { method: "DELETE" });
                        showToast("Resource deleted");
                        await refreshAll();
                    } catch (err) {
                        showToast(err.message, true);
                    }
                };
            });
            document.querySelectorAll("[data-del-act]").forEach((b) => {
                b.onclick = async () => {
                    try {
                        await api(`/rbac/actions/${b.dataset.delAct}`, { method: "DELETE" });
                        showToast("Action deleted");
                        await refreshAll();
                    } catch (err) {
                        showToast(err.message, true);
                    }
                };
            });
        }

        function renderRoleSelect() {
            const editableRoles = roles.filter((r) => !r.globalAdmin);
            if (!selectedRoleId || !editableRoles.some((r) => r.id === selectedRoleId)) {
                selectedRoleId = editableRoles.length ? editableRoles[0].id : null;
            }
            const select = document.getElementById("roleSelect");
            select.innerHTML = editableRoles
                .map(
                    (r) =>
                        `<option value="${r.id}" ${r.id === selectedRoleId ? "selected" : ""}>${escapeHtml(r.name)}${r.companyId ? ` (WS #${r.companyId})` : " (Global Default)"}</option>`
                )
                .join("");
            select.onchange = () => {
                selectedRoleId = Number(select.value);
                renderMatrix();
            };
        }

        function renderMatrix() {
            const role = roles.find((r) => r.id === selectedRoleId);
            const thead = document.getElementById("matrixHead");
            const tbody = document.getElementById("matrixBody");
            if (!role) {
                tbody.innerHTML = `<tr><td class="empty-state">No editable roles found.</td></tr>`;
                return;
            }
            const permSet = new Set(role.permissions || []);

            thead.innerHTML =
                `<tr><th>Resource</th>` +
                actions.map((a) => `<th>${escapeHtml(a.name)}</th>`).join("") +
                `</tr>`;

            tbody.innerHTML = resources
                .map(
                    (r) =>
                        `<tr><td><strong>${escapeHtml(r.name)}</strong></td>` +
                        actions
                            .map((a) => {
                                const key = `${r.name.toUpperCase()}:${a.name.toUpperCase()}`;
                                const checked = permSet.has(key) ? "checked" : "";
                                return `<td><input type="checkbox" class="matrix-check" data-res="${r.id}" data-act="${a.id}" ${checked}></td>`;
                            })
                            .join("") +
                        `</tr>`
                )
                .join("");
        }

        function renderUsers() {
            const editableRoles = roles.filter((r) => !r.globalAdmin);
            const tbody = document.getElementById("usersTableBody");
            tbody.innerHTML = users
                .map((u) => {
                    const userRoleIds = new Set(u.roleIds || []);
                    const roleControl =
                        u.role === "ADMIN"
                            ? `<span class="role-pill admin">GLOBAL ADMIN</span>`
                            : `<div class="role-check-group" data-user-roles="${u.id}">
                                ${editableRoles
                                    .filter((r) => !r.companyId || r.companyId === u.companyId)
                                    .map(
                                        (r) =>
                                            `<label class="role-check-item">
                                                <input type="checkbox" value="${r.id}" ${userRoleIds.has(r.id) ? "checked" : ""}>
                                                <span>${escapeHtml(r.name)}</span>
                                             </label>`
                                    )
                                    .join("")}
                                <button type="button" class="btn btn-sm" data-save-roles="${u.id}">Save</button>
                               </div>`;
                    const permBtn =
                        u.role === "ADMIN"
                            ? `<span class="chip-pill chip-indigo">All</span>`
                            : `<button type="button" class="btn btn-sm" data-user-perm="${u.id}">Permissions</button>`;
                    return `
                        <tr>
                            <td class="mono">#${u.id}</td>
                            <td><strong>${escapeHtml(u.name)}</strong></td>
                            <td class="mono">${escapeHtml(u.email)}</td>
                            <td class="mono">${u.companyId ? `#${u.companyId}` : "ALL"}</td>
                            <td>${roleControl}</td>
                            <td>${permBtn}</td>
                        </tr>`;
                })
                .join("");

            tbody.querySelectorAll("[data-save-roles]").forEach((btn) => {
                btn.onclick = async () => {
                    const userId = btn.dataset.saveRoles;
                    const group = tbody.querySelector(`[data-user-roles="${userId}"]`);
                    const checkedIds = Array.from(group.querySelectorAll("input:checked")).map((cb) => Number(cb.value));
                    if (!checkedIds.length) {
                        showToast("Select at least one role", true);
                        return;
                    }
                    try {
                        await api(`/rbac/users/${userId}/role`, {
                            method: "PATCH",
                            body: JSON.stringify({ roleIds: checkedIds })
                        });
                        showToast("User roles updated");
                        await refreshAll();
                    } catch (err) {
                        showToast(err.message, true);
                        await refreshAll();
                    }
                };
            });

            tbody.querySelectorAll("[data-user-perm]").forEach((btn) => {
                btn.onclick = () => {
                    const user = users.find((x) => x.id === Number(btn.dataset.userPerm));
                    if (user) openUserPermDrawer(user);
                };
            });
        }

        async function openUserPermDrawer(user) {
            const backdrop = document.getElementById("userPermBackdrop");
            document.getElementById("userPermTitle").textContent = `${user.name} (#${user.id})`;
            const head = document.getElementById("userPermHead");
            const body = document.getElementById("userPermBody");

            try {
                const effective = await api(`/rbac/users/${user.id}/permissions`);
                const permSet = new Set(effective || []);

                head.innerHTML =
                    `<tr><th>Resource</th>` +
                    actions.map((a) => `<th>${escapeHtml(a.name)}</th>`).join("") +
                    `</tr>`;

                body.innerHTML = resources
                    .map(
                        (r) =>
                            `<tr><td><strong>${escapeHtml(r.name)}</strong></td>` +
                            actions
                                .map((a) => {
                                    const key = `${r.name.toUpperCase()}:${a.name.toUpperCase()}`;
                                    const checked = permSet.has(key) ? "checked" : "";
                                    return `<td><input type="checkbox" class="matrix-check user-perm-check" data-res="${r.id}" data-act="${a.id}" ${checked}></td>`;
                                })
                                .join("") +
                            `</tr>`
                    )
                    .join("");

                backdrop.classList.remove("hidden");

                const saveBtn = document.getElementById("saveUserPermBtn");
                saveBtn.onclick = async () => {
                    const entries = Array.from(document.querySelectorAll(".user-perm-check")).map((cb) => ({
                        resourceId: Number(cb.dataset.res),
                        actionId: Number(cb.dataset.act),
                        allowed: cb.checked
                    }));
                    setLoading(saveBtn, true, "Saving...");
                    try {
                        await api(`/rbac/users/${user.id}/permissions`, {
                            method: "PUT",
                            body: JSON.stringify({ permissions: entries })
                        });
                        backdrop.classList.add("hidden");
                        showToast(`Permissions updated for ${user.name}`);
                    } catch (err) {
                        showToast(err.message, true);
                    } finally {
                        setLoading(saveBtn, false);
                    }
                };

                document.getElementById("resetUserPermBtn").onclick = async () => {
                    try {
                        await api(`/rbac/users/${user.id}/permissions`, {
                            method: "PUT",
                            body: JSON.stringify({ permissions: [] })
                        });
                        backdrop.classList.add("hidden");
                        showToast(`Reset ${user.name} to role defaults`);
                    } catch (err) {
                        showToast(err.message, true);
                    }
                };
            } catch (err) {
                showToast(err.message, true);
            }
        }

        document.getElementById("closeUserPermBtn").onclick = () =>
            document.getElementById("userPermBackdrop").classList.add("hidden");

        document.getElementById("addResourceForm").onsubmit = async (e) => {
            e.preventDefault();
            const input = document.getElementById("newResourceName");
            try {
                await api("/rbac/resources", { method: "POST", body: JSON.stringify({ name: input.value }) });
                input.value = "";
                showToast("Resource added");
                await refreshAll();
            } catch (err) {
                showToast(err.message, true);
            }
        };

        document.getElementById("addActionForm").onsubmit = async (e) => {
            e.preventDefault();
            const input = document.getElementById("newActionName");
            try {
                await api("/rbac/actions", { method: "POST", body: JSON.stringify({ name: input.value }) });
                input.value = "";
                showToast("Action added");
                await refreshAll();
            } catch (err) {
                showToast(err.message, true);
            }
        };

        document.getElementById("addRoleForm").onsubmit = async (e) => {
            e.preventDefault();
            const nameInput = document.getElementById("newRoleName");
            const wsInput = document.getElementById("newRoleCompanyId");
            try {
                const created = await api("/rbac/roles", {
                    method: "POST",
                    body: JSON.stringify({
                        name: nameInput.value,
                        companyId: wsInput.value ? Number(wsInput.value) : null
                    })
                });
                nameInput.value = "";
                wsInput.value = "";
                selectedRoleId = created.id;
                showToast("Role created");
                await refreshAll();
            } catch (err) {
                showToast(err.message, true);
            }
        };

        const saveMatrixBtn = document.getElementById("saveMatrixBtn");
        saveMatrixBtn.onclick = async () => {
            if (!selectedRoleId) return;
            const checked = Array.from(document.querySelectorAll(".matrix-check:not(.user-perm-check):checked")).map((cb) => ({
                resourceId: Number(cb.dataset.res),
                actionId: Number(cb.dataset.act)
            }));
            setLoading(saveMatrixBtn, true, "Saving...");
            try {
                await api(`/rbac/roles/${selectedRoleId}/permissions`, {
                    method: "PUT",
                    body: JSON.stringify({ permissions: checked })
                });
                showToast("Permissions saved");
                await refreshAll();
            } catch (err) {
                showToast(err.message, true);
            } finally {
                setLoading(saveMatrixBtn, false);
            }
        };

        await refreshAll();
    }

    return {
        initLogin,
        initRegister,
        initWorkspaces,
        initIcps,
        initProspects,
        initPermissions,
        openWorkspace
    };
})();
